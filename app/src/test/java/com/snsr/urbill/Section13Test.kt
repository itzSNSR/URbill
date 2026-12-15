package com.snsr.urbill

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Looper
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.data.AppPreferences
import com.snsr.urbill.data.PromoShare
import com.snsr.urbill.data.Repository
import com.snsr.urbill.data.UrbillDatabase
import com.snsr.urbill.data.loadStoredImage
import com.snsr.urbill.data.saveSquareCrop
import com.snsr.urbill.model.BarcodePrefs
import com.snsr.urbill.model.SquareCrop
import com.snsr.urbill.model.VisualSizing
import com.snsr.urbill.screens.scanPaused
import com.snsr.urbill.state.AppState
import com.snsr.urbill.state.AppStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
 * Section 13 regression cover: final Grid View proportions and controls, 1:1 square crop maths and
 * saved output, scanner-on-by-default with preserved saved preferences, and the new Share URbill
 * caption in WhatsApp bold and plain form.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class Section13Test {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun wipe() {
        runBlocking(Dispatchers.IO) {
            UrbillDatabase.get(context).clearAllTables()
            AppPreferences(context).putString(AppPreferences.Keys.settings, null)
            File(context.filesDir, "urbill_state.json").delete()
            File(context.filesDir, "receipts").deleteRecursively()
            context.filesDir.listFiles()?.filter {
                it.name.startsWith("img-") || it.name.startsWith("picked") || it.name.startsWith("media")
            }?.forEach { it.delete() }
        }
    }

    @After
    fun wipeAfter() = wipe()

    private fun await(store: AppStore) {
        val main = shadowOf(Looper.getMainLooper())
        val deadline = System.nanoTime() + 15_000_000_000L
        while ((store.loading || store.saving) && System.nanoTime() < deadline) {
            main.idle()
            Thread.sleep(10)
        }
        assertFalse("Store never finished loading or saving", store.loading || store.saving)
        assertNull("Store reported a storage error", store.storageError)
    }

    private fun newStore(): AppStore =
        AppStore(ApplicationProvider.getApplicationContext()).also { await(it) }

    private fun withSamples(): AppStore {
        val store = newStore()
        store.finishSetup("Test Shop", "1 Main Road", "+91", "", null)
        store.finishOnboarding(false)
        await(store)
        assertTrue(store.state.setupDone)
        return store
    }

    /* 1. Grid View redesign constants */

    @Test
    fun gridUsesStrictSquareArtLargeMarksAndAccessibleControls() {
        assertEquals("The grid art area is a strict 1:1 square", 1f, VisualSizing.GRID_ART_RATIO, 0f)
        assertEquals("No internal art padding in the grid", 0f, VisualSizing.GRID_ART_PADDING_DP, 0f)
        assertTrue("Emoji marks are much larger than the old tile", VisualSizing.GRID_EMOJI_FRACTION >= 0.72f)
        assertTrue("Grid text marks are larger too", VisualSizing.gridTextFraction(1) >= 0.60f)
        assertTrue(VisualSizing.gridTextFraction(2) < VisualSizing.gridTextFraction(1))
        assertTrue(VisualSizing.gridTextFraction(3) < VisualSizing.gridTextFraction(2))
        assertTrue("Plus and minus hit at least 48 dp", VisualSizing.GRID_CONTROL_TOUCH_DP >= 48f)
        assertTrue("Counter is bold and readable", VisualSizing.GRID_COUNTER_FONT_SP >= 15f)
        assertTrue("Inline controls only where there is width", VisualSizing.GRID_INLINE_CONTROLS_MIN_DP >= 240f)
    }

    /* 2. Square crop maths and saved file */

    @Test
    fun squareCropGeometryCoversTheViewportAtEveryRotation() {
        // A wide picture at zoom 1 covers the square by its height.
        val wide = SquareCrop.baseScale(300f, 100f, 0f, 100f)
        assertEquals(1f, wide, 0.0001f)
        val bounds = SquareCrop.rotatedBounds(300f, 100f, 0f)
        assertEquals(300f, bounds[0], 0.01f)
        assertEquals(100f, bounds[1], 0.01f)
        // Rotating 90 degrees swaps the bounding box.
        val swapped = SquareCrop.rotatedBounds(300f, 100f, 90f)
        assertEquals(100f, swapped[0], 0.01f)
        assertEquals(300f, swapped[1], 0.01f)
        // A shorter picture covers the square by being scaled up.
        assertEquals(2f, SquareCrop.baseScale(300f, 50f, 0f, 100f), 0.0001f)
        assertEquals(2f, SquareCrop.baseScale(50f, 300f, 0f, 100f), 0.0001f)
        assertEquals(1f, SquareCrop.baseScale(300f, 100f, 90f, 100f), 0.0001f)
        // Zoom is clamped to the allowed range.
        assertEquals(SquareCrop.MIN_ZOOM, SquareCrop.zoomOf(0.2f), 0f)
        assertEquals(SquareCrop.MAX_ZOOM, SquareCrop.zoomOf(99f), 0f)
        assertEquals(1f, SquareCrop.zoomOf(Float.NaN), 0f)
        // Offsets beyond the edge are clamped so blank bars never show.
        val max = SquareCrop.maxOffset(300f, 100f, 0f, 100f, 2f)
        assertEquals(250f, max[0], 0.001f)
        assertEquals(50f, max[1], 0.001f)
        val clamped = SquareCrop.clampOffset(999f, -999f, max[0], max[1])
        assertEquals(250f, clamped[0], 0.001f)
        assertEquals(-50f, clamped[1], 0.001f)
        // Rotation wraps and invalid input is safe.
        assertEquals(270f, SquareCrop.normalizeRotation(-90f), 0f)
        assertEquals(10f, SquareCrop.normalizeRotation(370f), 0f)
        assertEquals(0f, SquareCrop.normalizeRotation(Float.NaN), 0f)
        assertEquals(1f, SquareCrop.baseScale(0f, 0f, 0f, 100f), 0f)
        val safe = SquareCrop.clampOffset(Float.NaN, Float.POSITIVE_INFINITY, Float.NaN, -1f)
        assertEquals(0f, safe[0], 0f)
        assertEquals(0f, safe[1], 0f)
        // Output size is bounded by the quality cap and never upscaled past the crop's source size.
        assertEquals(1024, SquareCrop.outputSide(4000f, 3000f))
        assertEquals(80, SquareCrop.outputSide(120f, 80f))
        assertEquals(250, SquareCrop.outputSide(1000f, 1000f, 1024, 4f))
        assertEquals(1, SquareCrop.outputSide(0f, 0f))
    }

    @Test
    fun saveSquareCropWritesAPrivateSquareAndKeepsMissingSourceSafe() {
        assertNull(saveSquareCrop(context, "missing.jpg", 0f, 1f, 0f, 0f, 1000f))
        assertNull(saveSquareCrop(context, "missing.jpg", 0f, 1f, 0f, 0f, 0f))

        val source = Bitmap.createBitmap(240, 120, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.rgb(200, 40, 40))
        val file = File(context.filesDir, "img-source13.jpg")
        file.outputStream().use { check(source.compress(Bitmap.CompressFormat.JPEG, 95, it)) }

        val saved = requireNotNull(saveSquareCrop(context, file.name, 0f, 1f, 0f, 0f, 1000f))
        assertTrue("Saved crop is a private img- file", saved.startsWith("img-"))
        val out = requireNotNull(loadStoredImage(context, saved, 2048))
        assertEquals("Crop output is square", out.width, out.height)
        assertTrue("Smallest side of this source is 120 px", out.width == 120)

        // Rotation, zoom and a wild pan still save a valid square inside the file bounds.
        val rotated = requireNotNull(saveSquareCrop(context, file.name, 90f, 2.5f, 5000f, -5000f, 1000f))
        val turned = requireNotNull(loadStoredImage(context, rotated, 2048))
        assertEquals(turned.width, turned.height)
        assertTrue(turned.width in 1..1024)

        // The cancel path is what the crop screen uses for a fresh pick: deleting only the new
        // temporary file leaves the previous product image intact.
        val previous = requireNotNull(saveSquareCrop(context, file.name, 0f, 1f, 0f, 0f, 1000f))
        val fresh = requireNotNull(saveSquareCrop(context, file.name, 0f, 1.2f, 0f, 0f, 1000f))
        assertTrue(File(context.filesDir, fresh).delete())
        assertNotNull(loadStoredImage(context, previous, 512))
        assertFalse(File(context.filesDir, fresh).exists())
    }

    /* 3. Barcode scanner on by default, saved preference preserved */

    @Test
    fun freshInstallEnablesBarcodeScannerAndSavedOffPreferenceIsKept() {
        assertTrue("Fresh default state has scanner mode on", AppState().barcode.enabled)
        assertTrue("Fresh BarcodePrefs default is on", BarcodePrefs().enabled)

        val fresh = newStore()
        assertTrue("A brand new shop shows the centre scanner", fresh.state.barcode.enabled)

        val store = withSamples()
        assertTrue(store.state.barcode.enabled)
        // An owner who turns scanner mode off keeps that choice across a restart/update.
        store.set { it.copy(barcode = it.barcode.copy(enabled = false)) }
        await(store)
        store.reload()
        await(store)
        assertFalse("Saved off preference is preserved", store.state.barcode.enabled)

        // Turning it back on through Settings works and persists.
        store.set { it.copy(barcode = it.barcode.copy(enabled = true)) }
        await(store)
        store.reload()
        await(store)
        assertTrue(store.state.barcode.enabled)
        assertTrue("No bill is created by toggling scanner mode", store.state.bills.isEmpty())
    }

    @Test
    fun scannerModeOnlyChangesNavigationNotBillingOrPermissions() {
        // Manual billing helpers are independent of the scanner setting; a paused scanner dialog
        // still blocks callbacks and resumes when closed.
        assertTrue(scanPaused("0001", null))
        assertFalse(scanPaused(null, null))
        val store = withSamples()
        store.set { it.copy(barcode = it.barcode.copy(enabled = false)) }
        await(store)
        val milk = store.state.products.first { it.id == "demo-milk" }
        assertTrue("Manual billing works with scanner mode off", store.addToCart(milk, 1000))
        assertEquals(2800L, store.state.total)
    }

    /* 4. Share URbill caption */

    @Test
    fun captionKeepsParagraphsBoldMarkersAndLinks() {
        val bold = PromoShare.CAPTION
        val plain = PromoShare.CAPTION_PLAIN
        assertEquals(
            "*URbill — Your Business. Your Bill.*\n\n" +
                "A free, open-source, offline-first billing app designed for businesses of all sizes.\n\n" +
                "✨ *Everything your business needs:*\n\n" +
                "• Offline billing\n• Professional PDF receipts\n• Barcode scanning\n• Inventory management\n" +
                "• Custom units and flexible pricing\n• Multiple currencies\n• UPI payment QR codes\n• Sales analytics\n\n" +
                "*100% Free. Open Source. No Subscriptions.*\n\n" +
                "🌐 *Explore & Download:*\nhttps://urbill.ai.studio/\n\n" +
                "💻 *Source Code:*\nhttps://github.com/itzSNSR/URbill\n\n" +
                "Developed by SNSR.",
            bold
        )
        assertFalse("Plain caption has no WhatsApp asterisks", plain.contains("*"))
        assertEquals("Plain caption is the same text without markers", plain, bold.replace("*", ""))
        assertEquals("Paragraph breaks and blank lines match", bold.count { it == '\n' }, plain.count { it == '\n' })
        assertTrue(bold.contains("\n\n"))
        assertTrue(plain.contains("https://urbill.ai.studio/"))
        assertTrue(plain.contains("https://github.com/itzSNSR/URbill"))
        assertEquals("WhatsApp gets bold markers", PromoShare.CAPTION, PromoShare.captionFor("com.whatsapp"))
        assertEquals("Other apps get plain text", PromoShare.CAPTION_PLAIN, PromoShare.captionFor("com.example.chat"))

        val poster = PromoShare.preparePoster(context)
        val text = PromoShare.textSendIntent()
        assertEquals(PromoShare.CAPTION_PLAIN, text.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals("text/plain", text.type)
        // Poster stays byte-exact and 16:9 (owner file checksum already covered in Section12Test).
        assertEquals("urbill_share_poster.png", poster.name)
        assertEquals(4_240_922L, poster.length())
    }

    @Test
    fun posterShareIntentCarriesWhatsappCaptionAndReadGrant() {
        val poster = PromoShare.preparePoster(context)
        // Robolectric does not parse the provider meta-data; the live content URI runs on a device.
        val providerWorks = try {
            FileProvider.getUriForFile(context, "${context.packageName}.files", poster)
            true
        } catch (_: Throwable) {
            false
        }
        assumeTrue("Robolectric does not parse provider meta-data; the live grant runs on a device", providerWorks)
        val intent = PromoShare.posterSendIntent(context, poster)
        assertEquals("image/png", intent.type)
        assertEquals("Poster share carries the WhatsApp-formatted caption", PromoShare.CAPTION, intent.getStringExtra(Intent.EXTRA_TEXT))
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertNotNull(intent.clipData)
    }
}
