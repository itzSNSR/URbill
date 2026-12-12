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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlinx.coroutines.delay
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
    template: ReceiptTemplate = state.receiptTemplate,
    paper: PaperSize = state.paper,
    compact: Boolean = false
) {
    val thermal = template == ReceiptTemplate.THERMAL
    val minimal = template == ReceiptTemplate.MINIMAL
    val taxId = state.taxIdText
    val showCustomer = !bill.customer.isNullOrBlank() || !bill.phone.isNullOrBlank()
    val taxes = state.taxParts
    val subtotal = bill.items.sumOf { lineTotal(it) }
    val signatureStrokes = state.signature
    val showSignature = state.showSignature && signatureStrokes.isNotEmpty() &&
        (!state.signaturePaidOnly || bill.status == BillStatus.PAID || bill.status == BillStatus.PARTIAL)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 10.dp else 14.dp))
            .background(Color.White)
            .padding(if (paper == PaperSize.MM58) 12.dp else if (compact) 14.dp else 18.dp)
    ) {
        if (thermal) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.store.name, fontSize = 15.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = PAGE_INK, textAlign = TextAlign.Center)
                if (state.showLogo && state.store.hasLogo) Text(state.store.logoEmoji, fontSize = 22.sp)
                if (state.store.address.isNotBlank())
                    Text(state.store.address, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = PAGE_MUTED, textAlign = TextAlign.Center)
                if (state.store.phone.isNotBlank())
                    Text(state.store.phone, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = PAGE_MUTED)
                if (taxId.isNotBlank())
                    Text(taxId, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = PAGE_MUTED, textAlign = TextAlign.Center)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    if (state.showLogo && state.store.hasLogo) {
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFD4EAD9)),
                            contentAlignment = Alignment.Center
                        ) { Text(state.store.logoEmoji, fontSize = 18.sp) }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(state.store.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PAGE_INK)
                    if (state.store.address.isNotBlank())
                        Text(state.store.address, fontSize = 9.5.sp, color = PAGE_MUTED, lineHeight = 13.sp)
                    if (state.store.phone.isNotBlank())
                        Text(state.store.phone, fontSize = 9.5.sp, color = PAGE_MUTED)
                    if (taxId.isNotBlank())
                        Text(taxId, fontSize = 9.sp, color = PAGE_MUTED)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (state.taxOn) "TAX INVOICE" else "BILL",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = PAGE_INK
                    )
                    Text(bill.no, fontSize = 10.5.sp, color = PAGE_MUTED)
                    Text("${bill.date} · ${bill.time}", fontSize = 9.5.sp, color = PAGE_MUTED)
                    Spacer(Modifier.height(6.dp))
                    StatusStamp(bill.status, small = true)
                    if (showSignature && !thermal) {
                        Spacer(Modifier.height(4.dp))
                        SignatureView(signatureStrokes, width = 82.dp, height = 30.dp)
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
                if (!bill.phone.isNullOrBlank()) Text("WhatsApp: ${bill.phone}", fontSize = 10.sp, color = PAGE_MUTED)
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
                    fmtQty(l.qty, l.unit, l.customUnit).replace("× ", ""),
                    fontSize = if (thermal) 9.5.sp else 10.sp,
                    color = PAGE_MUTED,
                    modifier = Modifier.width(52.dp),
                    textAlign = TextAlign.End,
                    fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
                )
                if (!thermal)
                    Text(
                        inr(l.rate),
                        fontSize = 10.sp, color = PAGE_MUTED,
                        modifier = Modifier.width(54.dp), textAlign = TextAlign.End
                    )
                Text(
                    inr(lineTotal(l)),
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
            if (bill.discount > 0) ReceiptTotalRow("Discount", "− ${inr(bill.discount, true)}", thermal)
            taxes.forEach { tax -> ReceiptTotalRow("${tax.name} ${trimNum(tax.rate)}%", inr(tax.amount, true), thermal) }
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(if (minimal) PAGE_INK else PAGE_LINE)
            Spacer(Modifier.height(5.dp))
            Row {
                Text("TOTAL", fontSize = if (thermal) 12.sp else 13.sp, fontWeight = FontWeight.Bold, color = PAGE_INK, fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif)
                Spacer(Modifier.width(14.dp))
                Text(inr(bill.total, true), fontSize = if (thermal) 13.sp else 16.sp, fontWeight = FontWeight.Bold, color = PAGE_INK, fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif)
            }
        }

        Spacer(Modifier.height(9.dp))
        HorizontalDivider(PAGE_LINE)
        Spacer(Modifier.height(7.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Payment: ${bill.methodName ?: bill.method.label}",
                fontSize = 10.sp, color = PAGE_MUTED,
                fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
            )
            if (bill.method == PayMethod.CASH && bill.received != null) {
                Text("Cash received: ${inr(bill.received, true)}", fontSize = 10.sp, color = PAGE_MUTED)
                if (bill.received > bill.total) Text("Change: ${inr(bill.received - bill.total, true)}", fontSize = 10.sp, color = PAGE_MUTED)
            }
            if (bill.method == PayMethod.CREDIT) {
                val paid = bill.paid ?: 0.0
                Text("Paid: ${inr(paid, true)}", fontSize = 10.sp, color = PAGE_MUTED)
                Text("Outstanding: ${inr(max(0.0, bill.total - paid), true)}", fontSize = 10.sp, color = PAGE_MUTED)
            }
            if (bill.manualConfirm) Text("UPI confirmed by shopkeeper. Not bank verified.", fontSize = 8.5.sp, color = PAGE_MUTED)
            if (bill.demo) Text("Demonstration bill · not a real sale", fontSize = 8.5.sp, color = Color(0xFF8A5A00))
        }

        if (showSignature && thermal) {
            Spacer(Modifier.height(8.dp))
            SignatureView(signatureStrokes, width = 96.dp, height = 30.dp)
        }

        if (state.showReceiptFooter && state.thanks.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(PAGE_LINE)
            Spacer(Modifier.height(7.dp))
            Text(
                state.thanks,
                fontSize = if (thermal) 9.5.sp else 10.5.sp,
                color = PAGE_MUTED,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontFamily = if (thermal) FontFamily.Monospace else FontFamily.SansSerif
            )
            Text(
                "URbill by SNSR",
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
                val path = Path()
                var i = 0
                while (i + 1 < stroke.points.size) {
                    val x = stroke.points[i] * size.width
                    val y = stroke.points[i + 1] * size.height
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    i += 2
                }
                drawPath(path, Color(0xFF202420), style = DrawStroke(width = 1.6f, cap = StrokeCap.Round))
            }
        }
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
    val widthFactor = when (s.paper) {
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
            LazyRowTemplates(s.receiptTemplate) { template ->
                store.set { it.copy(receiptTemplate = template) }
            }
            Spacer(Modifier.height(6.dp))
            LazyRowPaper(s.paper) { paper -> store.set { it.copy(paper = paper) } }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Signature", s.showSignature) { store.set { it.copy(showSignature = !it.showSignature) } }
                ChoiceChip("Paid only", s.signaturePaidOnly) { store.set { it.copy(signaturePaidOnly = !it.signaturePaidOnly) } }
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
                    ReceiptDoc(s, bill)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "PDF, print, WhatsApp and share are simulated in this build.",
                    fontSize = 11.sp, color = c.ink3, textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(12.dp))
            SectionLabel("Receipt actions")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReceiptAction("Save PDF", Icons.Filled.Download) { store.openSheet(SheetRoute.Share("save-pdf", no)) }
                ReceiptAction("Share PDF", Icons.Filled.Share) { store.openSheet(SheetRoute.Share("share-pdf", no)) }
                ReceiptAction("WhatsApp", Icons.Filled.Whatsapp) { store.openSheet(SheetRoute.Share("whatsapp", no)) }
                ReceiptAction("Print", Icons.Filled.Print) { store.openSheet(SheetRoute.Share("print", no)) }
                ReceiptAction("Share Text", Icons.Filled.Description) { store.openSheet(SheetRoute.Share("text", no)) }
            }
            Spacer(Modifier.height(10.dp))
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Image, null, tint = c.ink3, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Templates and paper sizes change the preview only.", fontSize = 12.sp, color = c.ink3)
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
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReceiptTemplate.entries.forEach { t ->
            ChoiceChip(t.name.lowercase().replaceFirstChar { it.uppercase() }, active == t) { onChange(t) }
        }
    }
}

@Composable
private fun LazyRowPaper(active: PaperSize, onChange: (PaperSize) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PaperSize.entries.forEach { p ->
            ChoiceChip(p.label, active == p) { onChange(p) }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Share sheet (simulated)                                            */
/* ------------------------------------------------------------------ */

@Composable
fun ShareSheet(store: AppStore, mode: String, bill: Bill) {
    val c = U
    val titles = mapOf(
        "save-pdf" to "Save PDF",
        "share-pdf" to "Share PDF",
        "whatsapp" to "Send on WhatsApp",
        "print" to "Print receipt",
        "text" to "Share text"
    )
    var progress by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(mode) {
        progress = 0
        done = false
        while (progress < 100) {
            delay(40)
            progress += 10
        }
        delay(150)
        done = true
    }
    UrbSheet(
        title = titles[mode] ?: "Share",
        sub = if (mode == "print") "Printer: ${store.state.printer.name}" else "Simulated in this UI testing build",
        onClose = store::closeSheet,
        footer = {
            if (done) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("Done", store::closeSheet, size = BtnSize.LG, modifier = Modifier.weight(1f))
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
                    Text("${inr(bill.total, true)} · ${bill.methodName ?: bill.method.label}", fontSize = 12.sp, color = c.ink3)
                }
            }
            Spacer(Modifier.height(14.dp))
            if (!done) {
                ProgressBar(progress)
                Spacer(Modifier.height(6.dp))
                Text("Preparing… $progress%", fontSize = 12.sp, color = c.ink3)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, null, tint = c.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (mode == "print") "Sent to the demo printer" else "Simulated result ready",
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "No file was created or shared. PDF generation, printing and WhatsApp integration are production work.",
                    fontSize = 12.5.sp, color = c.ink3, lineHeight = 18.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (mode == "whatsapp" && bill.phone != null) {
            NoteBox("Customer WhatsApp: +91 ${bill.phone}. The link is not opened in this build.", icon = Icons.Filled.Whatsapp)
        }
        if (mode == "print" && !store.state.printer.connected) {
            NoteBox("No printer connected. Set one up in Settings → Receipt & Printing.", tone = "amber")
        }
        Spacer(Modifier.height(8.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Signature                                                          */
/* ------------------------------------------------------------------ */

@Composable
fun SignatureScreen(store: AppStore) {
    val c = U
    val s = store.state
    val strokes = remember { mutableStateListOf<MutableList<Offset>>() }
    var current by remember { mutableStateOf(mutableListOf<Offset>()) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var saved by remember { mutableStateOf(s.signature.isNotEmpty()) }
    var showDemoUpload by remember { mutableStateOf(false) }

    fun saveSignature() {
        val normalized = strokes.map { stroke ->
            Stroke(stroke.flatMap { p ->
                if (canvasSize.width == 0 || canvasSize.height == 0) listOf(0f, 0f)
                else listOf(p.x / canvasSize.width, p.y / canvasSize.height)
            })
        }
        store.set { it.copy(signature = normalized, showSignature = true) }
        saved = true
        store.toast("Signature saved")
    }

    ScreenScaffold(
        title = "Signature",
        sub = "Draw with your finger",
        onBack = store::pop,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Undo", {
                    if (strokes.isNotEmpty()) strokes.removeAt(strokes.size - 1)
                }, variant = BtnVariant.OUTLINE, size = BtnSize.LG)
                Btn("Save", { saveSignature() }, size = BtnSize.LG, modifier = Modifier.weight(1f), enabled = strokes.isNotEmpty())
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            CardBox(pad = 0.dp) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(Color.White)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> current = mutableListOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    current.add(change.position)
                                },
                                onDragEnd = {
                                    if (current.size > 1) strokes.add(current.toMutableList())
                                    current = mutableListOf()
                                },
                                onDragCancel = { current = mutableListOf() }
                            )
                        }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val step = 16.dp.toPx()
                        var x = step
                        while (x < size.width) {
                            var y = step
                            while (y < size.height) {
                                drawCircle(Color(0xFFE3E7DF), radius = 1.2f, center = Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                        drawLine(Color(0xFFC7CEC3), Offset(20f, size.height - 40f), Offset(size.width - 20f, size.height - 40f), strokeWidth = 2f)
                        strokes.forEach { stroke ->
                            if (stroke.size > 1) {
                                val path = Path()
                                path.moveTo(stroke[0].x, stroke[0].y)
                                for (i in 1 until stroke.size) path.lineTo(stroke[i].x, stroke[i].y)
                                drawPath(path, Color(0xFF202420), style = DrawStroke(width = 3f, cap = StrokeCap.Round))
                            }
                        }
                        if (current.size > 1) {
                            val path = Path()
                            path.moveTo(current[0].x, current[0].y)
                            for (i in 1 until current.size) path.lineTo(current[i].x, current[i].y)
                            drawPath(path, Color(0xFF202420), style = DrawStroke(width = 3f, cap = StrokeCap.Round))
                        }
                    }
                    if (strokes.isEmpty() && current.isEmpty()) {
                        Text(
                            "Sign here",
                            fontSize = 13.sp,
                            color = Color(0xFF9AA096),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Clear all", strokes.isEmpty()) {
                    strokes.clear()
                    current = mutableListOf()
                }
                ChoiceChip("Show on receipt", s.showSignature) { store.set { it.copy(showSignature = !it.showSignature) } }
                ChoiceChip("Paid receipts only", s.signaturePaidOnly) { store.set { it.copy(signaturePaidOnly = !it.signaturePaidOnly) } }
            }
            Spacer(Modifier.height(12.dp))
            if (s.signature.isNotEmpty()) {
                CardBox {
                    Text("Saved signature", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(12.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                        SignatureView(s.signature, 160.dp, 54.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Remove",
                        fontSize = 12.sp,
                        color = c.danger,
                        modifier = Modifier.clickable {
                            store.set { it.copy(signature = emptyList(), showSignature = false) }
                            saved = false
                        }.padding(vertical = 4.dp)
                    )
                }
            } else {
                Btn("Upload signature image", { showDemoUpload = true }, variant = BtnVariant.OUTLINE, full = true, icon = Icons.Outlined.Upload)
            }
            Spacer(Modifier.height(10.dp))
            NoteBox("Upload and gallery picking are simulated. Drawing is real and stays on this device.", tone = "blue")
            Spacer(Modifier.height(20.dp))
        }
    }
    if (showDemoUpload) {
        UrbDialog(
            title = "Upload signature",
            body = "Image upload is simulated in this UI testing build. Draw the signature with your finger instead.",
            icon = Icons.Outlined.Upload,
            onDismiss = { showDemoUpload = false },
            actions = { Btn("OK", { showDemoUpload = false }) }
        )
    }
}
