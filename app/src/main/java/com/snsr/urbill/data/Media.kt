package com.snsr.urbill.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.snsr.urbill.model.SquareCrop
import java.io.File
import java.util.UUID

/*
 * Local media storage.
 *
 * Every picture the owner picks is copied into app-private storage under a fresh name, so a later
 * gallery change can never rewrite a bill that already printed it. Nothing here uploads a file or
 * asks for a storage permission: the system photo picker and the storage access framework give the
 * app a single readable URI instead.
 *
 * Memory safety is the point of this file. A modern phone photo is 12 to 200 megapixels, and a
 * receipt signature only needs 1200 px. So a picked picture is:
 *   1. streamed into a temporary private file with a hard size cap,
 *   2. measured with `inJustDecodeBounds` before any pixels are allocated,
 *   3. decoded at a power-of-two sample size that keeps the result at or below twice the target,
 *   4. rotated by its EXIF orientation (a phone photo is often stored sideways),
 *   5. scaled once to the target size, and
 *   6. written as PNG or JPEG and renamed into place.
 * The temporary file is deleted in every path, including a cancelled upload, and an intermediate
 * bitmap is recycled as soon as it has been replaced. This keeps one bounded source bitmap and one
 * bounded result bitmap in memory at a time, which is what a large gallery picture needs.
 */

/** Largest source file copied into the app. Larger files are reported as unreadable. */
private const val MAX_SOURCE_BYTES = 48L * 1024L * 1024L

/** Above this many pixels a source is treated as corrupt rather than decoded. */
private const val MAX_SOURCE_EDGE = 60_000

/**
 * Streams a picked URI into a temporary private file.
 *
 * A content URI may only be opened once reliably (some providers return a one-shot descriptor), so
 * the bytes are copied first. The copy is bounded, so a bad file cannot fill the phone either.
 */
private fun tempCopyOf(context: Context, uri: Uri): File? {
    val source = try {
        context.contentResolver.openInputStream(uri)
    } catch (_: Exception) {
        null
    } ?: return null
    var temp: File? = null
    return try {
        val file = File.createTempFile("picked", ".tmp", context.cacheDir)
        temp = file
        file.outputStream().use { out ->
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val read = source.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_SOURCE_BYTES) return null
                out.write(buffer, 0, read)
            }
        }
        if (file.length() <= 0L) null else file.also { temp = null }
    } catch (_: Exception) {
        null
    } finally {
        try {
            source.close()
        } catch (_: Exception) {
        }
        // A null result keeps nothing; the caller never sees a half-written temp file.
        temp?.delete()
    }
}

/** Reads the EXIF rotation of a JPEG, in degrees. Unknown or unreadable files return 0. */
private fun rotationOf(file: File): Int = try {
    when (ExifInterface(file).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }
} catch (_: Exception) {
    0
}

/**
 * Decodes a local file at or below [maxPx] on its longest edge, upright.
 *
 * The sample size is chosen from the file's own bounds, so a 100 MP photo never allocates a 100 MP
 * bitmap. The returned bitmap is a fresh one the caller owns.
 */
private fun decodeFileBounded(file: File, maxPx: Int, opaque: Boolean): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    try {
        BitmapFactory.decodeFile(file.absolutePath, bounds)
    } catch (_: Exception) {
        return null
    } catch (_: OutOfMemoryError) {
        return null
    }
    val width = bounds.outWidth
    val height = bounds.outHeight
    if (width <= 0 || height <= 0) return null
    if (width > MAX_SOURCE_EDGE || height > MAX_SOURCE_EDGE) return null

    // A power-of-two sample keeps quality and stays inside twice the target. The exact scale below
    // then brings it to the target, so the source allocation is bounded at 2 x maxPx per edge.
    var sample = 1
    val ceiling = maxPx.toLong() * 2L
    while (maxOf(width, height) / sample > ceiling) sample *= 2

    val decoded = try {
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = if (opaque) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            }
        )
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    } ?: return null

    // Rotate first, then scale: a rotated bitmap has swapped edges, and scaling before rotating
    // would pick the wrong target size.
    val angle = rotationOf(file)
    val upright = if (angle != 0) {
        try {
            val matrix = Matrix().apply { postRotate(angle.toFloat()) }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded) decoded.recycle()
            rotated
        } catch (_: Exception) {
            return decoded
        } catch (_: OutOfMemoryError) {
            return decoded
        }
    } else {
        decoded
    }

    val longest = maxOf(upright.width, upright.height)
    if (longest <= maxPx) return upright
    val ratio = maxPx.toFloat() / longest
    return try {
        val scaled = Bitmap.createScaledBitmap(
            upright,
            (upright.width * ratio).toInt().coerceAtLeast(1),
            (upright.height * ratio).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== upright) upright.recycle()
        scaled
    } catch (_: Exception) {
        upright
    } catch (_: OutOfMemoryError) {
        upright
    }
}

/**
 * Writes a bitmap to a new private file. The temporary file is synced and renamed before the name
 * is returned, so a half-written picture is never referenced by the state.
 */
private fun writePrivate(context: Context, prefix: String, bitmap: Bitmap, png: Boolean): String? = try {
    val output = File(context.filesDir, prefix + UUID.randomUUID() + if (png) ".png" else ".jpg")
    require(output.parentFile == context.filesDir && !output.exists())
    val temp = File.createTempFile("media", ".tmp", context.filesDir)
    try {
        temp.outputStream().use {
            check(bitmap.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, if (png) 100 else 88, it))
            it.fd.sync()
        }
        check(temp.renameTo(output))
        output.name
    } finally {
        if (temp.exists()) temp.delete()
    }
} catch (_: Exception) {
    null
}

/**
 * Store logo or signature image.
 *
 * A logo becomes a centred 512 px square, because the receipt header draws it in a square box. The
 * signature keeps its own shape and is only scaled down to 900 px, because the owner crops it later
 * and a stretched signature is worse than a large one. Both are PNG, so a transparent scan keeps
 * its transparency.
 *
 * Returns null on any failure. The previous saved image is untouched in that case.
 */
fun saveBrandImage(context: Context, uri: Uri, logo: Boolean): String? {
    val temp = tempCopyOf(context, uri) ?: return null
    var source: Bitmap? = null
    return try {
        // A signature is often a transparent PNG scan, so its alpha must survive. A logo is
        // cropped to a square anyway, and the receipt draws it on white paper.
        source = decodeFileBounded(temp, if (logo) 512 else 900, opaque = logo) ?: return null
        if (logo) {
            val side = minOf(source.width, source.height).coerceAtLeast(1)
            val left = ((source.width - side) / 2).coerceIn(0, (source.width - side).coerceAtLeast(0))
            val top = ((source.height - side) / 2).coerceIn(0, (source.height - side).coerceAtLeast(0))
            val square = Bitmap.createBitmap(source, left, top, side, side)
            val ready = Bitmap.createScaledBitmap(square, 512, 512, true)
            if (ready !== square) square.recycle()
            try {
                writePrivate(context, "logo-", ready, png = true)
            } finally {
                ready.recycle()
            }
        } else {
            writePrivate(context, "signature-", source, png = true)
        }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    } finally {
        source?.recycle()
        temp.delete()
    }
}

/**
 * Signature copy of a stored picture.
 *
 * A signature is wide, so this crops a 2.6:1 letterbox rather than the square used for product
 * photos. [centreX]/[centreY] place the window as fractions of the picture and [widthFraction] is
 * how wide the window is (1 = the whole picture). The copy is a PNG, so a signature drawn on a
 * transparent background keeps its transparency; a JPEG would flood it with black or white.
 *
 * All arithmetic is clamped to real pixel bounds. `coerceIn` with an inverted range throws, so every
 * upper bound is built with `coerceAtLeast(0)` and every size with `coerceAtLeast(1)`. A one-pixel
 * picture or a wild drag can therefore never crash the upload, and a failure returns null while the
 * previously saved signature stays in place.
 */
fun saveSignatureImage(
    context: Context,
    source: String?,
    centreX: Float,
    centreY: Float,
    widthFraction: Float,
    maxPx: Int = 1200
): String? {
    val bitmap = loadStoredImage(context, source, 1600) ?: return null
    var cropped: Bitmap? = null
    var scaled: Bitmap? = null
    return try {
        // A one-pixel source is legal: every size below is clamped to at least one pixel, so the
        // crop of a tiny picture is a tiny picture, not an exception.
        val ratio = 2.6f
        val width = (bitmap.width * widthFraction.coerceIn(0.04f, 1f)).toInt()
            .coerceAtLeast(1).coerceAtMost(bitmap.width)
        val height = (width / ratio).toInt()
            .coerceAtLeast(1).coerceAtMost(bitmap.height)
        val left = ((bitmap.width * centreX.coerceIn(0f, 1f)) - width / 2f).toInt()
            .coerceIn(0, (bitmap.width - width).coerceAtLeast(0))
        val top = ((bitmap.height * centreY.coerceIn(0f, 1f)) - height / 2f).toInt()
            .coerceIn(0, (bitmap.height - height).coerceAtLeast(0))
        cropped = Bitmap.createBitmap(bitmap, left, top, width, height)
        scaled = if (width > maxPx) {
            Bitmap.createScaledBitmap(cropped, maxPx, (maxPx / ratio).toInt().coerceAtLeast(1), true)
        } else {
            cropped
        }
        writePrivate(context, "signature-", scaled, png = true)
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    } finally {
        if (scaled != null && scaled !== cropped) scaled.recycle()
        if (cropped != null) cropped.recycle()
        bitmap.recycle()
    }
}

/** Local product picture as picked by the owner, already downsampled for the crop editor. */
fun importProductImage(context: Context, uri: Uri, prefix: String = "img-"): String? {
    val temp = tempCopyOf(context, uri) ?: return null
    var source: Bitmap? = null
    return try {
        // 1600 px keeps enough detail for a square crop without allocating the full photo.
        source = decodeFileBounded(temp, 1600, opaque = false) ?: return null
        writePrivate(context, prefix, source, png = false)
    } catch (_: Exception) {
        null
    } finally {
        source?.recycle()
        temp.delete()
    }
}

/** Reads a stored private image (product photo, logo, signature) at a bounded size. */
fun loadStoredImage(context: Context, name: String?, maxPx: Int = 1024): Bitmap? {
    if (name.isNullOrBlank() || File(name).name != name) return null
    val file = File(context.filesDir, name)
    if (!file.isFile) return null
    return try {
        decodeFileBounded(file, maxPx, opaque = false)
    } catch (_: Exception) {
        null
    }
}

/** Removes a private image that a product or the store no longer uses. */
fun deleteStoredImage(context: Context, name: String?) {
    if (name.isNullOrBlank() || File(name).name != name) return
    try {
        File(context.filesDir, name).delete()
    } catch (_: Exception) {
    }
}

/**
 * Renders the interactive 1:1 crop to a new private square JPEG.
 *
 * [rotationDeg], [zoom] and the pan [offsetX]/[offsetY] (in view pixels of a [viewSize] square) are
 * the same values the preview shows; [SquareCrop] supplies the shared cover scale and bounds, and
 * the matrix uses the same translate-rotate-scale order so the saved square matches the preview.
 * Decoding is bounded, the output is capped at [maxPx], and any failure returns null while the
 * old photo stays untouched.
 */
fun saveSquareCrop(
    context: Context,
    source: String?,
    rotationDeg: Float,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    viewSize: Float,
    maxPx: Int = SquareCrop.OUTPUT_MAX_PX,
    prefix: String = "img-"
): String? {
    if (viewSize <= 0f || viewSize.isNaN() || viewSize.isInfinite()) return null
    val bitmap = loadStoredImage(context, source, 1600) ?: return null
    var out: Bitmap? = null
    return try {
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val rotation = SquareCrop.normalizeRotation(rotationDeg)
        val z = SquareCrop.zoomOf(zoom)
        val clamped = SquareCrop.clampPan(w, h, rotation, viewSize, z, offsetX, offsetY)
        val side = SquareCrop.outputSide(w, h, maxPx, z)
        val scale = SquareCrop.totalScale(w, h, rotation, viewSize, z)
        val ratio = side / viewSize
        out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = Matrix()
        matrix.postTranslate(-w / 2f, -h / 2f)
        matrix.postScale(scale * ratio, scale * ratio)
        matrix.postRotate(rotation)
        matrix.postTranslate(side / 2f + clamped[0] * ratio, side / 2f + clamped[1] * ratio)
        canvas.drawBitmap(bitmap, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        writePrivate(context, prefix, out, png = false)
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    } finally {
        out?.recycle()
        bitmap.recycle()
    }
}

/**
 * Older fixed square crop helper kept for existing callers and tests. [cx] and [cy] are the
 * centre of the crop window as fractions of the image, and [zoom] is how far in the window is
 * (1 = the full shorter side).
 */
fun cropStoredImage(
    context: Context,
    source: String?,
    cx: Float,
    cy: Float,
    zoom: Float,
    maxPx: Int = 1200,
    prefix: String = "img-"
): String? {
    val bitmap = loadStoredImage(context, source, 1600) ?: return null
    var square: Bitmap? = null
    var scaled: Bitmap? = null
    return try {
        val side = (minOf(bitmap.width, bitmap.height) / zoom.coerceIn(1f, 8f)).toInt()
            .coerceAtLeast(1).coerceAtMost(minOf(bitmap.width, bitmap.height))
        val left = ((bitmap.width * cx.coerceIn(0f, 1f)) - side / 2f).toInt()
            .coerceIn(0, (bitmap.width - side).coerceAtLeast(0))
        val top = ((bitmap.height * cy.coerceIn(0f, 1f)) - side / 2f).toInt()
            .coerceIn(0, (bitmap.height - side).coerceAtLeast(0))
        square = Bitmap.createBitmap(bitmap, left, top, side, side)
        scaled = if (side > maxPx) Bitmap.createScaledBitmap(square, maxPx, maxPx, true) else square
        writePrivate(context, prefix, scaled, png = false)
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    } finally {
        if (scaled != null && scaled !== square) scaled.recycle()
        if (square != null) square.recycle()
        bitmap.recycle()
    }
}

// Files become permanent by reference when Room commits. A process tag keeps recovery from
// collecting an in-flight crop in a second activity. No move or rewrite is needed at commit.
private val editRun = "img-edit-" + UUID.randomUUID().toString().take(8) + "-"
internal fun productEditPrefix(sessionId: String) = "$editRun$sessionId-"

internal fun recoverProductPhotos(context: Context, used: Set<String>) {
    context.filesDir.listFiles()?.forEach { file ->
        if (file.isFile && file.name.startsWith("img-edit-") && file.name.endsWith(".jpg") &&
            !file.name.startsWith(editRun) && file.name !in used) deleteStoredImage(context, file.name)
    }
}
