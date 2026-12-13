package com.snsr.urbill

import com.snsr.urbill.model.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

/**
 * Section 8D: country, calling code and currency.
 *
 * Everything here runs offline against bundled tables, so these tests also prove that no network
 * or location permission is needed to pick a country or a currency.
 */
class CurrencyTest {

    @After fun restoreActiveCurrency() = Money.setActive(Currencies.INR)

    /* ---------------------------------------------------------------- */
    /* The catalogue                                                     */
    /* ---------------------------------------------------------------- */

    @Test fun catalogueCoversTheMajorCurrenciesOffline() {
        assertTrue("The currency list is bundled", Currencies.all.size > 150)
        assertTrue("The country list is bundled", Countries.all.size > 150)
        assertEquals("INR", Currencies.INR.code)
        assertEquals("₹", Currencies.INR.symbol)
        assertEquals(2, Currencies.INR.decimals)
        assertEquals("IN", Countries.INDIA.iso)
        assertEquals("91", Countries.INDIA.dial)
    }

    @Test fun minorUnitCountsMatchIso() {
        assertEquals(2, Currencies.of("USD").decimals)
        assertEquals(2, Currencies.of("EUR").decimals)
        assertEquals(0, Currencies.of("JPY").decimals)
        assertEquals(0, Currencies.of("KRW").decimals)
        assertEquals(3, Currencies.of("KWD").decimals)
        assertEquals(3, Currencies.of("BHD").decimals)
        assertEquals(100L, Currencies.of("USD").scale)
        assertEquals(1L, Currencies.of("JPY").scale)
        assertEquals(1000L, Currencies.of("KWD").scale)
    }

    @Test fun anUnknownCodeFallsBackToRupeesInsteadOfCrashing() {
        // A hand-edited or truncated settings blob must still open the shop.
        assertEquals("INR", Currencies.of("ZZZ").code)
        assertEquals("INR", Currencies.of(null).code)
        assertEquals("INR", Currencies.of("").code)
        assertEquals("USD", Currencies.of(" usd ").code)
    }

    @Test fun everyCountryHasAUsableCurrency() {
        Countries.all.forEach { country ->
            assertTrue("${country.iso} needs a dial code", country.dial.isNotEmpty())
            assertEquals(
                "${country.iso} points at an unknown currency",
                country.currencyCode, Currencies.of(country.currencyCode).code
            )
        }
    }

    /* ---------------------------------------------------------------- */
    /* Formatting                                                        */
    /* ---------------------------------------------------------------- */

    @Test fun rupeesKeepIndianGroupingAndCustoms() {
        val inr = Currencies.INR
        assertEquals("₹1,234", Money.inr(123400, false, inr))
        assertEquals("₹1,23,456", Money.inr(12_345_600, false, inr))
        assertEquals("₹1,234.50", Money.inr(123450, true, inr))
        assertEquals("₹0", Money.inr(0, false, inr))
        // Whole amounts drop the decimals unless asked, which the rupee owner already knows.
        assertEquals("₹1,234.50", Money.inr(123450, false, inr))
    }

    @Test fun otherCurrenciesGroupTheWesternWay() {
        val usd = Currencies.of("USD")
        assertEquals("$1,234", Money.inr(123400, false, usd))
        assertEquals("$1,234,567.89", Money.inr(123_456_789, true, usd))
        assertEquals("$1,234.50", Money.inr(123450, true, usd))
        // A dollar shop never gets lakh or crore grouping.
        assertFalse(Money.inr(12_345_600, false, usd).contains("1,23"))
    }

    @Test fun zeroDecimalAndThreeDecimalCurrenciesRenderExactly() {
        val yen = Currencies.of("JPY")
        val dinar = Currencies.of("KWD")
        assertEquals("¥1,234", Money.inr(1234, true, yen))
        assertEquals("¥0", Money.inr(0, true, yen))
        assertEquals("د.ك1.234", Money.inr(1234, true, dinar))
        assertEquals("د.ك0.050", Money.inr(50, true, dinar))
        assertEquals("د.ك1.000", Money.inr(1000, true, dinar))
        // Three decimals are never trimmed into a different amount.
        assertEquals("1.234", Moneys.text(1234, dinar))
        assertEquals("0.05", Moneys.text(50, dinar))
    }

    /* ---------------------------------------------------------------- */
    /* Parsing typed amounts                                             */
    /* ---------------------------------------------------------------- */

    @Test fun parsingRespectsTheCurrencysPrecision() {
        val usd = Currencies.of("USD")
        val yen = Currencies.of("JPY")
        val dinar = Currencies.of("KWD")
        assertEquals(12345L, Money.parse("123.445", currency = usd))
        assertEquals(123L, Money.parse("1.23", currency = usd))
        assertEquals(120L, Money.parse("1.2", currency = usd))
        assertEquals(1234L, Money.parse("1234", currency = yen))
        assertEquals(1234L, Money.parse("1234.4", currency = yen))
        assertEquals(1234L, Money.parse("1.234", currency = dinar))
        assertEquals(1234L, Money.parse("1.2344", currency = dinar))
        for (invalid in listOf("-1", "1..2", "NaN", "Infinity", "1e50", "")) {
            assertNull(Money.parse(invalid, currency = usd))
        }
    }

    /* ---------------------------------------------------------------- */
    /* Historical bills are never relabelled or converted                 */
    /* ---------------------------------------------------------------- */

    @Test fun anOldBillKeepsItsOwnCurrencyAfterTheShopSwitches() {
        val rupeeBill = Bill("B-1", "id1", totalPaise = 50_000, currencyCode = null)
        val dollarBill = Bill("B-2", "id2", totalPaise = 5_000, currencyCode = "USD")
        // The shop now bills in dollars.
        Money.setActive(Currencies.of("USD"))
        assertEquals("₹500", Money.inr(rupeeBill.totalPaise, false, rupeeBill.currency))
        assertEquals("$50", Money.inr(dollarBill.totalPaise, false, dollarBill.currency))
        assertEquals("INR", rupeeBill.currency.code)
        assertEquals(2, rupeeBill.currency.decimals)
        // No conversion happens anywhere: the stored minor units are untouched.
        assertEquals(50_000L, rupeeBill.totalPaise)
        assertEquals(5_000L, dollarBill.totalPaise)
    }

    @Test fun unlikeCurrenciesAreNeverAddedTogether() {
        val rupee = Bill("B-1", "id1", totalPaise = 10_000, currencyCode = "INR",
            payments = listOf(LedgerEntry("p1", 1, LedgerKind.PAYMENT, 10_000, atEpochMs = 1)))
        val dollar = Bill("B-2", "id2", totalPaise = 1_000, currencyCode = "USD",
            payments = listOf(LedgerEntry("p2", 2, LedgerKind.PAYMENT, 500, atEpochMs = 2)))
        val bills = listOf(rupee, dollar)
        val active = Currencies.INR
        val sameCurrency = bills.filter { it.currency.code == active.code }
        assertEquals(10_000L, sameCurrency.sumOf { it.netSale })
        assertEquals(1, sameCurrency.size)
        // And the dollar figure is still rendered as dollars, not converted into rupees.
        assertEquals("$5", Money.inr(dollar.outstanding, false, dollar.currency))
    }

    /* ---------------------------------------------------------------- */
    /* Phone numbers                                                     */
    /* ---------------------------------------------------------------- */

    @Test fun phoneNumbersKeepTheCountryAndLoseTheTrunkZero() {
        assertEquals("+919876543210", Moneys.phoneParts("91", "9876543210"))
        assertEquals("+447700900123", Moneys.phoneParts("44", "07700900123"))
        assertEquals("+12025550143", Moneys.phoneParts("1", "2025550143"))
        // A zero written into the dial field by hand must not become "++" or swallow digits.
        assertEquals("+919876543210", Moneys.phoneParts("+91", "98765 43210"))
        // Legacy numbers with no stored dial are Indian.
        assertEquals("+919876543210", Moneys.phoneParts(Countries.INDIA.dial, "9876543210"))
    }

    @Test fun aTypedNumberSplitsIntoCountryAndNationalParts() {
        val india = Countries.splitDial("+91 98765 43210")
        assertNotNull(india)
        assertEquals("IN", india!!.first.iso)
        assertEquals("9876543210", india.second)

        // Longest dial code wins, so +971 is the UAE and not a "+9" prefix.
        val uae = Countries.splitDial("+971501234567")
        assertNotNull(uae)
        assertEquals("AE", uae!!.first.iso)
        assertEquals("501234567", uae.second)

        val uk = Countries.splitDial("+447700900123")
        assertNotNull(uk)
        assertEquals("GB", uk!!.first.iso)

        assertNull("A number with no country code cannot be split", Countries.splitDial("9876543210"))
    }

    @Test fun oneGlobalLengthRuleIsNeverApplied() {
        // 10 digits in India, 9 in the UAE, 11 in the UK: all must survive untouched.
        listOf("91" to "9876543210", "971" to "501234567", "44" to "7700900123").forEach { (dial, national) ->
            assertEquals("+$dial$national", Moneys.phoneParts(dial, national))
        }
    }

    /* ---------------------------------------------------------------- */
    /* Compact shop figures                                              */
    /* ---------------------------------------------------------------- */

    @Test fun compactFiguresFollowTheCurrencyNotTheRupee() {
        assertEquals("₹1.5L", Money.inrShort(15_000_000, Currencies.INR))
        assertEquals("₹2Cr", Money.inrShort(2_000_000_000, Currencies.INR))
        assertEquals("$1.5M", Money.inrShort(150_000_000, Currencies.of("USD")))
        assertEquals("$2B", Money.inrShort(200_000_000_000, Currencies.of("USD")))
        assertEquals("$34k", Money.inrShort(3_400_000, Currencies.of("USD")))
    }

    @Test fun percentageAndLocalizedDisplayDoNotChangeTheScale() {
        for (code in listOf("JPY", "KWD", "USD", "EUR")) {
            Money.setActive(Currencies.of(code))
            assertEquals(425, Money.parseBp("4,25"))
            assertEquals("4.25", Money.bpText(425))
        }
        Money.setActive(Currencies.of("EUR"), "fr")
        assertEquals("€1\u202f234,56", Money.inr(123456))
        assertEquals(123456L, Money.parse("1234.56"))
        Money.setActive(Currencies.of("JPY"))
        assertEquals(124L, Money.parse("123.5"))
        assertNull(Money.parse("1000000000000"))
        Money.setActive(Currencies.of("KWD"))
        assertEquals(1235L, Money.parse("1.2345"))
    }

    @Test fun customEntriesAndInternationalNumbersValidateOffline() {
        assertNull(Currencies.entry("AB", "Q", 2))
        assertNull(Currencies.entry("QAZ", "", 2))
        assertNull(Currencies.entry("QAZ", "Q", 4))
        assertEquals(Currencies.of("JPY"), Currencies.entry("JPY", "X", 3))
        assertNull(Countries.region("", " ", "44", Currencies.INR))
        assertNull(Countries.region("", "Islands", "012", Currencies.INR))
        assertFalse(Moneys.validPhone("44", "123"))
        assertTrue(Moneys.validPhone("91", ""))
        assertTrue(Moneys.validPhone("971", "501234567"))
        assertTrue(Moneys.validPhone("44", "07700900123"))
        assertEquals("+390612345678", Moneys.phoneParts("39", "0612345678"))
        assertEquals("+447700900123", Moneys.phoneParts("91", "+447700900123"))
    }
}
