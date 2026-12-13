package com.snsr.urbill.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Whatsapp
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.snsr.urbill.data.ReceiptPdf
import com.snsr.urbill.data.ReceiptShare
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlin.math.max

/* ------------------------------------------------------------------ */
/* Receipt document                                                   */
/* ------------------------------------------------------------------ */

private val PAGE_INK = Color(0xFF202420)
private val PAGE_MUTED = Color(0xFF666C63)
private val PAGE_LINE = Color(0xFFDCE1D7)

@Composable
fun ReceiptDoc(
    state: AppState,
    bill: Bill,
    template: ReceiptTemplate = bill.details?.template ?: state.receiptTemplate,
    paper: PaperSize = bill.details?.paper ?: state.paper,
    compact: Boolean = false
) {
    val thermal = template == ReceiptTemplate.THERMAL
    val minimal = template == ReceiptTemplate.MINIMAL
    val shop = bill.details?.store ?: state.store
    val logo = bill.details?.showLogo ?: state.showLogo
    val footer = bill.details?.footer ?: state.thanks.takeIf { state.showReceiptFooter }.orEmpty()
    val taxId = registrationLines(bill.charges).joinToString("\n")
    // A correction changes how money was recorded. A credit sale still prints as Credit with
    // its paid/outstanding lines; every other sale prints the corrected tender.
    val paymentLabel = if (bill.method == PayMethod.CREDIT) bill.methodName ?: bill.method.label
    else bill.settledMethodName ?: bill.settledMethod?.label ?: bill.methodName ?: bill.method.label
    val showCustomer = !bill.customer.isNullOrBlank() || !bill.phone.isNullOrBlank()
    val charges = bill.charges
    val subtotal = if (bill.subtotalPaise > 0) bill.subtotalPaise else bill.items.sumOf { lineAmount(it) }
    val snapshot = bill.details?.takeIf { it.store != null }
    val ink = if (snapshot == null) state else state.copy(
        signature = snapshot.signature.map { Stroke(it) }, signatureImage = snapshot.signatureImage)
    val hasSignatureInk = ink.signature.isNotEmpty() || ink.signatureImage != null
    val showSignature = (snapshot?.showSignature ?: state.showSignature) && hasSignatureInk &&
        (!(snapshot?.signaturePaidOnly ?: state.signaturePaidOnly) || bill.status == BillStatus.PAID)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 10.dp else 14.dp))
            .background(Color.White)
            .padding(if (paper == PaperSize.MM58) 12.dp else if (compact) 14.dp else 18.dp)
    ) {
        if (thermal) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(shop.name, fontSize = 15.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = PAGE_INK, textAlign = TextAlign.Center)
                if (logo && shop.hasLogo) {
                    if (shop.logoPath != null) {
                        Spacer(Modifier.height(4.dp))
                        StoredImage(shop.logoPath, 30.dp, 6.dp)
                    } else {
                        Text(shop.logoEmoji, fontSize = 22.sp)
                    }
                }
                if (shop.address.isNotBlank())
                    Text(shop.address, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = PAGE_MUTED, textAlign = TextAlign.Center)
                if (shop.phone.isNotBlank())
                    Text(shop.phone, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = PAGE_MUTED)
                if (taxId.isNotBlank())
                    Text(taxId, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = PAGE_MUTED, textAlign = TextAlign.Center)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    if (logo && shop.hasLogo) {
                        if (shop.logoPath != null) {
                            StoredImage(shop.logoPath, 36.dp, 9.dp)
                        } else {
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFD4EAD9)),
                                contentAlignment = Alignment.Center
                            ) { Text(shop.logoEmoji, fontSize = 18.sp) }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(shop.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PAGE_INK)
                    if (shop.address.isNotBlank())
                        Text(shop.address, fontSize = 9.5.sp, color = PAGE_MUTED, lineHeight = 13.sp)
                    if (shop.phone.isNotBlank())
                        Text(shop.phone, fontSize = 9.5.sp, color = PAGE_MUTED)
                    if (taxId.isNotBlank())
                        Text(taxId, fontSize = 9.sp, color = PAGE_MUTED)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (charges.any { it.kind == "tax" }) "TAX INVOICE" else "BILL",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = PAGE_INK
                    )
                    Text(bill.no, fontSize = 10.5.sp, color = PAGE_MUTED)
                    Text("${bill.date} · ${bill.time}", fontSize = 9.5.sp, color = PAGE_MUTED)
                    Spacer(Modifier.height(6.dp))
                    StatusStamp(bill.status, small = true)
                    if (showSignature) {
                        Spacer(Modifier.height(5.dp))
                        SignatureBlock(ink, 84.dp, 32.dp)
                    }
                }
            }
        }

        if (thermal) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(bill.no, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = PAGE_MUTED)
                Text("${bill.date} ${bill.time}", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = PAGE_MUTED)
            }
            Spacer(Modifier.height(2.dp))
            StatusStamp(bill.status, small = true)
        }

        Spacer(Modifier.height(10.dp))
        if (!thermal) HorizontalDivider(if (minimal) PAGE_LINE else Color(0xFFEEF1EA))
        Spacer(Modifier.height(8.dp))

        if (showCustomer) {
            Column {
                if (!bill.customer.isNullOrBlank()) Text("Customer: ${bill.customer}", fontSize = 10.sp, color = PAGE_MUTED)
                if (!bill.phone.isNullOrBlank()) Text("Customer number: ${bill.phone}", fontSize = 10.sp, color = PAGE_MUTED)
            }
            Spacer(Modifier.height(8.dp))
        }

        // Item table
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text("ITEM", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PAGE_MUTED, modifier = Modifier.weight(1f), letterSpacing = 0.5.sp)
            Text("QTY", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PAGE_MUTED, modifier = Modifier.width(52.dp), textAlign = TextAlign.End)
            if (!thermal)
                Text("RATE", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PAGE_MUTED, modifier = Modifier.width(54.dp), textAlign = TextAlign.End)
            Text("AMOUNT", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PAGE_MUTED, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
        }
        HorizontalDivider(PAGE_LINE)
        Spacer(Modifier.height(5.dp))
        bill.items.forEach { l ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(
                    l.name,
                    fontSize = if (thermal) 9.5.sp else 10.sp,
                    color = PAGE_INK,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
                )
                Text(
                    fmtQty(l.qtyMilli, l.unit, l.customUnit).replace("× ", ""),
                    fontSize = if (thermal) 9.5.sp else 10.sp,
                    color = PAGE_MUTED,
                    modifier = Modifier.width(52.dp),
                    textAlign = TextAlign.End,
                    fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
                )
                if (!thermal)
                    Text(
                        inr(l.ratePaise),
                        fontSize = 10.sp, color = PAGE_MUTED,
                        modifier = Modifier.width(54.dp), textAlign = TextAlign.End
                    )
                Text(
                    inr(lineAmount(l)),
                    fontSize = if (thermal) 9.5.sp else 10.sp,
                    color = PAGE_INK,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(64.dp),
                    textAlign = TextAlign.End,
                    fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(PAGE_LINE)
        Spacer(Modifier.height(7.dp))

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            ReceiptTotalRow("Subtotal", inr(subtotal, true), thermal)
            if (bill.discountPaise > 0) ReceiptTotalRow("Discount", "− ${inr(bill.discountPaise, true)}", thermal)
            charges.forEach { ch ->
                val label = if (ch.method == "pct") "${ch.name} ${Money.text(ch.value)}%" else ch.name
                if (ch.amountPaise != 0L) ReceiptTotalRow(label, inr(ch.amountPaise, true), thermal)
            }
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(if (minimal) PAGE_INK else PAGE_LINE)
            Spacer(Modifier.height(5.dp))
            Row {
                Text("TOTAL", fontSize = if (thermal) 12.sp else 13.sp, fontWeight = FontWeight.Bold, color = PAGE_INK, fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif)
                Spacer(Modifier.width(14.dp))
                Text(inr(bill.totalPaise, true), fontSize = if (thermal) 13.sp else 16.sp, fontWeight = FontWeight.Bold, color = PAGE_INK, fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif)
            }
        }

        Spacer(Modifier.height(9.dp))
        HorizontalDivider(PAGE_LINE)
        Spacer(Modifier.height(7.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Payment: $paymentLabel",
                fontSize = 10.sp, color = PAGE_MUTED,
                fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
            )
            val received = bill.details?.receivedPaise
            if (bill.method == PayMethod.CASH && received != null) {
                Text("Cash received: ${inr(received, true)}", fontSize = 10.sp, color = PAGE_MUTED)
                if (received > bill.totalPaise) Text("Change: ${inr(received - bill.totalPaise, true)}", fontSize = 10.sp, color = PAGE_MUTED)
            }
            if (bill.method == PayMethod.CREDIT) {
                val paid = bill.paid
                Text("Paid: ${inr(paid, true)}", fontSize = 10.sp, color = PAGE_MUTED)
                Text("Outstanding: ${inr(bill.outstanding, true)}", fontSize = 10.sp, color = PAGE_MUTED)
            }
            if (bill.refunded > 0) Text("Refunded " + inr(bill.refunded, true), fontSize = 10.sp, color = PAGE_MUTED)
            if (bill.details?.uncertainDemo == true) Text("Legacy demo flag · review required", fontSize = 9.sp, color = PAGE_MUTED)
            if (bill.manualConfirm) Text("UPI confirmed by shopkeeper. Not bank verified.", fontSize = 8.5.sp, color = PAGE_MUTED)
            if (bill.demo) Text("Demonstration bill · not a real sale", fontSize = 8.5.sp, color = Color(0xFF8A5A00))
        }

        if (showSignature && thermal) {
            Spacer(Modifier.height(8.dp))
            SignatureBlock(ink, 96.dp, 30.dp)
        }

        if (footer.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(PAGE_LINE)
            Spacer(Modifier.height(7.dp))
            Text(
                footer,
                fontSize = if (thermal) 9.5.sp else 10.5.sp,
                color = PAGE_MUTED,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
            )
            Text("URbill by SNSR",
                fontSize = 8.sp,
                color = Color(0xFF9AA096),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReceiptTotalRow(label: String, value: String, thermal: Boolean) {
    Row(Modifier.padding(vertical = 1.dp)) {
        Text(label, fontSize = 10.sp, color = PAGE_MUTED, fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif)
        Spacer(Modifier.width(16.dp))
        Text(value, fontSize = 10.sp, color = PAGE_INK, fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif)
    }
}

@Composable
fun SignatureView(strokes: List<Stroke>, width: Dp, height: Dp) {
    Canvas(Modifier.size(width, height)) {
        strokes.forEach { stroke ->
            if (stroke.points.size >= 4) {
                val path = smoothedPath(stroke.points, size.width, size.height)
                drawPath(path, Color(0xFF202420), style = DrawStroke(width = 1.7f, cap = StrokeCap.Round))
            }
        }
    }
}

/** Rounded curve through the captured points. */
private fun smoothedPath(points: List<Float>, width: Float, height: Float): Path {
    val path = Path()
    fun x(i: Int) = points[i] * width
    fun y(i: Int) = points[i + 1] * height
    path.moveTo(x(0), y(0))
    val n = points.size
    var i = 0
    while (i + 2 < n) {
        val nextX = if (i + 4 < n) x(i + 4) else x(i + 2)
        val nextY = if (i + 5 < n) y(i + 4) else y(i + 2)
        val midX = (x(i + 2) + nextX) / 2
        val midY = (y(i + 2) + nextY) / 2
        path.quadraticTo(x(i + 2), y(i + 2), midX, midY)
        i += 2
    }
    path.lineTo(x(n - 2), y(n - 1))
    return path
}

@Composable
fun SignatureBlock(state: AppState, width: Dp, height: Dp) {
    if (state.signatureImage != null) {
        StoredImage(state.signatureImage, width, 4.dp)
    } else {
        SignatureView(state.signature, width, height)
    }
}

/* ------------------------------------------------------------------ */
/* Receipt screen                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun ReceiptScreen(store: AppStore, no: String) {
    val c = U
    val s = store.state
    val bill = s.bills.firstOrNull { it.no == no }
    if (bill == null) {
        ScreenScaffold(title = "Receipt", onBack = store::pop) {
            EmptyState(icon = Icons.Filled.Description, title = "Bill not found", body = "It may have been deleted.")
        }
        return
    }
    var template by remember(no) { mutableStateOf(bill.details?.template ?: s.receiptTemplate) }
    var paper by remember(no) { mutableStateOf(bill.details?.paper ?: s.paper) }
    var signature by remember(no) { mutableStateOf(bill.details?.showSignature ?: s.showSignature) }
    var paidOnly by remember(no) { mutableStateOf(bill.details?.signaturePaidOnly ?: s.signaturePaidOnly) }
    val widthFactor = when (paper) {
        PaperSize.A4 -> 1f
        PaperSize.A5 -> 0.84f
        PaperSize.MM80 -> 0.72f
        PaperSize.MM58 -> 0.6f
    }
    ScreenScaffold(
        title = "Receipt",
        sub = "${bill.no} · ${bill.methodName ?: bill.method.label}",
        onBack = store::pop
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            LazyRowTemplates(template) { template = it }
            Spacer(Modifier.height(6.dp))
            LazyRowPaper(paper) { paper = it }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Signature", signature) { signature = !signature }
                ChoiceChip("Paid only", paidOnly) { paidOnly = !paidOnly }
            }
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.surface2)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.fillMaxWidth(widthFactor)) {
                    ReceiptDoc(s.copy(showSignature = signature, signaturePaidOnly = paidOnly),
                        bill.copy(details = bill.details?.copy(showSignature = signature, signaturePaidOnly = paidOnly)),
                        template, paper)
                }
                Spacer(Modifier.height(8.dp))
                Text(tr("Save, share, WhatsApp and print open other apps on this phone."),
                    fontSize = 11.sp, color = c.ink3, textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(12.dp))
            SectionLabel("Receipt actions")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReceiptAction("Save PDF", Icons.Filled.Download) { store.openSheet(SheetRoute.Share("save-pdf", no)) }
                ReceiptAction("Share PDF", Icons.Filled.Share) { store.openSheet(SheetRoute.Share("share-pdf", no)) }
                ReceiptAction("WhatsApp", Icons.Filled.Whatsapp) { store.openSheet(SheetRoute.Share("whatsapp", no)) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReceiptAction("Print", Icons.Filled.Print) { store.openSheet(SheetRoute.Share("print", no)) }
                ReceiptAction("Share Text", Icons.Filled.Description) { store.openSheet(SheetRoute.Share("text", no)) }
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Image, null, tint = c.ink3, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Templates and paper sizes also apply to the PDF."), fontSize = 12.sp, color = c.ink3)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun RowScope.ReceiptAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    val c = U
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = c.ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = c.ink2, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LazyRowTemplates(active: ReceiptTemplate, onChange: (ReceiptTemplate) -> Unit) {
    Segmented(
        options = listOf("Modern", "Minimal", "Thermal"),
        selected = ReceiptTemplate.entries.indexOf(active),
        onSelect = { onChange(ReceiptTemplate.entries[it]) },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LazyRowPaper(active: PaperSize, onChange: (PaperSize) -> Unit) {
    Segmented(
        options = listOf("A4", "A5", "58 mm", "80 mm"),
        selected = PaperSize.entries.indexOf(active),
        onSelect = { onChange(PaperSize.entries[it]) },
        modifier = Modifier.fillMaxWidth()
    )
}

/* ------------------------------------------------------------------ */
/* Share, save and print                                              */
/* ------------------------------------------------------------------ */

/** What the share sheet is doing right now. */
private sealed interface SharePhase {
    data object Working : SharePhase
    data object Ready : SharePhase
    data class Done(val headline: String, val detail: String) : SharePhase
    data class Problem(val headline: String, val detail: String) : SharePhase
}

@Composable
fun ShareSheet(store: AppStore, mode: String, bill: Bill) {
    val c = U
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val titles = mapOf(
        "save-pdf" to "Save PDF",
        "share-pdf" to "Share PDF",
        "whatsapp" to "Send on WhatsApp",
        "print" to "Print receipt",
        "text" to "Share text"
    )
    var phase by remember(mode) { mutableStateOf<SharePhase>(SharePhase.Working) }
    // Filled by the LaunchedEffect below, then handed to the system file picker.
    var pdfFile by remember(mode, bill.id) { mutableStateOf<java.io.File?>(null) }
    // The system file picker creates the destination, then the PDF is copied into it.
    val savePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { target ->
        val file = pdfFile
        if (target == null) {
            phase = SharePhase.Problem("Save cancelled", "No file was created.")
        } else if (file == null) {
            phase = SharePhase.Problem("Nothing to save", "The receipt could not be prepared.")
        } else {
            scope.launch {
                val result = withContext(Dispatchers.IO) { ReceiptShare.copyTo(context, file, target) }
                phase = when (result) {
                    is ReceiptShare.ShareResult.Opened ->
                        SharePhase.Done("PDF saved", "${file.name} was written to the folder you chose.")
                    is ReceiptShare.ShareResult.Unavailable ->
                        SharePhase.Problem("Could not save", result.message)
                    is ReceiptShare.ShareResult.Failed ->
                        SharePhase.Problem("Could not save", result.message)
                }
            }
        }
    }

    LaunchedEffect(mode, bill.id) {
        phase = SharePhase.Working
        val state = store.state
        val prepared = withContext(Dispatchers.IO) {
            try {
                ReceiptPdf.build(context, state, bill)
            } catch (e: Exception) {
                e
            }
        }
        if (prepared is Exception) {
            phase = SharePhase.Problem(
                "Could not prepare the receipt",
                prepared.message ?: "The PDF could not be written."
            )
            return@LaunchedEffect
        }
        val file = prepared as java.io.File
        pdfFile = file
        phase = when (mode) {
            "save-pdf" -> SharePhase.Ready
            "share-pdf" -> report(ReceiptShare.sharePdf(context, file, "Receipt ${bill.no}"))
            "whatsapp" -> report(ReceiptShare.shareToWhatsApp(context, file, whatsAppText(store, bill)))
            "print" -> {
                if (ReceiptShare.print(context, file, "URbill receipt ${bill.no}")) {
                    SharePhase.Done("Print dialog opened", "Choose a printer to finish printing ${file.name}.")
                } else {
                    SharePhase.Problem(
                        "No print service",
                        "This phone has no print service installed, so the receipt was not printed."
                    )
                }
            }
            "text" -> report(ReceiptShare.shareText(context, ReceiptPdf.plainText(state, bill), "Receipt ${bill.no}"))
            else -> SharePhase.Problem("Unknown action", "Nothing was shared.")
        }
    }

    UrbSheet(
        title = titles[mode] ?: "Share",
        sub = "Receipt ${bill.no}",
        onClose = store::closeSheet,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    mode == "save-pdf" && phase is SharePhase.Ready -> Btn(
                        "Choose folder",
                        { savePicker.launch(ReceiptPdf.fileName(bill)) },
                        size = BtnSize.LG,
                        modifier = Modifier.weight(1f)
                    )
                    phase is SharePhase.Working -> Unit
                    else -> Btn("Done", store::closeSheet, size = BtnSize.LG, modifier = Modifier.weight(1f))
                }
            }
        }
    ) {
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Description, null, tint = c.primary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("URbill receipt · ${bill.no}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    Text("${inr(bill.totalPaise, true)} · ${bill.methodName ?: bill.method.label}", fontSize = 12.sp, color = c.ink3)
                }
            }
            Spacer(Modifier.height(14.dp))
            when (val p = phase) {
                is SharePhase.Working -> {
                    ProgressBar(0)
                    Spacer(Modifier.height(6.dp))
                    Text(tr("Preparing the PDF…"), fontSize = 12.sp, color = c.ink3)
                }
                is SharePhase.Ready -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, null, tint = c.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("PDF ready"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(tr("Choose where to save it. The file is a real PDF of this bill."),
                        fontSize = 12.5.sp, color = c.ink3, lineHeight = 18.sp
                    )
                }
                is SharePhase.Done -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, null, tint = c.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(p.headline, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(p.detail, fontSize = 12.5.sp, color = c.ink3, lineHeight = 18.sp)
                }
                is SharePhase.Problem -> {
                    Text(p.headline, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.danger)
                    Spacer(Modifier.height(6.dp))
                    Text(p.detail, fontSize = 12.5.sp, color = c.ink3, lineHeight = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (mode == "whatsapp") {
            val hasWhatsApp = remember { ReceiptShare.isInstalled(context, "com.whatsapp") }
            if (!hasWhatsApp) {
                NoteBox(
                    "WhatsApp is not installed. Use Share PDF to send the receipt another way.",
                    "amber"
                )
            } else if (bill.phone != null) {
                NoteBox("Opens a WhatsApp chat. Choose the customer at +91 ${bill.phone} in WhatsApp.", icon = Icons.Filled.Whatsapp)
            } else {
                NoteBox("Opens WhatsApp. Choose the customer there; no number is saved on this bill.", icon = Icons.Filled.Whatsapp)
            }
        }
        if (mode == "print") {
            NoteBox("Uses the Android print service and any printer this phone can already reach.", tone = "green")
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Maps a share attempt to the phase the sheet shows. */
private fun report(result: ReceiptShare.ShareResult): SharePhase = when (result) {
    is ReceiptShare.ShareResult.Opened ->
        SharePhase.Done("Sent", "The receipt was handed to the app you chose.")
    is ReceiptShare.ShareResult.Unavailable ->
        SharePhase.Problem("Not available", result.message)
    is ReceiptShare.ShareResult.Failed ->
        SharePhase.Problem("Could not share", result.message)
}

/** Short caption that travels with the PDF on WhatsApp. */
private fun whatsAppText(store: AppStore, bill: Bill): String {
    val shop = bill.details?.store ?: store.state.store
    return "${shop.name} · bill ${bill.no} · ${inr(bill.totalPaise, true)}"
}


/* ------------------------------------------------------------------ */
/* Signature                                                          */
/* ------------------------------------------------------------------ */

@Composable
fun SignatureScreen(store: AppStore) {
    val c = U
    val s = store.state
    val strokes = store.signatureStrokes
    val redoStack = store.signatureRedo
    var current by remember { mutableStateOf(mutableListOf<Offset>()) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val uploadSignature = rememberBrandImagePicker(store, logo = false, savedMessage = "Signature image added") { name ->
        store.set { it.copy(signatureImage = name, showSignature = true) }
    }

    fun saveSignature() {
        if (strokes.isEmpty() || canvasSize.width == 0) return
        // Trim empty space and keep the drawing aspect ratio.
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE
        strokes.forEach { stroke ->
            stroke.forEach { p ->
                minX = minOf(minX, p.x); minY = minOf(minY, p.y)
                maxX = maxOf(maxX, p.x); maxY = maxOf(maxY, p.y)
            }
        }
        val pad = 10f
        minX -= pad; minY -= pad; maxX += pad; maxY += pad
        val side = maxOf(maxX - minX, maxY - minY)
        // A tap with no movement gives a zero-size box; dividing by it would store NaN points.
        if (side <= 0f) return
        val cx = (minX + maxX) / 2
        val cy = (minY + maxY) / 2
        val left = cx - side / 2
        val top = cy - side / 2
        val normalized = strokes.map { stroke ->
            Stroke(stroke.flatMap { p -> listOf((p.x - left) / side, (p.y - top) / side) })
        }.filter { it.points.size >= 4 }
        if (normalized.isEmpty()) return
        store.set { it.copy(signature = normalized, signatureImage = null, showSignature = true) }
        store.signatureStrokes = emptyList()
        store.signatureRedo = emptyList()
        store.toast("Signature saved")
    }

    ScreenScaffold(
        title = "Signature",
        sub = "Draw with your finger",
        onBack = store::pop,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Undo", {
                    if (strokes.isNotEmpty()) {
                        store.signatureRedo = redoStack + listOf(strokes.last())
                        store.signatureStrokes = strokes.dropLast(1)
                    }
                }, variant = BtnVariant.OUTLINE, size = BtnSize.LG, enabled = strokes.isNotEmpty())
                Btn("Redo", {
                    if (redoStack.isNotEmpty()) {
                        store.signatureStrokes = strokes + listOf(redoStack.last())
                        store.signatureRedo = redoStack.dropLast(1)
                    }
                }, variant = BtnVariant.OUTLINE, size = BtnSize.LG, enabled = redoStack.isNotEmpty())
                Btn("Save", { saveSignature() }, size = BtnSize.LG, modifier = Modifier.weight(1f), enabled = strokes.isNotEmpty())
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            CardBox(pad = 0.dp) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Color.White)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    current = mutableListOf(offset)
                                    store.signatureRedo = emptyList()
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    current.add(change.position)
                                },
                                onDragEnd = {
                                    if (current.size > 1) store.signatureStrokes = strokes + listOf(current.toList())
                                    current = mutableListOf()
                                },
                                onDragCancel = { current = mutableListOf() }
                            )
                        }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val step = 18.dp.toPx()
                        var x = step
                        while (x < size.width) {
                            var y = step
                            while (y < size.height) {
                                drawCircle(Color(0xFFEDEFEA), radius = 1.1f, center = Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                        val baseline = size.height * 0.78f
                        drawLine(Color(0xFFD8DDD4), Offset(24f, baseline), Offset(size.width - 24f, baseline), strokeWidth = 1.5f)
                        drawLine(Color(0xFFB9C2B8), Offset(size.width * 0.6f, baseline + 26f), Offset(size.width - 24f, baseline + 26f), strokeWidth = 1.5f)
                        strokes.forEach { stroke ->
                            if (stroke.size > 1) {
                                val path = Path()
                                path.moveTo(stroke[0].x, stroke[0].y)
                                for (i in 1 until stroke.size) path.lineTo(stroke[i].x, stroke[i].y)
                                drawPath(path, Color(0xFF161F19), style = DrawStroke(width = 3.4f, cap = StrokeCap.Round))
                            }
                        }
                        if (current.size > 1) {
                            val path = Path()
                            path.moveTo(current[0].x, current[0].y)
                            for (i in 1 until current.size) path.lineTo(current[i].x, current[i].y)
                            drawPath(path, Color(0xFF161F19), style = DrawStroke(width = 3.4f, cap = StrokeCap.Round))
                        }
                    }
                    if (strokes.isEmpty() && current.isEmpty() && s.signatureImage == null) {
                        Text(tr("Sign here"),
                            fontFamily = Inter,
                            fontSize = 13.sp,
                            color = Color(0xFF9AA096),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Clear", strokes.isEmpty() && s.signature.isEmpty()) {
                    store.signatureStrokes = emptyList()
                    store.signatureRedo = emptyList()
                    current = mutableListOf()
                    store.set { it.copy(signature = emptyList()) }
                }
                ChoiceChip("Upload image", false) { uploadSignature() }
                ChoiceChip("Show on receipt", s.showSignature) { store.set { it.copy(showSignature = !it.showSignature) } }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Paid receipts only", s.signaturePaidOnly) { store.set { it.copy(signaturePaidOnly = !it.signaturePaidOnly) } }
            }
            Spacer(Modifier.height(12.dp))
            if (s.signature.isNotEmpty() || s.signatureImage != null) {
                CardBox {
                    Text(tr("Saved signature"), fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
                        contentAlignment = Alignment.Center
                    ) { SignatureBlock(s, 160.dp, 54.dp) }
                    Spacer(Modifier.height(6.dp))
                    Text(tr("Remove signature"),
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = c.danger,
                        modifier = Modifier.clickable {
                            store.set { it.copy(signature = emptyList(), signatureImage = null, showSignature = false) }
                            store.signatureStrokes = emptyList()
                            store.signatureRedo = emptyList()
                        }.padding(vertical = 4.dp)
                    )
                }
            } else {
                NoteBox("Draw with your finger, or upload a picture of your signature.")
            }
            Spacer(Modifier.height(10.dp))
            NoteBox("Empty space is cropped when you save. The signature stays on this phone.", "green")
            Spacer(Modifier.height(20.dp))
        }
    }
}
