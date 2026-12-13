package com.snsr.urbill.screens

import android.os.SystemClock
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

/**
 * One decoded frame. [text] is kept exactly as the decoder returned it: barcodes are text and
 * leading zeros are significant, so nothing here trims or reformats the value.
 */
data class BarcodeRead(val text: String, val format: String)

/** The symbologies a shop barcode or payment QR can use. Decoding is fully offline ZXing. */
val BARCODE_FORMATS: List<BarcodeFormat> = listOf(
    BarcodeFormat.EAN_13,
    BarcodeFormat.EAN_8,
    BarcodeFormat.UPC_A,
    BarcodeFormat.UPC_E,
    BarcodeFormat.CODE_128,
    BarcodeFormat.CODE_39,
    BarcodeFormat.CODE_93,
    BarcodeFormat.ITF,
    BarcodeFormat.CODABAR,
    BarcodeFormat.QR_CODE,
    BarcodeFormat.DATA_MATRIX,
    BarcodeFormat.PDF_417,
    BarcodeFormat.AZTEC
)

/**
 * Offline decoder shared by the live analyzer and the tests. It reads a plain 8-bit luminance
 * buffer (the Y plane of the camera frame) so no Android bitmap or network service is needed.
 */
class ZxingDecoder {
    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to BARCODE_FORMATS,
                DecodeHintType.TRY_HARDER to true
            )
        )
    }

    fun decode(data: ByteArray, width: Int, height: Int): BarcodeRead? {
        if (width <= 0 || height <= 0 || data.size < width * height) return null
        return try {
            val source = PlanarYUVLuminanceSource(data, width, height, 0, 0, width, height, false)
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            reader.decodeWithState(bitmap)?.let { BarcodeRead(it.text, it.barcodeFormat.name) }
        } catch (_: ReaderException) {
            null
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }
}

/** Convenience entry point used by unit tests and any one-shot decode. */
fun decodeBarcode(data: ByteArray, width: Int, height: Int): BarcodeRead? =
    ZxingDecoder().decode(data, width, height)

/**
 * Duplicate-frame guard. CameraX delivers the same barcode in many frames; the shop still needs
 * to be able to scan the same barcode again on purpose, so a repeat is accepted once [windowMs]
 * has passed.
 */
class ScanDebounce(private val windowMs: Long = 1200L) {
    private var lastText: String? = null
    private var lastAt = Long.MIN_VALUE

    fun accept(text: String, nowMs: Long): Boolean {
        if (text.isBlank()) return false
        if (text == lastText && nowMs - lastAt < windowMs) return false
        lastText = text
        lastAt = nowMs
        return true
    }

    fun reset() {
        lastText = null
        lastAt = Long.MIN_VALUE
    }
}

/** Rotates a luminance plane so portrait phone frames are upright for the 1D readers. */
fun rotateLuminance(src: ByteArray, width: Int, height: Int, degrees: Int): Triple<ByteArray, Int, Int> {
    val d = ((degrees % 360) + 360) % 360
    if (d == 0 || (d != 90 && d != 180 && d != 270)) return Triple(src, width, height)
    return when (d) {
        90 -> {
            val out = ByteArray(src.size)
            for (y in 0 until height) for (x in 0 until width) {
                // Clockwise: (x, y) -> (height - 1 - y, x)
                out[x * height + (height - 1 - y)] = src[y * width + x]
            }
            Triple(out, height, width)
        }
        180 -> {
            val out = ByteArray(src.size)
            for (y in 0 until height) for (x in 0 until width) {
                out[(height - 1 - y) * width + (width - 1 - x)] = src[y * width + x]
            }
            Triple(out, width, height)
        }
        else -> {
            val out = ByteArray(src.size)
            for (y in 0 until height) for (x in 0 until width) {
                // Counter-clockwise: (x, y) -> (y, width - 1 - x)
                out[(width - 1 - x) * height + y] = src[y * width + x]
            }
            Triple(out, height, width)
        }
    }
}

/** Reads the Y plane from a CameraX frame and rotates it to the upright orientation. */
fun ImageProxy.toLuminanceFrame(): Triple<ByteArray, Int, Int>? {
    val plane = planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val w = width
    val h = height
    if (w <= 0 || h <= 0 || rowStride <= 0) return null
    val src = ByteArray(buffer.remaining())
    buffer.rewind()
    buffer.get(src)
    if (pixelStride == 1) {
        val rows = minOf(h, src.size / rowStride)
        if (rows <= 0) return null
        return rotateLuminance(src, rowStride, rows, imageInfo.rotationDegrees)
    }
    val packed = ByteArray(w * h)
    var i = 0
    for (y in 0 until h) {
        val rowStart = y * rowStride
        for (x in 0 until w) {
            val index = rowStart + x * pixelStride
            packed[i] = if (index < src.size) src[index] else 0
            i++
        }
    }
    return rotateLuminance(packed, w, h, imageInfo.rotationDegrees)
}

private const val MIN_ANALYZE_GAP_MS = 90L

/** CameraX analyzer: decode at most ~11 frames a second and never block the camera thread. */
class BarcodeAnalyzer(private val onRead: (BarcodeRead) -> Unit) : ImageAnalysis.Analyzer {
    private val decoder = ZxingDecoder()
    private var lastAt = 0L

    override fun analyze(image: ImageProxy) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (now - lastAt < MIN_ANALYZE_GAP_MS) return
            lastAt = now
            val frame = image.toLuminanceFrame() ?: return
            decoder.decode(frame.first, frame.second, frame.third)?.let(onRead)
        } catch (_: Exception) {
            // A dropped frame is never a shop-facing error; the next frame is decoded instead.
        } finally {
            image.close()
        }
    }
}

/**
 * Live back-camera preview with offline decoding. Torch is real: it is only offered when the
 * camera reports a flash unit. Nothing is recorded, saved or uploaded.
 *
 * [paused] stops decoding without releasing the camera: the analyzer is detached, so no scan
 * callback can fire while a correction dialog is open, and it is re-attached when the dialog
 * closes. The preview keeps running so the frame does not jump.
 */
@Composable
fun CameraBarcodePreview(
    modifier: Modifier = Modifier,
    torchOn: Boolean,
    onTorchAvailable: (Boolean) -> Unit,
    onBarcode: (BarcodeRead) -> Unit,
    onCameraError: (String) -> Unit,
    paused: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBarcode by rememberUpdatedState(onBarcode)
    val currentOnError by rememberUpdatedState(onCameraError)
    val currentOnTorch by rememberUpdatedState(onTorchAvailable)

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var hasFlash by remember { mutableStateOf(false) }
    var analysisUseCase by remember { mutableStateOf<ImageAnalysis?>(null) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember { BarcodeAnalyzer { currentOnBarcode(it) } }

    DisposableEffect(Unit) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor, analyzer)
                provider.unbindAll()
                val bound = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
                camera = bound
                analysisUseCase = analysis
                hasFlash = bound.cameraInfo.hasFlashUnit()
                currentOnTorch(hasFlash)
            } catch (e: Exception) {
                currentOnError(e.message ?: "The camera could not be opened")
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                if (future.isDone) future.get().unbindAll()
            } catch (_: Exception) {
            }
            analysisUseCase = null
            executor.shutdown()
            camera = null
        }
    }

    // Pause = detach the analyzer; resume = attach it again. No callback can arrive while paused.
    LaunchedEffect(paused, analysisUseCase) {
        val useCase = analysisUseCase ?: return@LaunchedEffect
        try {
            if (paused) useCase.clearAnalyzer()
            else useCase.setAnalyzer(executor, analyzer)
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(torchOn, camera, hasFlash) {
        try {
            camera?.cameraControl?.enableTorch(torchOn && hasFlash)
        } catch (_: Exception) {
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier.fillMaxSize())
}
