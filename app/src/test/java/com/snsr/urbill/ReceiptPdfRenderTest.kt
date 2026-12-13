package com.snsr.urbill

import android.content.Context
import android.graphics.pdf.PdfDocument
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.data.ReceiptPdf
import com.snsr.urbill.model.Bill
import com.snsr.urbill.model.BillStatus
import com.snsr.urbill.model.CartLine
import com.snsr.urbill.model.PaperSize
import com.snsr.urbill.model.PayMethod
import com.snsr.urbill.model.ReceiptTemplate
import com.snsr.urbill.model.SaleDetails
import com.snsr.urbill.model.SellUnit
import com.snsr.urbill.model.Store
import com.snsr.urbill.model.Visual
import com.snsr.urbill.state.AppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Page geometry and the rendered PDF bytes.
 *
 * [pageSize] needs nothing from the platform, so those assertions always run. Producing actual
 * PDF bytes needs a native graphics stack: Robolectric ships neither a `PdfDocument` shadow nor
 * a Skia-backed canvas, so [PdfDocument.startPage] throws `document is closed!` on the JVM even
 * for a bare document. Those assertions therefore declare a JUnit assumption and report as
 * skipped rather than pretending to pass. They do run on a device or emulator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReceiptPdfRenderTest {

    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    private fun line(name: String, qtyMilli: Long, ratePaise: Long) = CartLine(
        id = "l-$name",
        productId = "p-$name",
        name = name,
        visual = Visual("emoji", "\uD83D\uDED2"),
        color = "mint",
        unit = SellUnit.PC,
        qtyMilli = qtyMilli,
        ratePaise = ratePaise
    )

    private fun bill(
        no: String = "MS-1049",
        status: BillStatus = BillStatus.PAID,
        template: ReceiptTemplate? = null,
        paper: PaperSize? = null
    ): Bill {
        val items = listOf(line("Rice", 2000, 5500), line("Soap", 3000, 4500))
        val subtotal = items.sumOf { it.qtyMilli * it.ratePaise / 1000 }
        return Bill(
            no = no,
            id = "bill-$no",
            items = items,
            subtotalPaise = subtotal,
            totalPaise = subtotal,
            status = status,
            details = SaleDetails(
                method = PayMethod.CASH,
                methodName = "Cash",
                store = Store(name = "SNSR Stores", address = "Main Road, Kochi", phone = "9876543210"),
                template = template,
                paper = paper
            )
        )
    }

    private fun state() = AppState(thanks = "Thank you! Visit again.", showReceiptFooter = true)

    private fun build(bill: Bill): File = ReceiptPdf.build(context, state(), bill)

    /* ---------------------------------------------------------------- */
    /* Geometry: always runs                                             */
    /* ---------------------------------------------------------------- */

    @Test
    fun everyPaperSizeHasTheExpectedPageWidth() {
        val mm = 72f / 25.4f
        assertEquals(210f * mm, ReceiptPdf.pageSize(PaperSize.A4).widthPt, 0.5f)
        assertEquals(148f * mm, ReceiptPdf.pageSize(PaperSize.A5).widthPt, 0.5f)
        assertEquals(58f * mm, ReceiptPdf.pageSize(PaperSize.MM58).widthPt, 0.5f)
        assertEquals(80f * mm, ReceiptPdf.pageSize(PaperSize.MM80).widthPt, 0.5f)
    }

    @Test
    fun rollPaperHasNoFixedHeight() {
        assertTrue("58 mm is a continuous strip", ReceiptPdf.pageSize(PaperSize.MM58).roll)
        assertTrue("80 mm is a continuous strip", ReceiptPdf.pageSize(PaperSize.MM80).roll)
        assertEquals(0f, ReceiptPdf.pageSize(PaperSize.MM58).heightPt, 0.01f)
        assertEquals(0f, ReceiptPdf.pageSize(PaperSize.MM80).heightPt, 0.01f)
    }

    @Test
    fun sheetPaperUsesItsIsoHeight() {
        val mm = 72f / 25.4f
        assertEquals(297f * mm, ReceiptPdf.pageSize(PaperSize.A4).heightPt, 0.5f)
        assertEquals(210f * mm, ReceiptPdf.pageSize(PaperSize.A5).heightPt, 0.5f)
        assertTrue(!ReceiptPdf.pageSize(PaperSize.A4).roll)
    }

    @Test
    fun narrowRollPaperReallyIsNarrower() {
        assertTrue(ReceiptPdf.pageSize(PaperSize.MM58).widthPt < ReceiptPdf.pageSize(PaperSize.MM80).widthPt)
    }

    /* ---------------------------------------------------------------- */
    /* Preview match: always runs                                       */
    /* ---------------------------------------------------------------- */

    /**
     * The PDF must look like the receipt preview. A4 is previewed on a 336 dp card with 18 dp
     * inside padding, so the page margin is the same fraction of the page width.
     */
    @Test
    fun sheetMarginsFollowThePreviewCard() {
        val mm = 72f / 25.4f
        val width = 210f * mm
        val geometry = ReceiptPdf.previewGeometry(PaperSize.A4, width)
        assertEquals(18f * width / 336f, geometry.margin, 0.5f)
        assertTrue("An A4 page is wider than the preview card", geometry.scale > 1f)
    }

    @Test
    fun rollPaperKeepsTheNarrowPreviewMargin() {
        val mm = 72f / 25.4f
        val narrow = ReceiptPdf.previewGeometry(PaperSize.MM58, 58f * mm)
        val wide = ReceiptPdf.previewGeometry(PaperSize.MM80, 80f * mm)
        assertEquals(12f * (58f * mm) / 202f, narrow.margin, 0.5f)
        assertEquals(18f * (80f * mm) / 242f, wide.margin, 0.5f)
        assertTrue("80 mm paper has more room for text", wide.scale > narrow.scale)
    }

    /** The customer number label is the same on the receipt, the PDF and the checkout form. */
    @Test
    fun customerNumberWordingMatchesThePreview() {
        val indian = ReceiptPdf.plainText(state(), bill().copy(customer = "Asha", phone = "9876543210"))
        // A bill saved before country codes existed is Indian: it prints with +91, as WhatsApp needs.
        assertTrue(indian.contains("Customer number: +919876543210"))
        assertTrue("The old WhatsApp label must be gone", !indian.contains("WhatsApp:"))

        // The stored calling code wins, so a non-Indian number keeps its own country.
        val original = bill()
        val stored = original.copy(customer = "Ben", phone = "07700900123",
            details = requireNotNull(original.details).copy(dial = "44"))
        assertEquals("+447700900123", stored.fullPhone())
        assertTrue(ReceiptPdf.plainText(state(), stored).contains("Customer number: +447700900123"))
    }

    /* ---------------------------------------------------------------- */
    /* Rendered bytes: needs native graphics                             */
    /* ---------------------------------------------------------------- */

    private companion object {
        /** True when this JVM can actually produce PDF bytes. Probed once for the whole class. */
        var canRender = false

        @JvmStatic
        @BeforeClass
        fun probePdfEngine() {
            canRender = try {
                val document = PdfDocument()
                val page = document.startPage(PdfDocument.PageInfo.Builder(100, 100, 1).create())
                document.finishPage(page)
                document.close()
                true
            } catch (e: Throwable) {
                false
            }
        }
    }

    /** Skips with an explicit reason instead of failing on a missing platform engine. */
    private fun requireRenderer() {
        assumeTrue(
            "Robolectric has no native PDF engine; this runs on a device or emulator",
            canRender
        )
    }

    @Test
    fun pdfStartsWithThePdfSignature() {
        requireRenderer()
        val file = build(bill())
        assertTrue("A real PDF must be written", file.length() > 500)
        val head = file.inputStream().use { it.readBytes().take(5).toByteArray() }
        assertEquals("%PDF-", head.toString(Charsets.ISO_8859_1))
    }

    @Test
    fun pdfIsWrittenIntoPrivateReceiptsFolder() {
        requireRenderer()
        val file = build(bill(no = "MS-2002"))
        assertEquals("URbill-MS-2002.pdf", file.name)
        assertTrue("Receipts stay in app storage", file.parentFile!!.absolutePath.endsWith("/receipts"))
    }

    @Test
    fun everyTemplateProducesADocument() {
        requireRenderer()
        ReceiptTemplate.entries.forEach { template ->
            val file = build(bill(no = "MS-${template.name}", template = template))
            assertTrue("$template must render", file.length() > 500)
        }
    }

    @Test
    fun everyPaperSizeProducesADocument() {
        requireRenderer()
        PaperSize.entries.forEach { paper ->
            val file = build(bill(no = "MS-${paper.key}", paper = paper))
            assertTrue("$paper must render", file.length() > 500)
        }
    }

    @Test
    fun rebuildingTheSameBillReplacesTheFileInsteadOfFailing() {
        requireRenderer()
        val first = build(bill(no = "MS-3003"))
        val length = first.length()
        val second = build(bill(no = "MS-3003"))
        assertEquals("Same bill, same path", first.absolutePath, second.absolutePath)
        assertTrue(second.length() > 0)
        assertTrue("The rewrite must leave a whole file", second.length() >= length / 2)
        val leftovers = second.parentFile!!.listFiles()!!.filter { it.name.endsWith(".tmp") }
        assertTrue("No temporary file may be left behind", leftovers.isEmpty())
    }

    @Test
    fun unsafeBillNumbersCannotEscapeTheReceiptsFolder() {
        requireRenderer()
        val file = build(bill(no = "../../escape"))
        assertEquals("receipts", file.parentFile!!.name)
        assertTrue("The name must be sanitised", !file.name.contains(".."))
    }
}
