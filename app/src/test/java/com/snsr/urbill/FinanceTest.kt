package com.snsr.urbill

import com.snsr.urbill.data.*
import com.snsr.urbill.model.*
import com.snsr.urbill.state.AppState
import com.snsr.urbill.state.resetDraft
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

internal val legacyFixture = """
{
    "setupDone":true,"layout":"list","billPrefix":"ABC-","billSeq":1050,
    "store":{"name":"Shop","gstin":"REG","hasLogo":true,"logoPath":"store_logo.png"},
    "signature":[{"points":[1.0,2.0]}],"barcode":{"enabled":true},
    "products":[{"id":"p","name":"Tea","price":12.345,"barcodes":["00123"],"stock":-1.25}],
    "categories":[{"id":"all","name":"All"},{"id":"empty","name":"Keep"}],
    "cart":[{"id":"draft","productId":"p","name":"Tea","qty":1.25,"rate":12.34}],
    "customer":{"name":"Sam","sameWa":false},"discount":{"kind":"flat","value":1.10},
    "manualCharges":{"m":"1.23"},"charges":[{"id":"m","name":"Bag","method":"manual","enabled":true},
    {"id":"t","name":"Tax","method":"pct","value":2.5,"enabled":true}],
    "bills":[{"no":"OLD-2051","date":"Today","time":"1 PM","total":10.50,"subtotal":10,
    "status":"PARTIAL","method":"CREDIT","paid":4.25,"archived":true,"demo":true,
    "charges":[{"id":"a","name":"Tax","value":5.0,"amount":0.50}],
    "items":[{"id":"l","productId":"p","name":"Tea","qty":2,"rate":5}]}],
    "unknownField":42
}
""".trimIndent()

class FinanceTest {
    @Test fun exactInputsAndRounding() {
        assertEquals(12345L, Money.parse("123.445"))
        assertEquals(1250L, Qty.parse("1.25"))
        assertEquals("250 g", fmtQty(250L, SellUnit.KG))
        assertEquals("500 ml", fmtQty(500L, SellUnit.L))
        assertEquals(1L, Money.lineAmount(500L, 1L))
        assertEquals(425, Money.parseBp("4,25"))
        for (invalid in listOf("-1", "1..2", "NaN", "Infinity", "1e50", "999999999999999999999999")) {
            assertNull(Money.parse(invalid))
            assertNull(Qty.parse(invalid))
            assertNull(Money.parseBp(invalid))
        }
        assertThrows(ArithmeticException::class.java) { Money.sum(listOf(Long.MAX_VALUE, 1L)) }
    }

    @Test fun negotiatedPriceAndNonCompoundingTaxes() {
        val p = Product("p", "Chicken", 16000, SellUnit.KG, rules = listOf(PriceRule(2000, 30000)), specialPricing = true)
        assertEquals(30000L, lineAmount(lineFrom(p, 2000)))
        assertEquals(32000L, lineAmount(lineFrom(p.copy(specialPricing = false), 2000)))
        assertEquals(31000L, lineAmount(lineFrom(p, 2000, 15500)))
        val cart = listOf(lineFrom(p, 2000, override = 24000))
        val tax = Charge("a", "Tax", value = 250, enabled = true, regNumber = "123", showRegOnReceipt = true)
        val charges = listOf(tax, tax.copy(id = "b"), Charge("c", "Fee", method = "fixed", value = 100, enabled = true),
            Charge("d", "Packing", method = "manual", enabled = true), tax.copy(id = "e", enabled = false))
        val result = computeTotals(cart, charges, mapOf("d" to 25L), "pct", 1000)
        assertEquals(22805L, result.totalPaise)
        assertEquals(4, result.charges.size)
        assertEquals("123", result.charges.first().regNumber)
        assertEquals(16000L, p.pricePaise)
        assertThrows(IllegalArgumentException::class.java) { computeTotals(cart, charges, emptyMap(), "pct", Long.MAX_VALUE) }
    }

    @Test fun exactLegacyConversionAndUncertainProvenance() {
        val legacy = LegacyReader.parse(legacyFixture)
        val snapshot = legacy.snapshot
        assertEquals(1235L, snapshot.products.single().pricePaise)
        assertEquals(-1250L, snapshot.products.single().stockMilli)
        assertEquals("00123", snapshot.products.single().barcodes.single())
        assertEquals(250L, snapshot.charges.last().value)
        val bill = snapshot.bills.single()
        assertEquals("", bill.localDate)
        assertTrue(bill.archived && !bill.demo && !bill.liveSale)
        assertEquals(425L, snapshot.ledger.getValue(bill.id).single().amountPaise)
        assertEquals(500L, bill.charges.single().value)
        assertEquals(2052L, legacy.state.billSeq)
        assertEquals(Discount("fixed", 110), legacy.state.discount)
        assertEquals("REG", legacy.state.store.taxId)
        assertFalse(legacy.state.customer.sameWhatsapp)
        assertEquals(1250L, legacy.state.cart.single().qtyMilli)
        assertEquals(snapshot, LegacyReader.parse(legacyFixture).snapshot)
    }

    @Test fun invalidImportsFailClosed() {
        for (bad in listOf("", "{}", legacyFixture.replace("10.50", "10.51"),
            legacyFixture.replace("4.25", "12.00"), legacyFixture.replace("00123", "00123\",\"00123"),
            legacyFixture.replace("PARTIAL", "UNKNOWN"))) {
            assertThrows(Exception::class.java) { LegacyReader.parse(bad) }
        }
    }

    @Test fun calendarDaysAndLiveSales() {
        val india = ZoneId.of("Asia/Kolkata")
        val epoch = Instant.parse("2026-12-11T18:30:00Z").toEpochMilli()
        assertEquals("2026-12-11", localDateOf(epoch - 1, india))
        val day = localDateOf(epoch, india)
        assertEquals("2026-12-12", day)
        val sales = listOf(69445L, 56525L, 59500L).map {
            Bill("B$it", "id$it", localDate = day, totalPaise = it, archived = it == 59500L)
        }
        val all = sales + sales.first().copy(demo = true) + sales.first().copy(status = BillStatus.CANCELLED)
        assertEquals(185470L, all.filter { it.liveSale && it.localDate == day }.sumOf { it.totalPaise })
    }

    @Test fun correctionsReattributeMethodsWithoutMovingMoney() {
        val payment = LedgerEntry("p1", 1, LedgerKind.PAYMENT, 1000, PayMethod.CASH, atEpochMs = 1)
        val fix = LedgerEntry("f1", 2, LedgerKind.CORRECTION, 0, PayMethod.UPI, ref = "p1", atEpochMs = 2)
        val refund = LedgerEntry("r1", 3, LedgerKind.REFUND, 400, PayMethod.UPI, atEpochMs = 3)
        val bill = Bill(
            "B-1", "id1", totalPaise = 1000, status = BillStatus.PAID,
            payments = listOf(payment, fix, refund)
        )
        assertEquals(PayMethod.UPI, bill.settledMethod)
        assertEquals(PayMethod.CASH, bill.method)
        assertEquals(600L, bill.paid)
        assertEquals(400L, bill.refunded)
        assertEquals(600L, bill.netSale)
        assertEquals(listOf("UPI" to 600L), netByMethod(listOf(bill)))
        assertEquals(600L, netMethodAmounts(bill.payments).single().paise)
        // A correction is not a refund: it moves no money.
        assertEquals(0L, fix.amountPaise)
        assertEquals(600L, bill.paid)
    }

    @Test fun fixedAndPercentDiscountsShareTheSameTaxBase() {
        val cart = listOf(lineFrom(Product("p", "Tea", 10000), 3000))
        val tax = Charge("t", "GST", value = 1000, enabled = true)
        val fixed = computeTotals(cart, listOf(tax), emptyMap(), "fixed", 3000)
        val percent = computeTotals(cart, listOf(tax), emptyMap(), "pct", 1000)
        assertEquals(3000L, fixed.discountPaise)
        assertEquals(fixed.discountPaise, percent.discountPaise)
        assertEquals(29700L, fixed.totalPaise)
        assertEquals(fixed.totalPaise, percent.totalPaise)
        assertEquals(2700L, fixed.charges.single().amountPaise)
    }

    @Test fun feeRegistrationIsRejectedAndTaxPairsPrintOnce() {
        val cart = listOf(lineFrom(Product("p", "Tea", 10000), 1000))
        val fee = Charge("f", "Packing", kind = "fee", method = "fixed", value = 100, enabled = true,
            regName = "HSN", regNumber = "9983", showRegOnReceipt = true)
        val tax = Charge("t", "GST", kind = "tax", value = 500, enabled = true,
            regName = " GSTIN ", regNumber = " 27ABCDE1234F1Z5 ", showRegOnReceipt = true)
        val blank = tax.copy(id = "b", name = "VAT", regName = "", regNumber = "", showRegOnReceipt = true)
        val totals = computeTotals(cart, listOf(fee, tax, blank), emptyMap(), null, 0)
        val frozenFee = totals.charges.first { it.id == "f" }
        assertEquals("", frozenFee.regName)
        assertEquals("", frozenFee.regNumber)
        assertFalse(frozenFee.showRegOnReceipt)
        assertEquals("GSTIN", totals.charges.first { it.id == "t" }.regName)
        assertEquals("27ABCDE1234F1Z5", totals.charges.first { it.id == "t" }.regNumber)
        assertFalse(totals.charges.first { it.id == "b" }.showRegOnReceipt)
        assertEquals(listOf("GSTIN 27ABCDE1234F1Z5"), registrationLines(totals.charges))
        // Two taxes on the same registration print it once and stay separate taxes.
        val shared = computeTotals(cart, listOf(tax, tax.copy(id = "t2", name = "CGST")), emptyMap(), null, 0)
        assertEquals(1, registrationLines(shared.charges).size)
        assertEquals(2, shared.charges.size)
    }

    @Test fun exclusionAndDraftResetAreBillLocal() {
        val p = Product("p", "Tea", 10000)
        val tax = Charge("t", "GST", value = 500, enabled = true)
        val s = AppState(products = listOf(p), cart = listOf(lineFrom(p, 1000)), charges = listOf(tax))
        assertEquals(10500L, s.total)
        val excluded = s.copy(excludedCharges = setOf("t"))
        assertEquals(10000L, excluded.total)
        assertEquals(0L, excluded.chargeTotal)
        val reset = s.copy(manualCharges = mapOf("m" to "25"), excludedCharges = setOf("t")).resetDraft()
        assertTrue(reset.manualCharges.isEmpty())
        assertTrue(reset.excludedCharges.isEmpty())
        assertTrue(reset.cart.isEmpty())
        assertNull(reset.discount)
    }

    @Test fun collectionDateIsSeparateFromSaleDate() {
        val today = todayLocalDate()
        val oldSale = java.time.LocalDate.parse(today).minusDays(10).toString()
        val at = nowMs()
        val entries = listOf(
            LedgerEntry("p", 1, LedgerKind.PAYMENT, 1000, PayMethod.CASH, atEpochMs = at),
            LedgerEntry("r", 2, LedgerKind.REFUND, 200, PayMethod.CASH, atEpochMs = at)
        )
        val bill = Bill("B-9", "id9", localDate = oldSale, totalPaise = 1000,
            status = BillStatus.PARTIAL, payments = entries)
        // The sale is outside the last 7 days, but the money was recorded today.
        assertEquals(800L, netCollected(entries))
        assertEquals(800L, bill.paid)
        assertEquals(oldSale, bill.localDate)
        assertEquals(listOf("Cash" to 800L), netByMethod(listOf(bill)) {
            localDateOf(it.atEpochMs) == today
        })
        // Without the date filter the same ledger gives the same net.
        assertEquals(listOf("Cash" to 800L), netByMethod(listOf(bill)))
    }

    @Test fun demoRemovalKeepsLiveDraftAndEmptyCategory() {
        val real = Product("real", "Rice", 400)
        val s = AppState(products = SAMPLE_PRODUCTS + real, cart = listOf(lineFrom(real, 1000)),
            categories = SAMPLE_CATEGORIES + Category("empty", "My category"),
            demoProducts = SAMPLE_PRODUCTS.map { it.id }.toSet(), demoCategories = SAMPLE_CATEGORIES.map { it.id }.toSet())
        val clean = s.withoutDemo()
        assertEquals(s.cart, clean.cart)
        assertEquals(listOf(real), clean.products)
        assertEquals("empty", clean.categories.single().id)
    }
}
