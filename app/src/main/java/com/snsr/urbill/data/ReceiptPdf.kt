package com.snsr.urbill.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.snsr.urbill.model.Bill
import com.snsr.urbill.model.BillStatus
import com.snsr.urbill.model.Money
import com.snsr.urbill.model.PaperSize
import com.snsr.urbill.model.PayMethod
import com.snsr.urbill.model.ReceiptOptions
import com.snsr.urbill.model.ReceiptTemplate
import com.snsr.urbill.model.fmtQty
import com.snsr.urbill.model.CartLine
import com.snsr.urbill.model.label
import com.snsr.urbill.model.lineAmount
import com.snsr.urbill.model.registrationLines
import com.snsr.urbill.model.tone
import com.snsr.urbill.model.unitSuffix
import com.snsr.urbill.state.AppState
import com.snsr.urbill.state.Stroke
import java.io.File
import kotlin.math.max
import kotlin.math.min

/** Ink used for receipt text, shared by the object and the column painter. */
private const val INK = 0xFF202420.toInt()

/** Secondary receipt text. */
private const val MUTED = 0xFF666C63.toInt()

/** Divider colour between receipt sections. */
private const val LINE = 0xFFDCE1D7.toInt()

/** Lighter divider inside a table. */
private const val SOFT_LINE = 0xFFEEF1EA.toInt()

/** Faint footer text. */
private const val FAINT = 0xFF9AA096.toInt()

/** Modern template accent: the brand green, used for the header bar and the total band. */
private const val MODERN_GREEN = 0xFF21664E.toInt()

/**
 * Renders a bill to a real PDF with Android's own [PdfDocument].
 *
 * The layout mirrors the on-screen receipt ([com.snsr.urbill.screens.ReceiptDoc]) block for
 * block: the same margins, the same two-column header with the logo on the left and the bill
 * title, status stamp and signature on the right, the same table column widths, the same
 * right-aligned totals and the same footer spacing. Sizes come from one scale factor, so a
 * sheet of paper looks like the preview enlarged or reduced.
 *
 * Roll paper (58 mm and 80 mm) is one long strip, which is what those printers expect. Sheet
 * paper is paginated per page size.
 */
object ReceiptPdf {
    fun rateLabel(bill: Bill, line: CartLine): String =
        Money.inr(line.ratePaise, currency = bill.currency) + unitSuffix(line.unit, line.customUnit)

    /** PostScript points per millimetre: PDF page sizes are in 1/72 inch. */
    private const val MM = 72f / 25.4f

    /** Page geometry for a paper size, before the receipt body is laid out. */
    data class PageSize(
        /** Page width in PostScript points. */
        val widthPt: Float,
        /** Fixed page height in points, or 0 for roll paper that grows to fit. */
        val heightPt: Float,
        /** True for 58 mm and 80 mm roll paper. */
        val roll: Boolean
    )

    /** Margins and font scale that keep the PDF looking like the receipt preview. */
    data class PreviewGeometry(val margin: Float, val scale: Float)

    /**
     * The page a receipt is drawn on.
     *
     * Roll paper has no fixed height: the receipt is one continuous strip, so the height is
     * decided from the laid-out body. Sheet paper uses the ISO height for its size.
     */
    fun pageSize(paper: PaperSize): PageSize = when (paper) {
        PaperSize.A4 -> PageSize(210f * MM, 297f * MM, false)
        PaperSize.A5 -> PageSize(148f * MM, 210f * MM, false)
        PaperSize.MM80 -> PageSize(80f * MM, 0f, true)
        PaperSize.MM58 -> PageSize(58f * MM, 0f, true)
    }

    /**
     * Margins and scale copied from the preview card.
     *
     * The preview draws the receipt on a card of a fixed width, with fixed inside padding. A
     * paper page is wider, so taking the same fractions of the page width gives the same look.
     * A4: 336 dp card, 18 dp padding. A5 is shown at 0.84 of that, 80 mm at 0.72 and 58 mm at
     * 0.60, with 12 dp padding on the narrow roll.
     */
    fun previewGeometry(paper: PaperSize, pageWidth: Float): PreviewGeometry {
        val card = when (paper) {
            PaperSize.A4 -> 336f
            PaperSize.A5 -> 282f
            PaperSize.MM80 -> 242f
            PaperSize.MM58 -> 202f
        }
        val pad = if (paper == PaperSize.MM58) 12f else 18f
        val margin = pad * pageWidth / card
        val content = pageWidth - margin * 2
        return PreviewGeometry(margin, content / (card - pad * 2))
    }

    /** File name used for the saved and shared receipt. */
    fun fileName(bill: Bill): String {
        // Strip separators and leading dots so a bill number can never point outside the folder.
        val safeNo = bill.no.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.', '_')
            .ifBlank { "bill" }
        return "URbill-$safeNo.pdf"
    }

    /**
     * Output file name for one render. A request key gives the action its own file, so a new
     * template or paper choice never overwrites a PDF another app may still have open.
     */
    fun outputName(bill: Bill, requestKey: String? = null): String {
        val base = fileName(bill).removeSuffix(".pdf")
        val key = requestKey
            ?.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            ?.take(32)
            ?.takeIf { it.isNotEmpty() }
        return if (key == null) "$base.pdf" else "$base-$key.pdf"
    }

    /** Builds the PDF and returns the written file. Throws only if the file cannot be written. */
    fun build(
        context: Context,
        state: AppState,
        bill: Bill,
        options: ReceiptOptions? = null,
        requestKey: String? = null
    ): File {
        fun inr(amount: Long, exact: Boolean = false) = Money.inr(amount, exact, bill.currency)
        // One option set drives the preview and every export. A null set means the bill's own
        // saved options, or the Settings defaults.
        val chosen = options ?: ReceiptOptions.of(state, bill)
        val template = chosen.template
        val paper = chosen.paper
        val shop = bill.details?.store ?: state.store
        val showLogo = bill.details?.showLogo ?: state.showLogo
        val footer = bill.details?.footer
            ?: state.thanks.takeIf { state.showReceiptFooter }.orEmpty()
        val signature = bill.details?.let { d -> d.signature.map { Stroke(it) } } ?: state.signature
        val signatureImage = bill.details?.signatureImage ?: state.signatureImage
        val showSignature = chosen.showSignature &&
            (signature.isNotEmpty() || signatureImage != null) &&
            (!chosen.signaturePaidOnly || bill.status == BillStatus.PAID)

        val thermal = template == ReceiptTemplate.THERMAL
        val minimal = template == ReceiptTemplate.MINIMAL
        val modern = template == ReceiptTemplate.MODERN
        val roll = paper == PaperSize.MM58 || paper == PaperSize.MM80

        val sheet = pageSize(paper)
        val pageWidth = sheet.widthPt
        val geometry = previewGeometry(paper, pageWidth)
        val margin = geometry.margin
        val scale = geometry.scale
        val contentWidth = pageWidth - margin * 2

        val logo: Bitmap? = if (showLogo && shop.hasLogo) loadStoredImage(context, shop.logoPath, 240) else null
        val signatureBitmap: Bitmap? = if (showSignature) loadStoredImage(context, signatureImage, 900) else null

        val column = Column(contentWidth, thermal)
        val header = ArrayList<Block>()
        val body = ArrayList<Block>()
        val taxLines = registrationLines(bill.charges).joinToString("\n")
        // Filled while drawing: the page and the rectangle of the optional receipt mark.
        var drawnPage = 1
        var watermarkPage = 0
        var watermarkRect: RectF? = null

        // --- Shop header -------------------------------------------------
        if (roll) {
            header += column.paragraph(shop.name, 15f * scale, true, INK, Align.CENTER, true)
            if (logo != null) header += column.logo(logo, 30f * scale, center = true)
            if (shop.address.isNotBlank()) {
                header += column.paragraph(shop.address, 9f * scale, false, MUTED, Align.CENTER, true)
            }
            if (shop.phone.isNotBlank()) {
                header += column.paragraph(shop.phone, 9f * scale, false, MUTED, Align.CENTER, true)
            }
            if (taxLines.isNotBlank()) {
                header += column.paragraph(taxLines, 8.5f * scale, false, MUTED, Align.CENTER, true)
            }
            header += Block(6f * scale) { _, _ -> }
            header += column.split(bill.no, "${bill.date} ${bill.time}", 9f * scale)
            header += Block(2f * scale) { _, _ -> }
            header += column.stamp(bill.status, 8.5f * scale)
        } else {
            // Modern gets a green accent bar above the header. Minimal stays plain white with
            // thin rules, and Thermal keeps its monochrome strip, so the three templates are
            // visibly different instead of the same page with one line recoloured.
            if (modern) {
                header += column.accentBar(MODERN_GREEN, 4f * scale)
                header += Block(9f * scale) { _, _ -> }
            }
            val leftWidth = contentWidth * 0.62f
            val rightWidth = contentWidth - leftWidth
            val left = Column(leftWidth, false)
            val right = Column(rightWidth, false)
            val leftBlocks = ArrayList<Block>()
            val rightBlocks = ArrayList<Block>()

            if (logo != null) {
                leftBlocks += left.logo(logo, 36f * scale, center = false)
                leftBlocks += Block(6f * scale) { _, _ -> }
            }
            leftBlocks += left.paragraph(
                shop.name, 16f * scale, true, if (modern) MODERN_GREEN else INK, Align.START, false
            )
            if (shop.address.isNotBlank()) {
                leftBlocks += left.paragraph(shop.address, 9.5f * scale, false, MUTED, Align.START, false)
            }
            if (shop.phone.isNotBlank()) {
                leftBlocks += left.paragraph(shop.phone, 9.5f * scale, false, MUTED, Align.START, false)
            }
            if (taxLines.isNotBlank()) {
                leftBlocks += left.paragraph(taxLines, 9f * scale, false, MUTED, Align.START, false)
            }

            rightBlocks += right.paragraph(
                if (bill.charges.any { it.kind == "tax" }) "TAX INVOICE" else "BILL",
                13f * scale, true, if (modern) MODERN_GREEN else INK, Align.END, false,
                letterSpacingEm = 0.11f
            )
            rightBlocks += right.paragraph(bill.no, 10.5f * scale, false, MUTED, Align.END, false)
            rightBlocks += right.paragraph(
                "${bill.date} · ${bill.time}", 9.5f * scale, false, MUTED, Align.END, false
            )
            rightBlocks += Block(6f * scale) { _, _ -> }
            rightBlocks += right.stamp(bill.status, 8.5f * scale, Align.END)

            header += column.pair(leftBlocks, rightBlocks, rightWidth)
            header += Block(10f * scale) { _, _ -> }
            header += column.rule(if (minimal) LINE else SOFT_LINE)
            header += Block(8f * scale) { _, _ -> }
        }

        // --- Customer ----------------------------------------------------
        val showCustomer = !bill.customer.isNullOrBlank() || !bill.phone.isNullOrBlank()
        if (showCustomer) {
            if (!bill.customer.isNullOrBlank()) {
                body += column.textLine("Customer: ${bill.customer}", 10f * scale, MUTED, thermal)
            }
            if (!bill.phone.isNullOrBlank()) {
                body += column.textLine("Customer number: ${bill.fullPhone() ?: bill.phone}", 10f * scale, MUTED, thermal)
            }
            body += Block(8f * scale) { _, _ -> }
        }

        // --- Items -------------------------------------------------------
        // The rate cell carries the price that was actually saved on the bill line plus the
        // unit it was saved against, so a custom unit or an owner-entered price still prints.
        val rateLabels = bill.items.map { line ->
            if (thermal) null
            else rateLabel(bill, line)
        }
        val rateWidth = column.rateColumnWidth(rateLabels.filterNotNull(), scale)
        body += column.tableHeader(scale, rateWidth)
        body += column.rule(LINE)
        body += Block(5f * scale) { _, _ -> }
        bill.items.forEachIndexed { index, line ->
            body += column.itemRow(
                name = line.name,
                qty = fmtQty(line.qtyMilli, line.unit, line.customUnit).replace("× ", ""),
                rate = rateLabels[index],
                amount = inr(lineAmount(line)),
                scale = scale,
                rateWidth = rateWidth
            )
        }
        body += Block(6f * scale) { _, _ -> }
        body += column.rule(LINE)
        body += Block(7f * scale) { _, _ -> }

        // --- Totals ------------------------------------------------------
        val subtotal = if (bill.subtotalPaise > 0) bill.subtotalPaise else bill.items.sumOf { lineAmount(it) }
        body += column.totalRow("Subtotal", inr(subtotal, true), scale)
        if (bill.discountPaise > 0) body += column.totalRow("Discount", "− ${inr(bill.discountPaise, true)}", scale)
        bill.charges.forEach { charge ->
            if (charge.amountPaise != 0L) {
                val label = if (charge.method == "pct") "${charge.name} ${Money.bpText(charge.value.toInt())}%" else charge.name
                body += column.totalRow(label, inr(charge.amountPaise, true), scale)
            }
        }
        body += Block(4f * scale) { _, _ -> }
        body += column.rule(if (minimal) INK else LINE)
        body += Block(5f * scale) { _, _ -> }
        body += column.grandTotal(inr(bill.totalPaise, true), scale, if (modern) MODERN_GREEN else null)

        body += Block(9f * scale) { _, _ -> }
        body += column.rule(LINE)
        body += Block(7f * scale) { _, _ -> }

        // --- Payment -----------------------------------------------------
        // Section 10 moved the signature from the header to the bottom-right of the payment facts.
        // It shares a row with them on A4/A5, where two columns fit, and stacks right-aligned on a
        // 58/80 mm roll. The payment column narrows by the signature width so a long "UPI confirmed
        // by shopkeeper" line wraps instead of running under the signature.
        val paymentLabel = if (bill.method == PayMethod.CREDIT) bill.methodName ?: bill.method.label
        else bill.settledMethodName ?: bill.settledMethod?.label ?: bill.methodName ?: bill.method.label
        val sigGap = 10f * scale
        val sigWidth = min(contentWidth * 0.34f, 120f * scale)
        val sigHeight = sigWidth / 3.2f
        val paymentBlocks = ArrayList<Block>()
        val payColumn = if (showSignature && !roll) Column(contentWidth - sigWidth - sigGap, thermal) else column
        fun pay(text: String, size: Float = 10f, color: Int = MUTED) {
            paymentBlocks += payColumn.paragraph(text, size * scale, false, color, Align.START, thermal)
        }
        pay("Payment: $paymentLabel")
        if (bill.method == PayMethod.CASH) {
            bill.details?.receivedPaise?.let { received ->
                pay("Cash received: ${inr(received, true)}")
                if (received > bill.totalPaise) pay("Change: ${inr(received - bill.totalPaise, true)}")
            }
        }
        if (bill.method == PayMethod.CREDIT) {
            pay("Paid: ${inr(bill.paid, true)}")
            pay("Outstanding: ${inr(bill.outstanding, true)}")
        }
        if (bill.refunded > 0) pay("Refunded ${inr(bill.refunded, true)}")
        if (bill.details?.uncertainDemo == true) pay("Legacy demo flag · review required", 9f)
        if (bill.manualConfirm) pay("UPI confirmed by shopkeeper. Not bank verified.", 8.5f)
        if (bill.demo) pay("Demonstration bill · not a real sale", 8.5f, 0xFF8A5A00.toInt())

        if (showSignature && !roll) {
            val sigColumn = Column(sigWidth, thermal)
            body += column.pair(
                paymentBlocks,
                listOf(sigColumn.signature(signature, signatureBitmap, sigWidth, sigHeight, Align.START)),
                sigWidth + sigGap
            )
        } else {
            body += paymentBlocks
            if (showSignature) {
                body += Block(8f * scale) { _, _ -> }
                body += column.signature(signature, signatureBitmap, 96f * scale, 30f * scale, Align.END)
            }
        }

        // --- Footer ------------------------------------------------------
        // No compulsory app credit: the shop sets its own footer or leaves it empty.
        if (footer.isNotBlank()) {
            body += Block(12f * scale) { _, _ -> }
            body += column.rule(LINE)
            body += Block(7f * scale) { _, _ -> }
            body += column.paragraph(
                footer,
                (if (thermal) 9.5f else 10.5f) * scale, false, MUTED, Align.CENTER, thermal
            )
        }

        // The optional "Made with URbill" mark. Its rectangle is remembered so the same area can
        // carry a real PDF URI link after the document is written.
        val markShown = chosen.showWatermark
        if (markShown) {
            body += Block(10f * scale) { _, _ -> }
            body += column.watermark(8f * scale, 7.5f * scale) { rect ->
                watermarkRect = rect
                watermarkPage = drawnPage
            }
        }

        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val out = File(dir, outputName(bill, requestKey))
        // The same action retried after a rotation reuses its finished file instead of rendering
        // and overwriting it again.
        if (requestKey != null && out.exists() && out.length() > 0L) return out

        val document = PdfDocument()
        try {
            val headerHeight = header.fold(0f) { acc, block -> acc + block.height }
            val bodyHeight = body.fold(0f) { acc, block -> acc + block.height }

            if (roll) {
                val height = max(200f, headerHeight + bodyHeight + margin * 2)
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(
                        pageWidth.toInt(), height.toInt(), 1
                    ).create()
                )
                // Every block is laid out from x = 0 of the content column, so the column is
                // translated by the margin. Without this the receipt starts on the paper edge.
                page.canvas.save()
                page.canvas.translate(margin, 0f)
                var y = margin
                drawnPage = 1
                header.forEach { it.draw(page.canvas, y); y += it.height }
                body.forEach { it.draw(page.canvas, y); y += it.height }
                page.canvas.restore()
                document.finishPage(page)
            } else {
                var index = 0
                var pageNo = 1
                val bottomMargin = margin
                while (index < body.size || pageNo == 1) {
                    val page = document.startPage(
                        PdfDocument.PageInfo.Builder(
                            pageWidth.toInt(), sheet.heightPt.toInt(), pageNo
                        ).create()
                    )
                    page.canvas.save()
                    page.canvas.translate(margin, 0f)
                    var y = margin
                    drawnPage = pageNo
                    header.forEach { it.draw(page.canvas, y); y += it.height }
                    var guard = 0
                    while (index < body.size && y + body[index].height <= sheet.heightPt - bottomMargin && guard < 4000) {
                        body[index].draw(page.canvas, y)
                        y += body[index].height
                        index++
                        guard++
                    }
                    page.canvas.restore()
                    document.finishPage(page)
                    pageNo++
                    if (pageNo > 60) break
                }
            }

            val temp = File(dir, "${out.name}.${System.nanoTime()}.tmp")
            java.io.FileOutputStream(temp).use { stream ->
                document.writeTo(stream)
                stream.flush()
                stream.fd.sync()
            }
            if (out.exists()) out.delete()
            check(temp.renameTo(out)) { "Could not finish the PDF file" }
            // A drawn mark is not a link. The finished file gets a real Link annotation over the
            // mark rectangle. Failure is harmless: the receipt is complete, the mark is not clickable.
            val markRect = watermarkRect
            if (markShown && markRect != null && watermarkPage > 0) {
                PdfLink.addUriLink(
                    out,
                    watermarkPage - 1,
                    margin + markRect.left,
                    markRect.top,
                    margin + markRect.right,
                    markRect.bottom,
                    BrandArt.SITE_URL
                )
            }
            return out
        } finally {
            document.close()
            logo?.recycle()
            signatureBitmap?.recycle()
        }
    }

    /** Plain-text receipt used by the text share, with the same wording as the PDF. */
    fun plainText(state: AppState, bill: Bill, options: ReceiptOptions? = null): String {
        fun inr(amount: Long, exact: Boolean = false) = Money.inr(amount, exact, bill.currency)
        val chosen = options ?: ReceiptOptions.of(state, bill)
        val shop = bill.details?.store ?: state.store
        val footer = bill.details?.footer ?: state.thanks.takeIf { state.showReceiptFooter }.orEmpty()
        val thermal = chosen.template == ReceiptTemplate.THERMAL
        val out = StringBuilder()
        out.appendLine(shop.name)
        if (shop.address.isNotBlank()) out.appendLine(shop.address)
        if (shop.phone.isNotBlank()) out.appendLine(shop.phone)
        out.appendLine("Bill ${bill.no} · ${bill.date} ${bill.time}")
        out.appendLine("Status: ${statusLabel(bill.status)}")
        if (!bill.customer.isNullOrBlank()) out.appendLine("Customer: ${bill.customer}")
        if (!bill.phone.isNullOrBlank()) out.appendLine("Customer number: ${bill.fullPhone() ?: bill.phone}")
        out.appendLine("-".repeat(if (thermal) 32 else 40))
        bill.items.forEach { line ->
            out.appendLine(
                "${line.name}  ${fmtQty(line.qtyMilli, line.unit, line.customUnit).replace("× ", "")}  ${inr(lineAmount(line), true)}"
            )
        }
        out.appendLine("-".repeat(if (thermal) 32 else 40))
        val subtotal = if (bill.subtotalPaise > 0) bill.subtotalPaise else bill.items.sumOf { lineAmount(it) }
        out.appendLine("Subtotal ${inr(subtotal, true)}")
        if (bill.discountPaise > 0) out.appendLine("Discount - ${inr(bill.discountPaise, true)}")
        bill.charges.filter { it.amountPaise != 0L }.forEach { charge ->
            val label = if (charge.method == "pct") "${charge.name} ${Money.bpText(charge.value.toInt())}%" else charge.name
            out.appendLine("$label ${inr(charge.amountPaise, true)}")
        }
        out.appendLine("TOTAL ${inr(bill.totalPaise, true)}")
        val paymentLabel = if (bill.method == PayMethod.CREDIT) bill.methodName ?: bill.method.label
        else bill.settledMethodName ?: bill.settledMethod?.label ?: bill.methodName ?: bill.method.label
        out.appendLine("Payment: $paymentLabel")
        if (bill.method == PayMethod.CASH) {
            bill.details?.receivedPaise?.let { received ->
                out.appendLine("Cash received: ${inr(received, true)}")
                if (received > bill.totalPaise) {
                    out.appendLine("Change: ${inr(received - bill.totalPaise, true)}")
                }
            }
        }
        val registrations = registrationLines(bill.charges)
        if (registrations.isNotEmpty()) registrations.forEach { out.appendLine(it) }
        if (bill.method == PayMethod.CREDIT) {
            out.appendLine("Paid: ${inr(bill.paid, true)}")
            out.appendLine("Outstanding: ${inr(bill.outstanding, true)}")
        }
        if (bill.refunded > 0) out.appendLine("Refunded ${inr(bill.refunded, true)}")
        // A hand-confirmed UPI payment is not bank verified, so a text receipt must say so too.
        if (bill.manualConfirm) out.appendLine("UPI confirmed by shopkeeper. Not bank verified.")
        if (bill.demo) out.appendLine("Demonstration bill · not a real sale")
        if (footer.isNotBlank()) {
            out.appendLine()
            out.appendLine(footer)
        }
        if (chosen.showWatermark) {
            out.appendLine()
            out.append(BrandArt.MARK_TEXT)
        }
        return out.toString()
    }

    private fun statusLabel(status: BillStatus): String = when (status) {
        BillStatus.PAID -> "PAID"
        BillStatus.PARTIAL -> "PART PAID"
        BillStatus.UNPAID -> "UNPAID"
        BillStatus.REFUNDED -> "REFUNDED"
        BillStatus.CANCELLED -> "CANCELLED"
        BillStatus.PENDING -> "PENDING"
        BillStatus.FAILED -> "FAILED"
    }
}

/** Stamp colours, copied from the on-screen status stamp. */
private fun stampTone(tone: String): Triple<Int, Int, Int> = when (tone) {
    "green" -> Triple(0xFF2E7D4F.toInt(), 0xFF17663A.toInt(), 0xFFEAF6EE.toInt())
    "amber" -> Triple(0xFFB7791F.toInt(), 0xFF7F5300.toInt(), 0xFFFFF6DC.toInt())
    "blue" -> Triple(0xFF2F6FB0.toInt(), 0xFF1F5085.toInt(), 0xFFEAF3FF.toInt())
    "purple" -> Triple(0xFF7E57C2.toInt(), 0xFF573A94.toInt(), 0xFFF3EDFF.toInt())
    "red" -> Triple(0xFFC0392B.toInt(), 0xFF91281C.toInt(), 0xFFFDECEA.toInt())
    else -> Triple(0xFF8A9187.toInt(), 0xFF545C53.toInt(), 0xFFF1F3EF.toInt())
}

/** Vertical stack of drawable pieces, each knowing its own height. */
private class Block(val height: Float, val draw: (Canvas, Float) -> Unit)

private enum class Align { START, CENTER, END }

/**
 * Turns receipt content into blocks. Every measurement uses the same paints that draw, so a
 * wrapped line never overflows the paper, and the column widths match the preview.
 */
private class Column(private val width: Float, private val thermal: Boolean) {

    private fun paint(size: Float, bold: Boolean, color: Int, mono: Boolean): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = when {
                mono -> Typeface.MONOSPACE
                bold -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                else -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        }

    private fun wrap(text: String, p: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val out = ArrayList<String>()
        text.split('\n').forEach { raw ->
            if (raw.isEmpty()) {
                out += ""
                return@forEach
            }
            var line = ""
            raw.split(' ').forEach { word ->
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (p.measureText(candidate) <= maxWidth) {
                    line = candidate
                } else {
                    if (line.isNotEmpty()) out += line
                    var rest = word
                    while (p.measureText(rest) > maxWidth && rest.length > 1) {
                        var cut = rest.length
                        while (cut > 1 && p.measureText(rest.substring(0, cut)) > maxWidth) cut--
                        out += rest.substring(0, cut)
                        rest = rest.substring(cut)
                    }
                    line = rest
                }
            }
            if (line.isNotEmpty()) out += line
        }
        return if (out.isEmpty()) listOf("") else out
    }

    /** Wraps to at most [maxLines] lines and marks a cut with an ellipsis, like the preview. */
    private fun fitLines(text: String, p: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val lines = wrap(text, p, maxWidth)
        if (lines.size <= maxLines) return lines
        val kept = lines.take(maxLines).toMutableList()
        var last = kept.last()
        while (last.isNotEmpty() && p.measureText("$last…") > maxWidth) last = last.dropLast(1)
        kept[kept.lastIndex] = "$last…"
        return kept
    }

    fun paragraph(
        text: String,
        size: Float,
        bold: Boolean,
        color: Int,
        align: Align,
        mono: Boolean,
        letterSpacingEm: Float = 0f
    ): Block {
        val p = paint(size, bold, color, mono).apply { letterSpacing = letterSpacingEm }
        val lines = wrap(text, p, width)
        val lineHeight = size * 1.35f
        return Block(lines.size * lineHeight + size * 0.25f) { canvas, y ->
            lines.forEachIndexed { i, line ->
                val x = when (align) {
                    Align.START -> 0f
                    Align.CENTER -> (width - p.measureText(line)) / 2f
                    Align.END -> width - p.measureText(line)
                }
                canvas.drawText(line, x, y + size + i * lineHeight, p)
            }
        }
    }

    /** One short line, used for the payment block. */
    fun textLine(text: String, size: Float, color: Int, mono: Boolean): Block {
        val p = paint(size, false, color, mono)
        return Block(size * 1.45f) { canvas, y -> canvas.drawText(text, 0f, y + size, p) }
    }

    fun rule(color: Int): Block =
        Block(0.6f) { canvas, y ->
            val p = Paint().apply { this.color = color; strokeWidth = 0.6f }
            canvas.drawLine(0f, y + 0.3f, width, y + 0.3f, p)
        }

    /** Bill number on the left, date and time on the right, as on thermal paper. */
    fun split(left: String, right: String, size: Float): Block {
        val p = paint(size, false, MUTED, true)
        return Block(size * 1.4f) { canvas, y ->
            canvas.drawText(left, 0f, y + size, p)
            canvas.drawText(right, width - p.measureText(right), y + size, p)
        }
    }

    fun logo(bitmap: Bitmap, size: Float, center: Boolean): Block {
        val side = min(size, width)
        return Block(side + 2f) { canvas, y ->
            val x = if (center) (width - side) / 2f else 0f
            canvas.drawBitmap(bitmap, null, RectF(x, y, x + side, y + side), null)
        }
    }

    /**
     * The optional "Made with URbill" mark: the vector logo and its text, centred.
     *
     * The text is real text, not an image, so it stays selectable and printable. The rectangle is
     * reported so the caller can place a PDF link annotation over exactly this area.
     */
    fun watermark(markSize: Float, textSize: Float, onRect: (RectF) -> Unit): Block {
        val p = paint(textSize, false, FAINT, false)
        val gap = markSize * 0.55f
        val textWidth = p.measureText(BrandArt.MARK_TEXT)
        val total = markSize + gap + textWidth
        return Block(markSize + 2f) { canvas, y ->
            val x = (width - total) / 2f
            BrandArt.drawMark(canvas, x, y + 1f, markSize)
            canvas.drawText(BrandArt.MARK_TEXT, x + markSize + gap, y + markSize * 0.8f, p)
            // The link rectangle covers the whole mark row, from the logo to the right edge of
            // the content column, with a small padding. The old rectangle ended exactly on the
            // last glyph, so a tap on the text could miss it; a wider target makes both the logo
            // and the words clickable in a real viewer.
            onRect(RectF(x - 2f, y - 2f, width + 2f, y + markSize + 4f))
        }
    }

    /** A solid accent bar across the content width, used by the Modern header. */
    fun accentBar(color: Int, height: Float): Block = Block(height) { canvas, y ->
        val p = Paint().apply { this.color = color }
        canvas.drawRect(0f, y, width, y + height, p)
    }

    /** Two columns side by side, like the preview header. */
    fun pair(left: List<Block>, right: List<Block>, rightWidth: Float): Block {
        val height = max(
            left.fold(0f) { acc, block -> acc + block.height },
            right.fold(0f) { acc, block -> acc + block.height }
        )
        val rightX = width - rightWidth
        return Block(height) { canvas, y ->
            var leftY = y
            left.forEach { block ->
                block.draw(canvas, leftY)
                leftY += block.height
            }
            var rightY = y
            right.forEach { block ->
                canvas.save()
                canvas.translate(rightX, 0f)
                block.draw(canvas, rightY)
                canvas.restore()
                rightY += block.height
            }
        }
    }

    /** Status stamp: rounded box, coloured dot and label, tilted like the preview. */
    fun stamp(status: BillStatus, size: Float, align: Align = Align.START): Block {
        val (border, fg, bg) = stampTone(status.tone)
        val label = status.label
        val p = paint(size, true, fg, false).apply { letterSpacing = 0.07f }
        val dot = size * 0.45f
        val dotGap = size * 0.5f
        val padH = size * 0.65f
        val padV = size * 0.28f
        val textWidth = p.measureText(label)
        val boxWidth = min(width, padH * 2 + dot + dotGap + textWidth)
        val boxHeight = size + padV * 2 + 1.5f
        return Block(boxHeight + size * 0.5f) { canvas, y ->
            val x = when (align) {
                Align.START -> 0f
                Align.CENTER -> (width - boxWidth) / 2f
                Align.END -> width - boxWidth
            }
            canvas.save()
            canvas.rotate(-1.5f, x + boxWidth / 2f, y + boxHeight / 2f)
            val rect = RectF(x, y, x + boxWidth, y + boxHeight)
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bg
                style = Paint.Style.FILL
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRoundRect(rect, size * 0.6f, size * 0.6f, fill)
            canvas.drawRoundRect(rect, size * 0.6f, size * 0.6f, stroke)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg }
            canvas.drawCircle(x + padH + dot / 2f, y + boxHeight / 2f, dot / 2f, dotPaint)
            canvas.drawText(label, x + padH + dot + dotGap, y + boxHeight / 2f + size * 0.35f, p)
            canvas.restore()
        }
    }

    /** Uploaded signature picture or drawn strokes, fitted in the same box as the preview. */
    fun signature(
        strokes: List<Stroke>,
        bitmap: Bitmap?,
        boxWidth: Float,
        boxHeight: Float,
        align: Align = Align.START
    ): Block {
        val w = min(boxWidth, width)
        return Block(boxHeight) { canvas, y ->
            val x0 = when (align) {
                Align.START -> 0f
                Align.CENTER -> (width - w) / 2f
                Align.END -> width - w
            }
            if (bitmap != null) {
                val scale = min(w / bitmap.width, boxHeight / bitmap.height)
                val dw = bitmap.width * scale
                val dh = bitmap.height * scale
                canvas.drawBitmap(bitmap, null, RectF(x0 + w - dw, y, x0 + w, y + dh), null)
            } else {
                val path = Path()
                var started = false
                strokes.forEach { stroke ->
                    if (stroke.points.size >= 4) {
                        started = false
                        var i = 0
                        while (i + 1 < stroke.points.size) {
                            val px = x0 + stroke.points[i] * w
                            val py = y + stroke.points[i + 1] * boxHeight
                            if (!started) {
                                path.moveTo(px, py)
                                started = true
                            } else {
                                path.lineTo(px, py)
                            }
                            i += 2
                        }
                    }
                }
                val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = INK
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(path, ink)
            }
        }
    }

    /* Column widths as fractions of the preview's 300 dp content width. */
    private fun amountWidth() = width * 64f / 300f
    private fun rateFloor() = width * 54f / 300f
    private fun qtyWidth() = width * 52f / 300f

    /**
     * RATE cell width. The preview reserves 54 dp, which is enough for a bare amount, but the
     * PDF also prints the unit ("₹1/kg", "₹100/piece"), so the column grows to fit its widest
     * value and never eats more than 30% of the row.
     */
    fun rateColumnWidth(rates: List<String>, scale: Float): Float {
        if (thermal) return 0f
        val p = paint(10f * scale, false, MUTED, false)
        val widest = rates.maxOfOrNull { p.measureText(it) } ?: 0f
        return max(rateFloor(), widest + 3f * scale).coerceAtMost(width * 0.34f)
    }

    fun tableHeader(scale: Float, rateWidth: Float): Block {
        val size = 8.5f * scale
        val p = paint(size, true, MUTED, false).apply { letterSpacing = 0.06f }
        val amountW = amountWidth()
        val showRate = !thermal
        return Block(size * 1.7f) { canvas, y ->
            canvas.drawText("ITEM", 0f, y + size, p)
            canvas.drawText(
                "QTY",
                width - amountW - (if (showRate) rateWidth else 0f) - p.measureText("QTY"),
                y + size, p
            )
            if (showRate) {
                canvas.drawText("RATE", width - amountW - p.measureText("RATE"), y + size, p)
            }
            canvas.drawText("AMOUNT", width - p.measureText("AMOUNT"), y + size, p)
        }
    }

    fun itemRow(
        name: String,
        qty: String,
        rate: String?,
        amount: String,
        scale: Float,
        rateWidth: Float
    ): Block {
        val size = (if (thermal) 9.5f else 10f) * scale
        val namePaint = paint(size, false, INK, thermal)
        val muted = paint(size, false, MUTED, thermal)
        val amountPaint = paint(size, thermal, INK, thermal)
        val amountW = amountWidth()
        val shownRateW = if (rate != null) rateWidth else 0f
        val qtyW = qtyWidth()
        val nameWidth = width - amountW - shownRateW - qtyW
        val lines = fitLines(name, namePaint, nameWidth - 3f * scale, 2)
        val lineHeight = size * 1.4f
        return Block(lines.size * lineHeight + 2f * scale) { canvas, y ->
            lines.forEachIndexed { i, line ->
                canvas.drawText(line, 0f, y + size + i * lineHeight, namePaint)
            }
            val baseline = y + size
            canvas.drawText(
                qty, width - amountW - shownRateW - muted.measureText(qty), baseline, muted
            )
            if (rate != null && shownRateW > 0f) {
                canvas.drawText(rate, width - amountW - muted.measureText(rate), baseline, muted)
            }
            canvas.drawText(amount, width - amountPaint.measureText(amount), baseline, amountPaint)
        }
    }

    fun totalRow(label: String, value: String, scale: Float): Block {
        val size = 10f * scale
        val muted = paint(size, false, MUTED, thermal)
        val strong = paint(size, false, INK, thermal)
        val gap = 16f * scale
        return Block(size * 1.5f) { canvas, y ->
            val valueX = width - strong.measureText(value)
            canvas.drawText(label, valueX - gap - muted.measureText(label), y + size, muted)
            canvas.drawText(value, valueX, y + size, strong)
        }
    }

    /**
     * The grand total. [accent] fills a rounded band behind it and switches the text to white,
     * which is the Modern template's second accent after the header bar.
     */
    fun grandTotal(value: String, scale: Float, accent: Int? = null): Block {
        val labelSize = 13f * scale
        val valueSize = 16f * scale
        val textColor = if (accent != null) 0xFFFFFFFF.toInt() else INK
        val labelPaint = paint(labelSize, true, textColor, thermal)
        val valuePaint = paint(valueSize, true, textColor, thermal)
        val gap = 14f * scale
        val bandHeight = valueSize * 1.9f
        val inset = if (accent != null) 8f * scale else 0f
        return Block(bandHeight) { canvas, y ->
            if (accent != null) {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(
                    RectF(-6f * scale, y, width + 6f * scale, y + bandHeight),
                    6f * scale, 6f * scale, bg
                )
            }
            val baseline = y + valueSize + (bandHeight - valueSize) / 2f
            val valueX = width - valuePaint.measureText(value) - inset
            canvas.drawText("TOTAL", valueX - gap - labelPaint.measureText("TOTAL"), baseline, labelPaint)
            canvas.drawText(value, valueX, baseline, valuePaint)
        }
    }
}
