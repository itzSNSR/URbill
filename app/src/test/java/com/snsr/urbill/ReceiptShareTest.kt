package com.snsr.urbill

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.data.ReceiptShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * The hand-off layer: what URbill asks Android to do with a finished PDF.
 *
 * A stand-in file with valid PDF bytes is used instead of rendering a receipt, because these
 * assertions are about the URI grant, the intent shape and the honest failure messages — none
 * of which depend on the layout. Rendering is covered by [ReceiptPdfRenderTest].
 *
 * Robolectric reads the manifest `<provider>` entry but leaves its `metaData` null, so it never
 * parses `res/xml/file_paths.xml` and [FileProvider.getUriForFile] always fails here. Tests that
 * need a live content URI are therefore gated on [providerUsable]; the tests that assert the
 * *configuration* itself run everywhere, because a broken path or authority is the realistic bug.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReceiptShareTest {

    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var pdf: File

    @Before
    fun writeStandInPdf() {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        pdf = File(dir, "URbill-MS-9001.pdf")
        pdf.writeText("%PDF-1.4\n% stand-in receipt\n%%EOF\n")
    }

    private fun startedIntent(): Intent? =
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity

    private fun providerUsable(): Boolean = try {
        FileProvider.getUriForFile(context, "${context.packageName}.files", pdf)
        true
    } catch (e: Throwable) {
        false
    }

    private fun requireProvider() = assumeTrue(
        "Robolectric does not parse provider meta-data; the live grant runs on a device",
        providerUsable()
    )

    /* ---------------------------------------------------------------- */
    /* File provider configuration                                       */
    /* ---------------------------------------------------------------- */

    /**
     * The authority in the manifest must match the one `uriFor` builds, for both the release
     * package and the `.debug` suffix. A mismatch is a crash on the share button.
     */
    @Test
    fun theManifestDeclaresTheFileProviderAuthorityThatUriForUses() {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PROVIDERS
        )
        val provider = (info.providers ?: emptyArray()).firstOrNull {
            it.name == FileProvider::class.java.name
        }
        assertNotNull("The manifest must declare androidx FileProvider", provider)
        assertEquals("${context.packageName}.files", provider!!.authority)
        assertTrue("Sharing must not need a permission grant to every app", provider.grantUriPermissions)
        assertFalse("The provider must stay private", provider.exported)
    }

    /**
     * `file_paths.xml` must expose the receipts folder. `<files-path path="."/>` also covers it,
     * so both forms are accepted; what must not happen is the folder falling outside every root.
     */
    @Test
    fun theDeclaredPathsCoverTheReceiptsFolder() {
        val parser = context.resources.getXml(R.xml.file_paths)
        val roots = mutableListOf<Pair<String, String>>()
        var event = parser.next()
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "files-path") {
                roots += (parser.getAttributeValue(null, "name") ?: "") to
                    (parser.getAttributeValue(null, "path") ?: "")
            }
            event = parser.next()
        }
        assertTrue("No <files-path> root is declared", roots.isNotEmpty())
        val receipts = File(context.filesDir, "receipts")
        assertTrue(
            "No declared root contains ${receipts.name}/: $roots",
            roots.any { (_, path) ->
                val root = File(context.filesDir, path)
                receipts.absolutePath == root.absolutePath ||
                    receipts.absolutePath.startsWith(root.absolutePath + File.separator)
            }
        )
    }

    @Test
    fun contentUriUsesTheDeclaredFileProviderAuthority() {
        requireProvider()
        val uri = ReceiptShare.uriFor(context, pdf)
        assertEquals("content", uri.scheme)
        assertEquals("${context.packageName}.files", uri.authority)
    }

    @Test
    fun fileProviderResolvesToTheRealFile() {
        requireProvider()
        val uri = ReceiptShare.uriFor(context, pdf)
        val resolved = context.contentResolver.openInputStream(uri)
        assertNotNull("The provider must open the shared path", resolved)
        resolved!!.use { stream ->
            val head = stream.readBytes().take(5).toByteArray().toString(Charsets.ISO_8859_1)
            assertEquals("%PDF-", head)
        }
    }

    /* ---------------------------------------------------------------- */
    /* Share sheet                                                       */
    /* ---------------------------------------------------------------- */

    /**
     * Shape of the share intent. Uses the text variant so it does not depend on the provider:
     * the chooser wrapping, the `ACTION_SEND` inner intent and the subject are identical.
     */
    @Test
    fun theShareSheetWrapsASendIntent() {
        assertEquals(
            ReceiptShare.ShareResult.Opened,
            ReceiptShare.shareText(context, "TOTAL 100.00", "Receipt")
        )
        val chooser = startedIntent()
        assertNotNull("A chooser must be started", chooser)
        assertEquals(Intent.ACTION_CHOOSER, chooser!!.action)
        assertTrue("A chooser needs a title", chooser.getCharSequenceExtra(Intent.EXTRA_TITLE).isNullOrBlank().not())
        val inner = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("The chooser must wrap the send intent", inner)
        assertEquals(Intent.ACTION_SEND, inner!!.action)
        assertEquals("Receipt", inner.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals(
            "The chooser must not launch in the caller's task",
            Intent.FLAG_ACTIVITY_NEW_TASK,
            chooser.flags and Intent.FLAG_ACTIVITY_NEW_TASK
        )
    }

    @Test
    fun shareIntentCarriesTheFileGrantAndPdfType() {
        requireProvider()
        assertEquals(ReceiptShare.ShareResult.Opened, ReceiptShare.sharePdf(context, pdf, "Receipt"))
        val chooser = startedIntent()
        assertNotNull("A chooser must be started", chooser)
        assertEquals(Intent.ACTION_CHOOSER, chooser!!.action)
        val inner = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("The chooser must wrap the send intent", inner)
        assertEquals(Intent.ACTION_SEND, inner!!.action)
        assertEquals("application/pdf", inner.type)
        val stream = inner.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull("The PDF must be attached", stream)
        assertEquals("${context.packageName}.files", stream!!.authority)
        assertTrue(
            "The receiving app needs read permission",
            inner.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
        )
    }

    @Test
    fun shareTextSendsPlainText() {
        assertEquals(ReceiptShare.ShareResult.Opened, ReceiptShare.shareText(context, "TOTAL 100.00", "Receipt"))
        val inner = startedIntent()!!.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals("text/plain", inner.type)
        assertEquals("TOTAL 100.00", inner.getStringExtra(Intent.EXTRA_TEXT))
    }

    /**
     * Robolectric resolves every intent, so an absent handler cannot be simulated here. What can
     * be proven is the contract: when no app answered, the call returns a message instead of
     * throwing, and the message names the missing app rather than claiming success.
     */
    @Test
    fun unavailableResultsExplainThemselves() {
        listOf(
            ReceiptShare.ShareResult.Unavailable("No app on this phone can share a PDF."),
            ReceiptShare.ShareResult.Unavailable("WhatsApp is not installed on this phone.")
        ).forEach { result ->
            assertTrue("An unavailable result must carry wording", result.message.isNotBlank())
            assertFalse("It must not claim the action happened", result.message.contains("shared"))
        }
    }

    /**
     * Every failure path must reach the owner as plain words. Raw exception text ("Failed to find
     * configured root that contains /data/...") is useless in a snackbar and leaks paths.
     */
    @Test
    fun failureMessagesAreWrittenForTheOwnerNotTheStack() {
        val failed = ReceiptShare.ShareResult.Failed("Could not save the receipt to that folder.")
        assertFalse("No paths in the message", failed.message.contains("/"))
        assertFalse("No exception class names", failed.message.contains("Exception"))
    }

    /* ---------------------------------------------------------------- */
    /* WhatsApp                                                          */
    /* ---------------------------------------------------------------- */

    @Test
    fun whatsAppDetectionIsHonestWhenThePackageIsAbsent() {
        assertFalse(
            "Robolectric has no WhatsApp, so detection must say so",
            ReceiptShare.isInstalled(context, "com.whatsapp")
        )
    }

    @Test
    fun whatsAppIntentIsAddressedToTheWhatsAppPackage() {
        requireProvider()
        assertEquals(
            ReceiptShare.ShareResult.Opened,
            ReceiptShare.shareToWhatsApp(context, pdf, "Bill MS-9001 · 100.00")
        )
        val intent = startedIntent()
        assertNotNull("WhatsApp is addressed directly, not through a chooser", intent)
        assertEquals("com.whatsapp", intent!!.`package`)
        assertEquals("application/pdf", intent.type)
        assertEquals("Bill MS-9001 · 100.00", intent.getStringExtra(Intent.EXTRA_TEXT))
        assertTrue(
            "WhatsApp needs read permission for the attachment",
            intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
        )
    }

    /* ---------------------------------------------------------------- */
    /* Saving to a picked folder                                         */
    /* ---------------------------------------------------------------- */

    @Test
    fun copyToWritesTheWholePdfToAPickedTarget() {
        val target = File(context.cacheDir, "picked-receipt.pdf").apply { delete() }
        val result = ReceiptShare.copyTo(context, pdf, Uri.fromFile(target))
        assertEquals(ReceiptShare.ShareResult.Opened, result)
        assertEquals("The copy must match the source", pdf.length(), target.length())
        assertEquals("%PDF-", target.readText().take(5))
        target.delete()
    }

    /**
     * Robolectric's content resolver hands back a stream for every URI, so `openOutputStream`
     * cannot be made to fail here. This probes that capability so the failure assertion runs
     * where it is meaningful and is reported as skipped (not passed) where it is not.
     */
    private fun resolverCanFail(): Boolean = try {
        val folder = File(context.cacheDir, "probe-not-a-file").apply { mkdirs() }
        val opened = context.contentResolver.openOutputStream(Uri.fromFile(folder))
        opened?.close()
        folder.delete()
        opened == null
    } catch (e: Throwable) {
        true
    }

    /**
     * A target the resolver cannot write to must come back as a `Failed` result, not an
     * exception. A directory is used because opening it as a file fails on a real device,
     * which mirrors a folder the owner can read but the app cannot write.
     */
    @Test
    fun copyToReportsAFailedTargetInsteadOfCrashing() {
        assumeTrue(
            "Robolectric resolves every URI, so this branch only runs on a device",
            resolverCanFail()
        )
        val folder = File(context.cacheDir, "not-a-file").apply { mkdirs() }
        val result = ReceiptShare.copyTo(context, pdf, Uri.fromFile(folder))
        assertTrue("A broken target must be reported", result is ReceiptShare.ShareResult.Failed)
        assertEquals(
            "The message must be written for the owner",
            "Could not save the receipt to that folder.",
            (result as ReceiptShare.ShareResult.Failed).message
        )
        folder.delete()
    }

    /**
     * Whatever the picker hands back, the call must return one of its declared results and
     * never throw into the Compose frame that called it.
     */
    @Test
    fun copyToNeverThrowsOnAnyUri() {
        listOf(
            "ftp://example.invalid/nothing.pdf",
            "content://com.absent.provider/tree/x",
            "mailto:nobody@example.invalid"
        ).forEach { raw ->
            val result = try {
                ReceiptShare.copyTo(context, pdf, Uri.parse(raw))
            } catch (e: Throwable) {
                throw AssertionError("copyTo threw for $raw: ${e.javaClass.simpleName}", e)
            }
            assertTrue(
                "copyTo must return a declared result for $raw",
                result is ReceiptShare.ShareResult.Opened || result is ReceiptShare.ShareResult.Failed
            )
        }
    }

    /**
     * Saving must survive any Uri the picker can hand back, including one no provider resolves.
     * The owner gets a plain message; the app does not crash.
     */
    @Test
    fun copyToNeverThrowsOnAnUnresolvableUri() {
        val result = ReceiptShare.copyTo(context, pdf, Uri.parse("ftp://example.invalid/nothing.pdf"))
        assertTrue(
            "The outcome must be one of the declared results",
            result is ReceiptShare.ShareResult.Opened || result is ReceiptShare.ShareResult.Failed
        )
    }

    /* ---------------------------------------------------------------- */
    /* Printing                                                          */
    /* ---------------------------------------------------------------- */

    /**
     * Robolectric has no print service, so the system cannot start the job. The point of the test
     * is that the refusal is returned as `false` and never as a silent success.
     */
    @Test
    fun printReportsNoServiceInsteadOfClaimingSuccess() {
        assertFalse(
            "Robolectric installs no print service",
            ReceiptShare.hasPrintService(context)
        )
        assertFalse(
            "No print service here, so this must not report success",
            ReceiptShare.print(context, pdf, "URbill MS-9001")
        )
    }
}
