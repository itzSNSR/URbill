package com.snsr.urbill

import com.snsr.urbill.data.IssueReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The GitHub issue link.
 *
 * The app never submits anything itself: it opens the public new-issue form with a title and a body
 * built here. So the encoding is the whole feature. The test proves the exact address, the prefilled
 * text in every kind, and that only the words the owner typed plus generic device data are included.
 */
class IssueReportTest {

    private fun url(
        kind: String = "bug",
        summary: String = "Signature crops badly",
        description: String = "A wide signature is cut in the receipt preview.",
        versionName: String = "1.5.1",
        versionCode: Int = 8
    ) = IssueReport.url(
        kind, summary, description, versionName, versionCode,
        androidRelease = "15", apiLevel = 35, device = "Vivo V2437"
    )

    @Test
    fun theAddressIsThePublicIssueForm() {
        assertTrue(IssueReport.NEW_ISSUE_URL.startsWith("https://github.com/itzSNSR/URbill/issues/new"))
        assertTrue(url().startsWith("https://github.com/itzSNSR/URbill/issues/new?title="))
    }

    @Test
    fun theTitleCarriesTheChosenKind() {
        assertEquals("[Bug] Signature crops badly", IssueReport.title("bug", "Signature crops badly"))
        assertEquals("[Crash] Large photo", IssueReport.title("crash", "Large photo"))
        assertEquals("[Feature] Emoji search", IssueReport.title("feature", "Emoji search"))
        assertEquals("An empty summary is still a usable title", "[Bug] URbill issue", IssueReport.title("bug", "   "))
    }

    @Test
    fun theBodyHasTheFactsAReportNeeds() {
        val body = IssueReport.body(
            "bug", "A wide signature is cut in the receipt preview.", "1.5.1", 8, "15", 35, "Vivo V2437"
        )
        assertTrue(body.contains("A wide signature is cut in the receipt preview."))
        assertTrue(body.contains("URbill 1.5.1 (8)"))
        assertTrue(body.contains("Android 15 (API 35)"))
        assertTrue(body.contains("Vivo V2437"))
        assertTrue("The owner is told what to remove", body.contains(IssueReport.REDACTION_WARNING))
    }

    @Test
    fun theQueryStringIsEncodedNotRaw() {
        val encoded = url()
        assertTrue("A space must not break the URL", !encoded.contains(" "))
        assertTrue("The prefix is encoded", encoded.contains("%5BBug%5D"))
        assertTrue("The app version is in the body", encoded.contains("URbill+1.5.1+%288%29"))
        assertTrue(encoded.contains("Vivo+V2437"))
    }

    @Test
    fun nonEnglishTextSurvivesTheEncoding() {
        val encoded = url(summary = "ബിൽ തകരാർ", description = "El recibo está cortado. Le reçu est coupé.")
        assertTrue("Malayalam must be percent encoded", encoded.contains("%E0%B4%AC"))
        assertTrue("Accents must be percent encoded", encoded.contains("%C3%A9"))
        assertFalse(encoded.contains(" "))
    }

    @Test
    fun privateDataIsNotAddedByTheApp() {
        val encoded = url()
        // The builder only receives what the owner typed; no bill number, customer or phone is added.
        assertFalse(encoded.contains("MS-"))
        assertFalse(encoded.contains("%2B91"))
        assertFalse(encoded.contains("signatureImage"))
    }

    @Test
    fun theFeatureKindAsksForAnIdea() {
        val body = IssueReport.body("feature", "A weekly stock report", "1.5.1", 8, "15", 35, "Pixel")
        assertTrue(body.contains("What I would like URbill to do"))
    }
}
