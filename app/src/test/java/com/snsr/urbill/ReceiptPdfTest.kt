package com.snsr.urbill

import com.snsr.urbill.data.ReceiptPdf
import com.snsr.urbill.model.Bill
import com.snsr.urbill.model.BillCharge
import com.snsr.urbill.model.BillStatus
import com.snsr.urbill.model.CartLine
import com.snsr.urbill.model.PayMethod
import com.snsr.urbill.model.SellUnit
import com.snsr.urbill.model.SaleDetails
import com.snsr.urbill.model.Store
import com.snsr.urbill.model.Visual
import com.snsr.urbill.state.AppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The parts of the receipt that do not need a PDF engine: the file name and the plain-text
 * receipt used by text share and WhatsApp.
 *
 * These run everywhere. The PDF byte output is covered by [ReceiptPdfRenderTest], which needs
 * native graphics and therefore reports itself as skipped on the JVM.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReceiptPdfTest {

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
        discount: Long = 0L,
        charges: List<BillCharge> = emptyList(),
        phone: String? = null
    ): Bill {
        val items = listOf(line("Rice", 2000, 5500), line("Soap", 3000, 4500))
        val subtotal = items.sumOf { it.qtyMilli * it.ratePaise / 1000 }
        val total = subtotal - discount + charges.sumOf { it.amountPaise }
        return Bill(
            no = no,
            id = "bill-$no",
            items = items,
            subtotalPaise = subtotal,
            discountPaise = discount,
            charges = charges,
            chargesPaise = charges.sumOf { it.amountPaise },
            totalPaise = total,
            status = status,
            phone = phone,
            details = SaleDetails(
                method = PayMethod.CASH,
                methodName = "Cash",
                store = Store(name = "SNSR Stores", address = "Main Road, Kochi", phone = "9876543210")
            )
        )
    }

    private fun state() = AppState(thanks = "Thank you! Visit again.", showReceiptFooter = true)

    /* ---------------------------------------------------------------- */
    /* File name                                                         */
    /* ---------------------------------------------------------------- */

    @Test
    fun fileNameIsStableAndSafe() {
        assertEquals("URbill-MS-1049.pdf", ReceiptPdf.fileName(bill(no = "MS-1049")))
        assertEquals("URbill-bill.pdf", ReceiptPdf.fileName(bill(no = "   ")))
    }

    @Test
    fun fileNameStripsPathSeparators() {
        val name = ReceiptPdf.fileName(bill(no = "../../etc/passwd"))
        assertFalse("Separators must not survive", name.contains("/"))
        assertFalse("Parent hops must not survive", name.contains(".."))
        assertTrue(name.endsWith(".pdf"))
    }

    @Test
    fun fileNameDropsLeadingDotsThatWouldHideTheFile() {
        val name = ReceiptPdf.fileName(bill(no = "...hidden"))
        assertFalse("A leading dot would make the PDF invisible", name.startsWith("."))
        assertTrue(name.startsWith("URbill-"))
        assertTrue(name.endsWith(".pdf"))
    }

    /* ---------------------------------------------------------------- */
    /* Plain text                                                        */
    /* ---------------------------------------------------------------- */

    @Test
    fun plainTextCarriesTheTotalsAndShop() {
        val text = ReceiptPdf.plainText(state(), bill(no = "MS-3003", discount = 500))
        assertTrue(text.contains("SNSR Stores"))
        assertTrue(text.contains("MS-3003"))
        assertTrue(text.contains("TOTAL"))
        assertTrue("Discount must appear", text.contains("Discount"))
        assertTrue("Payment line must appear", text.contains("Payment: Cash"))
        // Section 10 removed the compulsory app credit from every receipt.
        assertFalse("A receipt must not carry a compulsory app credit", text.contains("URbill by SNSR"))
        assertTrue("The optional mark is on by default", text.contains("Made with URbill"))
    }

    @Test
    fun theOptionalMarkIsOnForANewInstall() {
        assertTrue("A fresh install shows the small mark", AppState().showWatermark)
    }

    @Test
    fun theOptionalMarkCanBeSwitchedOff() {
        val text = ReceiptPdf.plainText(state().copy(showWatermark = false), bill())
        assertFalse("No mark text when the switch is off", text.contains("Made with URbill"))
    }

    @Test
    fun plainTextListsEveryItemWithItsAmount() {
        val text = ReceiptPdf.plainText(state(), bill())
        assertTrue(text.contains("Rice"))
        assertTrue(text.contains("Soap"))
        // 2000 milli at 5500 paise per unit = 11000 paise; the second line is 13500.
        assertTrue("Line amount must be the computed one", text.contains("110.00"))
        assertTrue(text.contains("135.00"))
    }

    @Test
    fun plainTextMarksDemonstrationBills() {
        val text = ReceiptPdf.plainText(state(), bill(no = "DEMO-1").copy(demo = true))
        assertTrue(text.contains("Demonstration bill"))
    }

    @Test
    fun plainTextIncludesRegistrationWhenTheShopSetsOne() {
        val charges = listOf(
            BillCharge(
                id = "c1", name = "GST 5%", kind = "tax", method = "pct", value = 500,
                amountPaise = 250, regName = "GSTIN", regNumber = "32ABCDE1234F1Z5", showRegOnReceipt = true
            )
        )
        val text = ReceiptPdf.plainText(state(), bill(no = "MS-4004", charges = charges))
        assertTrue(text.contains("GSTIN"))
        assertTrue(text.contains("32ABCDE1234F1Z5"))
    }

    @Test
    fun plainTextKeepsRegistrationOutWhenTheShopHidesIt() {
        val charges = listOf(
            BillCharge(
                id = "c1", name = "GST", kind = "tax", method = "pct", value = 500,
                amountPaise = 250, regName = "GSTIN", regNumber = "32ABCDE1234F1Z5", showRegOnReceipt = false
            )
        )
        val text = ReceiptPdf.plainText(state(), bill(no = "MS-4005", charges = charges))
        assertFalse("Hidden registration must not leak", text.contains("32ABCDE1234F1Z5"))
    }

    @Test
    fun plainTextReportsOutstandingForCreditBills() {
        val credit = bill(no = "MS-4006").copy(
            status = BillStatus.UNPAID,
            details = SaleDetails(method = PayMethod.CREDIT, methodName = "Credit")
        )
        val text = ReceiptPdf.plainText(state(), credit)
        assertTrue(text.contains("Payment: Credit"))
        assertTrue("An unpaid bill must show what is owed", text.contains("Outstanding"))
    }

    @Test
    fun plainTextHonoursManualUpiConfirmation() {
        val upi = bill(no = "MS-4007").copy(
            details = SaleDetails(method = PayMethod.UPI, methodName = "UPI", manualConfirm = true)
        )
        val text = ReceiptPdf.plainText(state(), upi)
        assertTrue("The wording must state the shop confirmed it by hand", text.contains("Not bank verified"))
    }
}
