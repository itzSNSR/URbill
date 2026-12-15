package com.snsr.urbill.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.app.NotificationManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.NoPhotography
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ScannerScreen(store: AppStore, mode: String) {
    val c = U
    val s = store.state
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    val scanner = store.stack.lastOrNull() as? Route.Scanner
    val assignment = store.editor

    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var askedOnce by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var hasFlash by remember { mutableStateOf(false) }
    var torch by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf("") }
    var unknown by remember { mutableStateOf<String?>(null) }
    var linkCode by remember { mutableStateOf<String?>(null) }
    // A barcode that belongs to a hidden product: the scanner never adds it silently.
    var hiddenMatch by remember { mutableStateOf<Pair<String, String>?>(null) }
    var lastMessage by remember { mutableStateOf<String?>(null) }
    val debounce = remember { ScanDebounce() }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        askedOnce = true
        if (ok) cameraError = null
    }

    // Returning from system settings must pick up a permission granted outside the app.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(granted) {
        if (granted) {
            store.camPerm = "granted"
            store.camError = false
        }
    }

    /*
     * Scanner feedback.
     *
     * The old tone was a 70 ms beep at 45% of the music stream, which is inaudible over a shop
     * counter. It is now a full-volume, 150 ms beep on the music stream: the phone's own media
     * volume still scales it, so the phone is never louder than the owner set it to. Silent or
     * "do not disturb" mode skips the sound and keeps the vibration, and a phone with the media
     * volume at zero also gets only the vibration.
     */
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val tone = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(Unit) { onDispose { try { tone?.release() } catch (_: Exception) {} } }

    fun soundAllowed(): Boolean {
        val manager = audio ?: return true
        return try {
            if (manager.ringerMode == AudioManager.RINGER_MODE_SILENT) return false
            if (manager.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0) return false
            // "Total silence" (do not disturb) mutes media too. Reading the current interruption
            // filter needs no permission, unlike getNotificationPolicy().
            val filter = NotificationManagerCompat.from(context).currentInterruptionFilter
            if (filter == NotificationManager.INTERRUPTION_FILTER_NONE) return false
            true
        } catch (_: Exception) {
            true
        }
    }

    fun feedback(ok: Boolean) {
        if (s.barcode.sound && soundAllowed()) {
            try {
                tone?.startTone(if (ok) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_NACK, 150)
            } catch (_: Exception) {
            }
        }
        if (s.barcode.vibrate) {
            try {
                val vib = context.getSystemService(Vibrator::class.java)
                val effect = if (ok) VibrationEffect.createOneShot(28, VibrationEffect.DEFAULT_AMPLITUDE)
                else VibrationEffect.createWaveform(longArrayOf(0, 25, 45, 25), -1)
                vib?.vibrate(effect)
            } catch (_: Exception) {
            }
        }
    }

    fun stepFor(p: Product) = if (p.unit == SellUnit.KG || p.unit == SellUnit.L) 250L else 1000L

    fun handleCode(raw: String) {
        val code = normBarcode(raw)
        if (code.isBlank()) return
        if (mode == "assign") {
            if (assignment != null && scanner != null && store.acceptBarcode(assignment, scanner, code)) {
                feedback(true)
                store.toast("Barcode $code added to the product")
            }
            return
        }
        val product = findProductByBarcode(s.products, code)
        if (product == null) {
            feedback(false)
            val hiddenProduct = findProductByBarcodeIncludingHidden(s.products, code)
            if (hiddenProduct != null) hiddenMatch = hiddenProduct.id to code else unknown = code
            return
        }
        if (product.currency != s.currency) {
            feedback(false)
            store.toast("${product.name} · ${product.currency.code} ≠ ${s.currency.code}")
            return
        }
        if (isWeighted(product.unit)) {
            val line = s.linesOf(product.id).firstOrNull()
            feedback(true)
            store.openSheet(SheetRoute.Qty(product.id, line?.id, fromScan = code))
        } else {
            if (!store.addToCart(product)) return
            store.set { it.copy(lastScan = LastScan(product.id, code, 1000L, System.currentTimeMillis())) }
            feedback(true)
            lastMessage = "${product.name} added · ${inr(product.pricePaise)}"
            if (!s.barcode.continuous) store.pop()
        }
    }

    fun handleRead(read: BarcodeRead) {
        // A dialog is open: hold the scan until the owner answers, never queue a second code.
        if (scanPaused(unknown, linkCode, hiddenMatch?.first)) return
        val code = normBarcode(read.text)
        if (code.isBlank()) return
        if (!debounce.accept(code, SystemClock.elapsedRealtime())) return
        handleCode(code)
    }

    fun undoLastScan() {
        val scan = store.state.lastScan ?: return
        val line = store.state.cart.lastOrNull { it.productId == scan.productId } ?: return
        val step = scan.addedMilli
        store.stepLine(line.id, -step)
        store.set { it.copy(lastScan = null) }
        lastMessage = "Last scan undone"
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // Header
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Filled.Close, "Close scanner", { store.pop() }, size = 40.dp, tone = "soft")
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(
                        if (mode == "assign") "Scan barcode" else "Scan into bill",
                        fontFamily = Inter,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink
                    )
                    Text(
                        if (granted) "Camera · works offline" else "Camera permission needed",
                        fontFamily = Inter,
                        fontSize = 11.5.sp,
                        color = c.ink3
                    )
                }
                TagChip(if (granted) "Live" else "Paused", if (granted) "green" else "amber")
            }

            // Preview
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF141C16))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            ) {
                if (granted) {
                    CameraBarcodePreview(
                        modifier = Modifier.fillMaxSize(),
                        torchOn = torch,
                        onTorchAvailable = { hasFlash = it },
                        onBarcode = { handleRead(it) },
                        onCameraError = { cameraError = it },
                        // Hold the camera while a correction dialog is open, then resume.
                        paused = scanPaused(unknown, linkCode, hiddenMatch?.first)
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        val inset = size.width * 0.12f
                        val top = size.height * 0.16f
                        val bottom = size.height * 0.72f
                        val corner = 26f
                        val stroke = 3f
                        val white = Color.White.copy(alpha = 0.9f)
                        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                            drawLine(white, Offset(x, y), Offset(x + dx, y), strokeWidth = stroke)
                            drawLine(white, Offset(x, y), Offset(x, y + dy), strokeWidth = stroke)
                        }
                        corner(inset, top, corner, corner)
                        corner(size.width - inset, top, -corner, corner)
                        corner(inset, bottom, corner, -corner)
                        corner(size.width - inset, bottom, -corner, -corner)
                        drawLine(
                            Color.White.copy(alpha = 0.35f),
                            Offset(inset + 8f, (top + bottom) / 2),
                            Offset(size.width - inset - 8f, (top + bottom) / 2),
                            strokeWidth = 1.5f
                        )
                    }
                    Text(
                        if (hasFlash && torch) "Torch on · hold a barcode inside the frame"
                        else "Point the camera at a barcode",
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.62f),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
                    )
                    cameraError?.let { message ->
                        Row(
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.NoPhotography, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Camera error: $message. Enter the barcode by hand.",
                                fontFamily = Inter,
                                fontSize = 11.5.sp,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    val blocked = askedOnce && activity != null &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.NoPhotography,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (blocked) "Camera is turned off for URbill"
                            else "Allow the camera to scan",
                            fontFamily = Inter,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (blocked)
                                "Open the phone settings, allow Camera for URbill, then come back. The preview only reads the barcode on this phone."
                            else
                                "The preview is used only to read a barcode. No photo or video is saved, uploaded or shared.",
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        if (blocked) {
                            Btn("Open settings", {
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                    )
                                } catch (_: Exception) {
                                    store.toast("Open Settings › Apps › URbill › Permissions")
                                }
                            }, size = BtnSize.MD)
                        } else {
                            Btn("Allow camera", {
                                askedOnce = true
                                permission.launch(Manifest.permission.CAMERA)
                            }, size = BtnSize.MD)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(tr("You can always type the barcode below."),
                            fontFamily = Inter,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                }
                if (s.cart.isNotEmpty()) {
                    Row(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Bill · "), fontFamily = Inter, fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            inr(s.total),
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            // Sheet-like panel
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(c.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Scan controls
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Continuous scanning"),
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.ink,
                        modifier = Modifier.weight(1f)
                    )
                    UrbSwitch(s.barcode.continuous, { v -> store.set { it.copy(barcode = it.barcode.copy(continuous = v)) } })
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScannerToggle(
                        if (hasFlash) "Torch" else "No torch",
                        Icons.Filled.FlashOn,
                        torch && hasFlash,
                        enabled = hasFlash && granted
                    ) { torch = !torch }
                    ScannerToggle("Sound", Icons.Filled.VolumeUp, s.barcode.sound) {
                        store.set { it.copy(barcode = it.barcode.copy(sound = !it.barcode.sound)) }
                    }
                    ScannerToggle("Vibration", Icons.Filled.Vibration, s.barcode.vibrate) {
                        store.set { it.copy(barcode = it.barcode.copy(vibrate = !it.barcode.vibrate)) }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Field(null, manual, { manual = it.filter { ch -> !ch.isWhitespace() } }, placeholder = "Enter barcode manually", leadingIcon = Icons.Filled.Keyboard)
                    }
                    Spacer(Modifier.width(6.dp))
                    Btn("Add", { handleCode(manual); manual = "" }, size = BtnSize.MD, enabled = manual.isNotBlank())
                }
                Spacer(Modifier.height(4.dp))
                Text(tr("Leading zeros are kept. The code is stored as text, never as a number."),
                    fontFamily = Inter,
                    fontSize = 11.sp,
                    color = c.ink3
                )

                lastMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    NoteBox(it, tone = "green")
                }

                if (s.cart.isNotEmpty() && mode != "assign") {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Recent scans"),
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.ink3,
                            modifier = Modifier.weight(1f)
                        )
                        if (s.lastScan != null) {
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { undoLastScan() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Undo, null, tint = c.primary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr("Undo last"), fontFamily = Inter, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = c.primary)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Column(
                        Modifier.heightIn(max = 168.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        s.cart.takeLast(5).reversed().forEach { line ->
                            ScanLineRow(store, line, stepFor = {
                                val p = s.products.firstOrNull { it.id == line.productId }
                                if (p != null) stepFor(p) else 1000L
                            })
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(tr("Decoding runs fully offline on this phone. If a barcode is not readable, type it above."),
                    fontFamily = Inter,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = c.ink3
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("Done", { store.pop() }, size = BtnSize.MD, modifier = Modifier.weight(1f))
                    if (mode == "assign") {
                        Btn("Cancel", { store.pop() }, variant = BtnVariant.OUTLINE, size = BtnSize.MD, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }

    hiddenMatch?.let { match ->
        val product = store.state.products.firstOrNull { it.id == match.first }
        if (product == null) {
            hiddenMatch = null
        } else {
            val code = match.second
            val sameCurrency = product.currency == s.currency
            UrbDialog(
                title = "${product.name} is hidden",
                body = "$code belongs to ${product.name}, which is hidden from Billing. " +
                    if (sameCurrency) "Unhide it to add it to this bill."
                    else "Unhide it to use it again. Its price is in ${product.currency.code}, not ${s.currency.code}.",
                icon = Icons.Filled.VisibilityOff,
                tone = "warn",
                onDismiss = { hiddenMatch = null },
                actions = {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Btn(
                            if (sameCurrency) "Unhide and add" else "Unhide product",
                            {
                                hiddenMatch = null
                                if (store.setProductsHidden(setOf(product.id), false) == 0) return@Btn
                                val unhidden = store.state.products.firstOrNull { it.id == product.id } ?: product
                                if (!sameCurrency) return@Btn
                                if (isWeighted(unhidden.unit)) {
                                    val line = store.state.linesOf(unhidden.id).firstOrNull()
                                    feedback(true)
                                    store.openSheet(SheetRoute.Qty(unhidden.id, line?.id, fromScan = code))
                                } else if (store.addToCart(unhidden)) {
                                    store.set { it.copy(lastScan = LastScan(unhidden.id, code, 1000L, System.currentTimeMillis())) }
                                    feedback(true)
                                    lastMessage = "${unhidden.name} added · ${inr(unhidden.pricePaise)}"
                                    if (!s.barcode.continuous) store.pop()
                                }
                            },
                            size = BtnSize.MD, full = true
                        )
                        Btn("Cancel", { hiddenMatch = null }, variant = BtnVariant.TEXT, size = BtnSize.MD, full = true)
                    }
                }
            )
        }
    }

    unknown?.let { code ->
        UrbDialog(
            title = "Unknown barcode",
            body = "$code is not linked to any product. Create a new product with this code, or link it to an existing product.",
            icon = Icons.Filled.Info,
            tone = "warn",
            onDismiss = { unknown = null },
            actions = {
                // Three long labels never fit one line on a narrow phone, so they stack full width.
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("Create product", {
                        unknown = null
                        store.push(Route.Editor(barcode = code))
                    }, icon = Icons.Filled.Add, size = BtnSize.MD, full = true)
                    Btn("Link existing", {
                        unknown = null
                        linkCode = code
                    }, icon = Icons.Filled.Link, variant = BtnVariant.OUTLINE, size = BtnSize.MD, full = true)
                    Btn("Cancel", { unknown = null }, variant = BtnVariant.TEXT, size = BtnSize.MD, full = true)
                }
            }
        )
    }

    linkCode?.let { code ->
        val products = store.state.products.filter { !it.archived && it.currency == store.state.currency }
        UrbDialog(
            title = "Link $code",
            body = "Choose the product that owns this barcode. One barcode maps to one product.",
            onDismiss = { linkCode = null },
            actions = {
                Btn("Cancel", { linkCode = null }, variant = BtnVariant.TEXT)
            },
            content = {
                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    products.take(12).forEach { p ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    store.saveProduct(p.copy(barcodes = (p.barcodes + code).distinct()))
                                    linkCode = null
                                    store.toast("$code linked to ${p.name}")
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(U.pastel(p.color)),
                                contentAlignment = Alignment.Center
                            ) { ProductVisual(p.visual, 24.dp, p.name, ring = false) }
                            Spacer(Modifier.width(9.dp))
                            Text(
                                p.name,
                                fontFamily = Inter,
                                fontSize = 13.5.sp,
                                color = U.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(inr(p.pricePaise), fontFamily = Inter, fontSize = 12.sp, color = U.ink3)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun ScannerToggle(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    on: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val c = U
    val tint = when {
        !enabled -> c.ink3.copy(alpha = 0.45f)
        on -> c.onPrimarySoft
        else -> c.ink3
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (on && enabled) c.primarySoft else c.surface2)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            fontFamily = Inter,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

@Composable
private fun ScanLineRow(store: AppStore, line: CartLine, stepFor: () -> Long) {
    val c = U
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(c.surface2)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(c.pastel(line.color)),
            contentAlignment = Alignment.Center
        ) { ProductVisual(line.visual, 24.dp, line.name, ring = false) }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                line.name,
                fontFamily = Inter,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text("${inr(lineAmount(line))} · ${fmtQty(line.qtyMilli, line.unit, line.customUnit)}",
                fontFamily = Inter,
                fontSize = 11.sp,
                color = c.ink3,
                maxLines = 1
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(c.surface)
                    .clickable { store.stepLine(line.id, -stepFor()) },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Remove, "Reduce ${line.name}", tint = c.ink, modifier = Modifier.size(14.dp)) }
            Spacer(Modifier.width(4.dp))
            Text(
                fmtQty(line.qtyMilli, line.unit, line.customUnit).replace("× ", ""),
                fontFamily = Inter,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = c.ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .widthIn(min = 44.dp)
                    .clickable { store.openSheet(SheetRoute.Qty(line.productId, line.id)) }
            )
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(c.primary)
                    .clickable { store.stepLine(line.id, stepFor()) },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Add, "Increase ${line.name}", tint = c.onPrimary, modifier = Modifier.size(14.dp)) }
        }
    }
}

internal fun scanPaused(unknown: String?, linking: String?, hidden: String? = null) =
    unknown != null || linking != null || hidden != null
