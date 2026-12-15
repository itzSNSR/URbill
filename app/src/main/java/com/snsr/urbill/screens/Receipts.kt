package com.snsr.urbill.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.snsr.urbill.BrandMark
import com.snsr.urbill.data.ReceiptPdf
import com.snsr.urbill.data.ReceiptShare
import com.snsr.urbill.data.deleteStoredImage
import com.snsr.urbill.data.loadStoredImage
import com.snsr.urbill.data.saveBrandImage
import com.snsr.urbill.data.saveSignatureImage
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    // RATE prints the saved per-unit rate and the unit it was saved against, so a custom unit or
    // an owner-entered price still shows. The column keeps its 54 dp floor and only widens when a
    // value is genuinely wider, and the header uses the same width so the columns stay aligned.
    val money = bill.currency
    val rateTexts = bill.items.map { ReceiptPdf.rateLabel(bill, it) }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val rateColumn = if (thermal) 0.dp else {
        val widest = rateTexts.maxOfOrNull { text ->
            measurer.measure(
                AnnotatedString(text),
                TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Normal)
            ).size.width
        } ?: 0
        with(density) { widest.toDp() }.coerceAtLeast(54.dp).coerceAtMost(74.dp)
    }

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
                if (!bill.phone.isNullOrBlank()) Text("Customer number: ${bill.fullPhone() ?: bill.phone}", fontSize = 10.sp, color = PAGE_MUTED)
            }
            Spacer(Modifier.height(8.dp))
        }

        // Item table
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text("ITEM", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PAGE_MUTED, modifier = Modifier.weight(1f), letterSpacing = 0.5.sp)
            Text("QTY", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PAGE_MUTED, modifier = Modifier.width(52.dp), textAlign = TextAlign.End)
            if (!thermal)
                Text("RATE", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PAGE_MUTED, modifier = Modifier.width(rateColumn), textAlign = TextAlign.End)
            Text("AMOUNT", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = PAGE_MUTED, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
        }
        HorizontalDivider(PAGE_LINE)
        Spacer(Modifier.height(5.dp))
        bill.items.forEachIndexed { index, l ->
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
                        rateTexts[index],
                        fontSize = 10.sp, color = PAGE_MUTED,
                        modifier = Modifier.width(rateColumn), textAlign = TextAlign.End,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                Text(
                    inr(lineAmount(l), false, money),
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
            ReceiptTotalRow("Subtotal", inr(subtotal, true, money), thermal)
            if (bill.discountPaise > 0) ReceiptTotalRow("Discount", "− ${inr(bill.discountPaise, true, money)}", thermal)
            charges.forEach { ch ->
                val label = if (ch.method == "pct") "${ch.name} ${Money.bpText(ch.value.toInt())}%" else ch.name
                if (ch.amountPaise != 0L) ReceiptTotalRow(label, inr(ch.amountPaise, true, money), thermal)
            }
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(if (minimal) PAGE_INK else PAGE_LINE)
            Spacer(Modifier.height(5.dp))
            Row {
                Text("TOTAL", fontSize = if (thermal) 12.sp else 13.sp, fontWeight = FontWeight.Bold, color = PAGE_INK, fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif)
                Spacer(Modifier.width(14.dp))
                Text(inr(bill.totalPaise, true, money), fontSize = if (thermal) 13.sp else 16.sp, fontWeight = FontWeight.Bold, color = PAGE_INK, fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif)
            }
        }

        Spacer(Modifier.height(9.dp))
        HorizontalDivider(PAGE_LINE)
        Spacer(Modifier.height(7.dp))
        /*
         * The signature sits bottom-right, beside the payment details, in every template. Section 10
         * moved it here from the header: a shop signature belongs next to the payment facts it
         * confirms, not under the bill title. A 58 mm roll is too narrow for two columns, so it
         * stacks right-aligned instead of squeezing the payment text.
         */
        val stacked = thermal || paper == PaperSize.MM58
        if (showSignature && !stacked) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    PaymentDetails(bill, paymentLabel, money, thermal)
                }
                Spacer(Modifier.width(8.dp))
                SignatureBlock(ink, 100.dp, 30.dp)
            }
        } else {
            PaymentDetails(bill, paymentLabel, money, thermal)
            if (showSignature) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SignatureBlock(ink, 104.dp, 30.dp)
                }
            }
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
        }

        /*
         * The optional "Made with URbill" mark. It is the owner's switch, not a compulsory credit:
         * when it is off, no logo, no text and no extra spacer is drawn at all. Both the mark and the
         * text are one tap target, and the same area carries a real URI annotation in the PDF.
         */
        if (state.showWatermark) {
            val context = LocalContext.current
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { openWebsite(context) }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark(Modifier.size(12.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    URBILL_MARK_TEXT,
                    fontSize = 8.5.sp,
                    color = Color(0xFF9AA096),
                    textDecoration = TextDecoration.Underline
                )
            }
        }
    }
}

/** Payment facts under the totals, shared by every template and by the signature row. */
@Composable
private fun PaymentDetails(bill: Bill, paymentLabel: String, money: Currency, thermal: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Payment: $paymentLabel",
            fontSize = 10.sp, color = PAGE_MUTED,
            fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
        )
        val received = bill.details?.receivedPaise
        if (bill.method == PayMethod.CASH && received != null) {
            Text("Cash received: ${inr(received, true, money)}", fontSize = 10.sp, color = PAGE_MUTED)
            if (received > bill.totalPaise) Text("Change: ${inr(received - bill.totalPaise, true, money)}", fontSize = 10.sp, color = PAGE_MUTED)
        }
        if (bill.method == PayMethod.CREDIT) {
            Text("Paid: ${inr(bill.paid, true, money)}", fontSize = 10.sp, color = PAGE_MUTED)
            Text("Outstanding: ${inr(bill.outstanding, true, money)}", fontSize = 10.sp, color = PAGE_MUTED)
        }
        if (bill.refunded > 0) Text("Refunded " + inr(bill.refunded, true, money), fontSize = 10.sp, color = PAGE_MUTED)
        if (bill.details?.uncertainDemo == true) Text("Legacy demo flag · review required", fontSize = 9.sp, color = PAGE_MUTED)
        if (bill.manualConfirm) Text("UPI confirmed by shopkeeper. Not bank verified.", fontSize = 8.5.sp, color = PAGE_MUTED)
        if (bill.demo) Text("Demonstration bill · not a real sale", fontSize = 8.5.sp, color = Color(0xFF8A5A00))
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
        // Fit inside a wide box: the whole saved signature is visible, never cropped to a square.
        StoredImageFitted(state.signatureImage, width, height)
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
    val bill = s.billByNo(no)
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
                Text(tr("View, save, share, WhatsApp and print open other apps on this phone."),
                    fontSize = 11.sp, color = c.ink3, textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(12.dp))
            SectionLabel("Receipt actions")
            // A tour may look at these controls, but it must not open another app on the phone.
            // One immutable option set travels with every action, so the file always matches the
            // template and paper the owner sees on this screen.
            val chosen = ReceiptOptions(template, paper, signature, paidOnly, s.showWatermark)
            val outside = { mode: String ->
                if (store.tutorialActive) store.toast("Printing and sharing are off during a tour")
                else {
                    // Capture the bill as the preview shows it, plus the immutable options. The
                    // sheet uses these exact snapshots and never looks the bill up again.
                    val snapshot = bill.copy(details = bill.details?.copy(
                        template = template, paper = paper,
                        showSignature = signature, signaturePaidOnly = paidOnly
                    ))
                    store.openSheet(SheetRoute.Share(mode, no, chosen, snapshot))
                }
            }
            Row(
                Modifier.fillMaxWidth().tutorialAnchor("receipt.actions"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReceiptAction("View PDF", Icons.Filled.PictureAsPdf) { outside("view-pdf") }
                ReceiptAction("Save PDF", Icons.Filled.Download) { outside("save-pdf") }
                ReceiptAction("Share PDF", Icons.Filled.Share) { outside("share-pdf") }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReceiptAction("WhatsApp", Icons.Filled.Whatsapp) { outside("whatsapp") }
                ReceiptAction("Print", Icons.Filled.Print) { outside("print") }
                ReceiptAction("Share Text", Icons.Filled.Description) { outside("text") }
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
fun ShareSheet(store: AppStore, mode: String, bill: Bill, options: ReceiptOptions, requestId: Long) {
    val c = U
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // The bill and options were captured when the owner tapped the action. Nothing here re-reads
    // the bill or falls back to the Settings defaults, so the file can never drift from the preview.
    val chosen = options
    val state = store.state
    val titles = mapOf(
        "view-pdf" to "View PDF",
        "save-pdf" to "Save PDF",
        "share-pdf" to "Share PDF",
        "whatsapp" to "Send on WhatsApp",
        "print" to "Print receipt",
        "text" to "Share text"
    )
    var phase by remember(mode, requestId) { mutableStateOf<SharePhase>(SharePhase.Working) }
    // Filled by the LaunchedEffect below, then handed to the system file picker. The path also
    // survives a rotation so a picker that returns after recreation still finds its PDF.
    var pdfFile by remember(mode, requestId) { mutableStateOf<java.io.File?>(null) }
    var generatedPath by rememberSaveable(mode, requestId) { mutableStateOf<String?>(null) }
    fun currentPdf(): java.io.File? = pdfFile ?: generatedPath?.let { java.io.File(it) }?.takeIf { it.exists() }
    // The system file picker creates the destination, then the PDF is copied into it.
    val savePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { target ->
        val file = currentPdf()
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

    LaunchedEffect(mode, requestId) {
        phase = SharePhase.Working
        if (mode == "text") {
            // Share Text is plain text only. It never builds or writes a PDF.
            val text = withContext(Dispatchers.Default) { ReceiptPdf.plainText(state, bill, chosen) }
            if (!isActive) return@LaunchedEffect
            phase = report(ReceiptShare.shareText(context, text, "Receipt ${bill.no}"))
            return@LaunchedEffect
        }
        val prepared = withContext(Dispatchers.IO) {
            try {
                ReceiptPdf.build(context, state, bill, chosen, requestKey = requestId.toString())
            } catch (e: CancellationException) {
                throw e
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
        // Closing the sheet cancels this coroutine; never open another app after cancellation.
        if (!isActive) return@LaunchedEffect
        val file = prepared as java.io.File
        pdfFile = file
        generatedPath = file.absolutePath
        phase = when (mode) {
            "view-pdf" -> report(ReceiptShare.viewPdf(context, file))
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
                        icon = Icons.Filled.FolderOpen,
                        size = BtnSize.LG,
                        modifier = Modifier.weight(1f)
                    )
                    phase is SharePhase.Working -> Btn(
                        "Cancel", store::closeSheet, variant = BtnVariant.OUTLINE,
                        size = BtnSize.LG, modifier = Modifier.weight(1f)
                    )
                    else -> Btn("Done", store::closeSheet, icon = Icons.Filled.Check, size = BtnSize.LG, modifier = Modifier.weight(1f))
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
                    Text("${inr(bill.totalPaise, true, bill.currency)} · ${bill.methodName ?: bill.method.label}", fontSize = 12.sp, color = c.ink3)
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
                NoteBox(
                    "Opens a WhatsApp chat. Choose the customer at ${bill.fullPhone()} in WhatsApp.",
                    icon = Icons.Filled.Whatsapp
                )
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
    // The bill's own currency, not the shop's current one.
    return "${shop.name} · bill ${bill.no} · ${inr(bill.totalPaise, true, bill.currency)}"
}


/* ------------------------------------------------------------------ */
/* Signature                                                          */
/* ------------------------------------------------------------------ */

/**
 * Signature setup.
 *
 * The owner photographs or scans a signature once and uploads it; there is no drawing surface any
 * more. A drawing canvas needed a steady finger on a small phone, lost the work on a rotation and
 * could not reproduce a real ink signature, so Section 8 replaced it with an upload plus a crop.
 *
 * The uploaded picture is first copied into private storage, then cropped to a wide letterbox. The
 * crop is written as a PNG so a signature scanned on transparent paper keeps its transparency.
 * Historical bills keep their own copy of the file name, so replacing the signature never changes
 * a receipt that was already saved.
 */
@Composable
fun SignatureScreen(store: AppStore) {
    val c = U
    val s = store.state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // The freshly uploaded picture waiting to be cropped. Null means the normal page.
    var cropSource by remember { mutableStateOf<String?>(null) }
    var centreX by remember { mutableStateOf(0.5f) }
    var centreY by remember { mutableStateOf(0.5f) }
    var widthFraction by remember { mutableStateOf(1f) }
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }

    val hasSignature = s.signature.isNotEmpty() || s.signatureImage != null

    // Upload first, crop second: the picker hands back one readable URI and nothing else is needed.
    val pick = rememberPicturePicker(store) { uri ->
        scope.launch {
            busy = true
            val saved = withContext(Dispatchers.IO) { saveBrandImage(context, uri, logo = false) }
            busy = false
            if (saved == null) {
                store.toast("Could not read that image")
                return@launch
            }
            cropSource = saved
            centreX = 0.5f
            centreY = 0.5f
            widthFraction = 1f
        }
    }

    // Decode once per source so dragging and zooming never re-read the file from disk.
    LaunchedEffect(cropSource) {
        preview = withContext(Dispatchers.IO) {
            loadStoredImage(context, cropSource, 1400)?.asImageBitmap()
        }
        previewSize = IntSize.Zero
    }

    fun cancelCrop() {
        deleteStoredImage(context, cropSource)
        cropSource = null
        preview = null
    }

    fun applyCrop() {
        val source = cropSource ?: return
        if (busy) return
        busy = true
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                saveSignatureImage(context, source, centreX, centreY, widthFraction)
            }
            busy = false
            if (saved == null) {
                store.toast("Could not crop that picture")
                return@launch
            }
            store.set { it.copy(signatureImage = saved, signature = emptyList(), showSignature = true) }
            deleteStoredImage(context, source)
            cropSource = null
            preview = null
            store.toast("Signature saved")
        }
    }

    ScreenScaffold(
        title = "Signature",
        sub = if (cropSource != null) "Crop the signature" else "Upload a picture of your signature",
        onBack = {
            if (cropSource != null) cancelCrop() else store.pop()
        },
        footer = {
            if (cropSource != null) {
                ActionPair({
                    Btn("Cancel", { cancelCrop() }, variant = BtnVariant.OUTLINE, full = true,
                        icon = Icons.Filled.Close, enabled = !busy)
                }, {
                    Btn(if (busy) "Saving…" else "Use this crop", { applyCrop() }, full = true,
                        icon = Icons.Filled.Check, enabled = !busy && preview != null)
                })
            } else {
                Btn(
                    if (hasSignature) "Replace signature" else "Upload signature",
                    { pick() },
                    size = BtnSize.LG,
                    full = true,
                    icon = Icons.Outlined.Upload,
                    enabled = !busy
                )
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            if (cropSource != null) {
                CropSignatureBody(
                    preview = preview,
                    centreX = centreX,
                    centreY = centreY,
                    widthFraction = widthFraction,
                    onDrag = { dx, dy ->
                        val size = previewSize
                        if (size.width > 0 && size.height > 0) {
                            centreX = (centreX + dx / size.width).coerceIn(0f, 1f)
                            centreY = (centreY + dy / size.height).coerceIn(0f, 1f)
                        }
                    },
                    onMeasured = { previewSize = it },
                    onWidth = { widthFraction = it }
                )
            } else {
                CardBox {
                    Text(
                        tr(if (hasSignature) "Saved signature" else "No signature yet"),
                        fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.ink
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasSignature) {
                            SignatureBlock(s, 240.dp, 72.dp)
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Outlined.Upload, null, tint = c.ink3, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    tr("Upload a photo or scan of your signature"),
                                    fontFamily = Inter, fontSize = 12.sp, color = c.ink3
                                )
                            }
                        }
                    }
                    if (hasSignature) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr("Remove signature"),
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            color = c.danger,
                            modifier = Modifier.clickable(enabled = !busy) {
                                store.set {
                                    it.copy(signature = emptyList(), signatureImage = null, showSignature = false)
                                }
                                store.toast("Signature removed")
                            }.padding(vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Show on receipt", s.showSignature) {
                        store.set { it.copy(showSignature = !it.showSignature) }
                    }
                    ChoiceChip("Paid receipts only", s.signaturePaidOnly) {
                        store.set { it.copy(signaturePaidOnly = !it.signaturePaidOnly) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                NoteBox(
                    "Upload a picture of your signature. It is cropped on this phone and saved here; nothing is uploaded to the internet.",
                    "green"
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * Crop window over the uploaded picture.
 *
 * The window is always the 2.6:1 letterbox the receipt and the PDF use, so what the owner sees here
 * is what prints. Dragging moves the window over the picture; the slider sets how wide the window is,
 * which is the only zoom that matters for a wide signature.
 */
@Composable
private fun CropSignatureBody(
    preview: ImageBitmap?,
    centreX: Float,
    centreY: Float,
    widthFraction: Float,
    onDrag: (Float, Float) -> Unit,
    onMeasured: (IntSize) -> Unit,
    onWidth: (Float) -> Unit
) {
    val c = U
    CardBox(pad = 0.dp) {
        if (preview == null) {
            Box(
                Modifier.fillMaxWidth().height(200.dp).background(c.surface2),
                contentAlignment = Alignment.Center
            ) {
                Text(tr("Loading picture…"), fontFamily = Inter, fontSize = 12.5.sp, color = c.ink3)
            }
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(Color(0xFF1E1E1E))
                    .onSizeChanged(onMeasured)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            onDrag(drag.x, drag.y)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val fit = CropMath.fittedRect(size.width, size.height, preview.width.toFloat(), preview.height.toFloat())
                    drawImage(
                        image = preview,
                        srcOffset = androidx.compose.ui.unit.IntOffset.Zero,
                        srcSize = androidx.compose.ui.unit.IntSize(preview.width, preview.height),
                        dstOffset = androidx.compose.ui.unit.IntOffset(fit[0].toInt(), fit[1].toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(
                            fit[2].toInt().coerceAtLeast(1),
                            fit[3].toInt().coerceAtLeast(1)
                        ),
                        filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                    )
                    val win = CropMath.cropWindow(fit, centreX, centreY, widthFraction)
                    // Dim the picture outside the window, so the print area reads at a glance.
                    val dim = Color.Black.copy(alpha = 0.55f)
                    drawRect(dim, Offset(fit[0], fit[1]), androidx.compose.ui.geometry.Size(fit[2], win[1] - fit[1]))
                    drawRect(
                        dim, Offset(fit[0], win[1] + win[3]),
                        androidx.compose.ui.geometry.Size(fit[2], fit[1] + fit[3] - win[1] - win[3])
                    )
                    drawRect(dim, Offset(fit[0], win[1]), androidx.compose.ui.geometry.Size(win[0] - fit[0], win[3]))
                    drawRect(
                        dim, Offset(win[0] + win[2], win[1]),
                        androidx.compose.ui.geometry.Size(fit[0] + fit[2] - win[0] - win[2], win[3])
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.95f),
                        topLeft = Offset(win[0], win[1]),
                        size = androidx.compose.ui.geometry.Size(win[2], win[3]),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Drag to move the crop box. The white box is what prints.",
            fontFamily = Inter, fontSize = 12.5.sp, color = c.ink2,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
        androidx.compose.material3.Slider(
            value = widthFraction,
            onValueChange = onWidth,
            valueRange = 0.3f..1f,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
        Spacer(Modifier.height(14.dp))
    }
}

/*
 * The crop geometry lives in `model/CropMath.kt`.
 *
 * It used to be here, and a float rounding error in the upper bound threw
 * `IllegalArgumentException: Cannot coerce value to an empty range` on a tall screenshot. The pure
 * functions are now covered by JVM tests, so that class of crash cannot come back unnoticed.
 */
