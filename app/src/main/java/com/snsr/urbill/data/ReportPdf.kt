package com.snsr.urbill.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.snsr.urbill.model.Bill
import com.snsr.urbill.model.inr
import com.snsr.urbill.model.label
import com.snsr.urbill.model.stampLabel
import com.snsr.urbill.state.AppState
import java.io.File
import java.util.Locale

/**
 * A real PDF sales report. It is drawn with [PdfDocument] text, not a screenshot, so the figures
 * are selectable. The rows come from the same saved bills the screen shows.
 */
object ReportPdf {

    private const val PAGE_W = 595
    private const val PAGE_H = 842

    fun build(context: Context, state: AppState, bills: List<Bill>, label: String): File {
        val document = PdfDocument()
        val ink = Paint().apply {
            color = Color.rgb(32, 36, 32)
            textSize = 9f
            isAntiAlias = true
        }
        val muted = Paint().apply {
            color = Color.rgb(102, 108, 99)
            textSize = 8.5f
            isAntiAlias = true
        }
        val bold = Paint().apply {
            color = Color.rgb(32, 36, 32)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val heading = Paint().apply {
            color = Color.rgb(32, 36, 32)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rule = Paint().apply {
            color = Color.rgb(220, 225, 215)
            strokeWidth = 0.6f
        }

        val sorted = bills.sortedByDescending { it.createdAtMs }
        val rowsPerPage = 34
        val pageCount = minOf(200, maxOf(1, (sorted.size + rowsPerPage - 1) / rowsPerPage))
        val total = sorted.sumOf { it.totalPaise }
        val paid = sorted.sumOf { it.paid }
        val due = sorted.sumOf { it.outstanding }
        val refunded = sorted.sumOf { it.refunded }

        try {
            for (pageIndex in 0 until pageCount) {
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageIndex + 1).create())
                val canvas = page.canvas
                var y = 46f
                canvas.drawText("URbill sales report", 36f, y, bold)
                y += 16f
                canvas.drawText("${state.store.name.ifBlank { "My Store" }} · $label", 36f, y, muted)
                y += 12f
                canvas.drawText("Generated ${stampLabel(System.currentTimeMillis())} · ${sorted.size} bills", 36f, y, muted)
                y += 20f
                canvas.drawText("Total", 36f, y, heading)
                canvas.drawText("Paid", 150f, y, heading)
                canvas.drawText("Outstanding", 250f, y, heading)
                canvas.drawText("Refunded", 380f, y, heading)
                canvas.drawText("Bills", 490f, y, heading)
                y += 4f
                canvas.drawLine(36f, y, PAGE_W - 36f, y, rule)
                y += 14f
                canvas.drawText(inr(total), 36f, y, ink)
                canvas.drawText(inr(paid), 150f, y, ink)
                canvas.drawText(inr(due), 250f, y, ink)
                canvas.drawText(inr(refunded), 380f, y, ink)
                canvas.drawText(sorted.size.toString(), 490f, y, ink)
                y += 20f
                canvas.drawLine(36f, y, PAGE_W - 36f, y, rule)
                y += 14f

                canvas.drawText("Bill", 36f, y, heading)
                canvas.drawText("Date", 120f, y, heading)
                canvas.drawText("Customer", 205f, y, heading)
                canvas.drawText("Method", 330f, y, heading)
                canvas.drawText("Total", 405f, y, heading)
                canvas.drawText("Paid", 470f, y, heading)
                canvas.drawText("Due", 530f, y, heading)
                y += 4f
                canvas.drawLine(36f, y, PAGE_W - 36f, y, rule)
                y += 13f

                val from = pageIndex * rowsPerPage
                val to = minOf(sorted.size, from + rowsPerPage)
                if (from >= sorted.size) {
                    canvas.drawText("No bills in this range.", 36f, y, muted)
                }
                for (index in from until to) {
                    val bill = sorted[index]
                    val customer = (bill.customer ?: "").take(20)
                    canvas.drawText(bill.no.take(14), 36f, y, ink)
                    canvas.drawText(bill.date.take(11), 120f, y, ink)
                    canvas.drawText(customer, 205f, y, ink)
                    canvas.drawText((bill.methodName ?: bill.method.label).take(14), 330f, y, ink)
                    canvas.drawText(inr(bill.totalPaise), 405f, y, ink)
                    canvas.drawText(inr(bill.paid), 470f, y, ink)
                    canvas.drawText(inr(bill.outstanding), 530f, y, ink)
                    y += 15f
                    if (y > PAGE_H - 44f) break
                }
                canvas.drawText("Page ${pageIndex + 1} of $pageCount · URbill by SNSR", 36f, PAGE_H - 24f, muted)
                document.finishPage(page)
            }
            return writeAtomic(context, document, label)
        } finally {
            document.close()
        }
    }

    private fun writeAtomic(context: Context, document: PdfDocument, label: String): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val safe = label.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "report" }
        val out = File(dir, "URbill-$safe-${System.currentTimeMillis()}.pdf")
        val temp = File(dir, out.name + ".tmp")
        java.io.FileOutputStream(temp).use { stream ->
            document.writeTo(stream)
            stream.flush()
            stream.fd.sync()
        }
        check(temp.renameTo(out)) { "Could not finish the report file" }
        return out
    }
}
