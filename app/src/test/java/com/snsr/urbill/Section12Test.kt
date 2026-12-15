package com.snsr.urbill

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.data.AppPreferences
import com.snsr.urbill.data.BrandArt
import com.snsr.urbill.data.PromoShare
import com.snsr.urbill.data.ReceiptPdf
import com.snsr.urbill.data.Repository
import com.snsr.urbill.data.UrbillDatabase
import com.snsr.urbill.model.Countries
import com.snsr.urbill.model.Currencies
import com.snsr.urbill.model.Currency
import com.snsr.urbill.model.ItemsFilter
import com.snsr.urbill.model.PaperSize
import com.snsr.urbill.model.PayMethod
import com.snsr.urbill.model.ReceiptOptions
import com.snsr.urbill.model.ReceiptTemplate
import com.snsr.urbill.model.RegionForm
import com.snsr.urbill.model.TempItemRules
import com.snsr.urbill.model.VisualSizing
import com.snsr.urbill.model.findProductByBarcode
import com.snsr.urbill.model.findProductByBarcodeIncludingHidden
import com.snsr.urbill.screens.scanPaused
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.state.DialogRoute
import com.snsr.urbill.state.SheetRoute
import com.snsr.urbill.ui.INTRO_START_PROGRESS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
import java.security.MessageDigest

/**
 * Regression cover for the eleven Section 12 improvement groups after Build 9:
 * sample-only first launch, multi-select hide/unhide/delete, hidden filter fallback, scanner
 * hidden route, Temporary Item rules, product visual sizes, region form defaults, first-launch
 * tutorials, Share URbill, PDF on demand with captured options, and the splash/intro handover.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class Section12Test {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun wipe() {
        runBlocking(Dispatchers.IO) {
            UrbillDatabase.get(context).clearAllTables()
            AppPreferences(context).putString(AppPreferences.Keys.settings, null)
            File(context.filesDir, "urbill_state.json").delete()
            File(context.filesDir, "receipts").deleteRecursively()
            File(context.cacheDir, PromoShare.CACHE_DIR).deleteRecursively()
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
        assertEquals(4, store.state.products.size)
        return store
    }

    /* 1. Samples only, no Demo Mode or Clear Demo */

    @Test
    fun freshSetupSeedsFourEditableSamplesOnceWithoutFinancialActivity() {
        val store = withSamples()
        val s = store.state
        assertEquals(
            setOf("demo-chicken", "demo-milk", "demo-tomato", "demo-bread"),
            s.products.map { it.id }.toSet()
        )
        assertEquals(s.products.map { it.id }.toSet(), s.demoProducts)
        assertTrue("No demo bills are seeded", s.bills.isEmpty() && s.sales.isEmpty())
        assertTrue(s.cart.isEmpty())
        assertEquals(Repository.FIRST_BILL, s.billSeq)
        assertTrue("Samples carry no stock tracking or fake stock movement", s.products.all { !it.trackStock && it.stockMilli == 0L })

        // Saving the unchanged sample keeps the Demo badge.
        val chicken = s.products.first { it.id == "demo-chicken" }
        store.saveProduct(chicken.copy())
        await(store)
        assertTrue("demo-chicken" in store.state.demoProducts)

        // A real edit makes the sample the owner's product for good.
        store.saveProduct(chicken.copy(name = "My Chicken", pricePaise = 12345))
        await(store)
        assertFalse("demo-chicken" in store.state.demoProducts)
        assertEquals("My Chicken", store.state.products.first { it.id == "demo-chicken" }.name)

        // Deleting a sample removes it from the provenance set and never re-seeds it.
        assertEquals(1, store.deleteProducts(setOf("demo-milk")))
        await(store)
        assertEquals(3, store.state.products.size)
        assertFalse("demo-milk" in store.state.demoProducts)
        store.finishOnboarding(false)
        await(store)
        assertEquals(3, store.state.products.size)
        assertFalse(store.state.products.any { it.id == "demo-milk" })
    }

    @Test
    fun existingOrRestoredShopNeverGetsSamples() {
        val store = newStore()
        store.set { it.copy(setupDone = true) }
        await(store)
        store.finishOnboarding(false)
        await(store)
        assertTrue(store.state.setupDone)
        assertTrue(store.state.products.isEmpty())
        assertTrue(store.state.bills.isEmpty())
        assertTrue(store.state.demoProducts.isEmpty())
        assertEquals(4, store.onboardingStep)
    }

    @Test
    fun sampleCheckoutNeedsConfirmationAndConvertsInOneStep() {
        val store = withSamples()
        val milk = store.state.products.first { it.id == "demo-milk" }
        assertTrue(store.addToCart(milk, 2000))
        store.complete(PayMethod.CASH)
        // Nothing is written and the cart is untouched until the owner confirms.
        assertTrue(store.state.bills.isEmpty())
        assertEquals(DialogRoute.SampleCheckout, store.dialog)
        assertTrue("demo-milk" in store.state.demoProducts)
        store.cancelSampleCheckout()
        assertNull(store.dialog)
        assertTrue(store.state.bills.isEmpty())
        assertEquals(2000L, store.state.cart.single().qtyMilli)
        assertTrue("demo-milk" in store.state.demoProducts)

        store.complete(PayMethod.CASH)
        assertEquals(DialogRoute.SampleCheckout, store.dialog)
        store.confirmSampleCheckout()
        await(store)
        val bill = store.state.bills.single()
        assertFalse("A converted sample bill is a real bill", bill.demo)
        assertEquals(5600L, bill.totalPaise)
        assertTrue(store.state.sales.any { it.no == bill.no })
        assertFalse("demo-milk" in store.state.demoProducts)
        assertTrue("Samples not in the bill keep their badge", "demo-bread" in store.state.demoProducts)
        assertTrue(store.state.cart.isEmpty())
        assertNull(store.dialog)
    }

    /* 2 and 3. Multi-selection, Hide/Unhide/Delete and hidden barcodes */

    @Test
    fun bulkHideUnhideAndDeleteAreSafe() {
        val store = withSamples()
        assertEquals(2, store.setProductsHidden(setOf("demo-chicken", "demo-milk"), true))
        await(store)
        assertTrue(store.state.products.filter { it.id == "demo-chicken" || it.id == "demo-milk" }.all { it.archived })
        assertEquals("2 products hidden", store.snack?.msg)

        assertEquals(1, store.setProductsHidden(setOf("demo-chicken"), false))
        await(store)
        assertFalse(store.state.products.first { it.id == "demo-chicken" }.archived)
        assertTrue(store.state.products.first { it.id == "demo-milk" }.archived)
        assertEquals("Product unhidden", store.snack?.msg)

        // A product on the open bill is never deleted behind the owner's back.
        val tomato = store.state.products.first { it.id == "demo-tomato" }
        assertTrue(store.addToCart(tomato, 1000))
        assertEquals(0, store.deleteProducts(setOf("demo-tomato")))
        assertTrue(store.state.products.any { it.id == "demo-tomato" })
        store.removeLine(store.state.cart.single().id)
        assertEquals(2, store.deleteProducts(setOf("demo-tomato", "demo-bread")))
        await(store)
        assertTrue(store.state.products.none { it.id == "demo-tomato" || it.id == "demo-bread" })
        assertTrue(store.state.demoProducts.none { it == "demo-tomato" || it == "demo-bread" })
        assertEquals("2 products deleted", store.snack?.msg)
        // Hiding and deleting products never creates or drops financial records.
        assertTrue(store.state.bills.isEmpty())
        assertTrue(store.state.sales.isEmpty())
        assertEquals(Repository.FIRST_BILL, store.state.billSeq)
    }

    @Test
    fun hiddenFilterFallsBackToAllWhenLastHiddenIsUnhidden() {
        val products = listOf(
            com.snsr.urbill.model.Product("a", "Tea", 100, cats = listOf("grocery")),
            com.snsr.urbill.model.Product("b", "Old", 100, archived = true, cats = listOf("grocery"))
        )
        assertEquals(listOf("b"), ItemsFilter.visible(products, ItemsFilter.HIDDEN, "").map { it.id })
        assertEquals(listOf("a"), ItemsFilter.visible(products, ItemsFilter.ALL, "").map { it.id })
        assertEquals(listOf("a"), ItemsFilter.visible(products, "grocery", "").map { it.id })
        assertEquals("Old", ItemsFilter.visible(products, ItemsFilter.HIDDEN, "old").single().name)
        assertTrue(ItemsFilter.visible(products, ItemsFilter.HIDDEN, "tea").isEmpty())
        assertEquals(ItemsFilter.ALL, ItemsFilter.nextFilter(ItemsFilter.HIDDEN, 0, setOf("all", "grocery")))
        assertEquals(ItemsFilter.HIDDEN, ItemsFilter.nextFilter(ItemsFilter.HIDDEN, 1, setOf("all", "grocery")))
        assertEquals(ItemsFilter.ALL, ItemsFilter.nextFilter("gone", 0, setOf("all", "grocery")))
        assertEquals("search", ItemsFilter.emptyState(ItemsFilter.HIDDEN, true))
        assertEquals("hidden", ItemsFilter.emptyState(ItemsFilter.HIDDEN, false))
        assertEquals("category", ItemsFilter.emptyState("grocery", false))
        assertEquals("catalogue", ItemsFilter.emptyState(ItemsFilter.ALL, false))
    }

    @Test
    fun hiddenBarcodeIsNotAddedSilentlyAndOffersUnhide() {
        val store = withSamples()
        val milk = store.state.products.first { it.id == "demo-milk" }
        val code = milk.barcodes.first()
        assertEquals(1, store.setProductsHidden(setOf(milk.id), true))
        await(store)
        val products = store.state.products
        assertNull("A hidden product is never found by the billing lookup", findProductByBarcode(products, code))
        assertEquals(milk.id, findProductByBarcodeIncludingHidden(products, code)?.id)
        assertTrue("The scanner pauses while the hidden-product dialog is open", scanPaused(null, null, milk.id))
        assertFalse(scanPaused(null, null))

        assertEquals(1, store.setProductsHidden(setOf(milk.id), false))
        await(store)
        assertEquals(milk.id, findProductByBarcode(store.state.products, code)?.id)
        assertEquals(2800L, store.state.products.first { it.id == milk.id }.pricePaise)
    }

    /* 4 and 8. Visual sizes and Item rules */

    @Test
    fun productVisualSizesGrowAndScaleMarks() {
        assertTrue(VisualSizing.GRID_ART_DP >= 64f)
        assertTrue(VisualSizing.LIST_ART_DP >= 56f)
        assertTrue(VisualSizing.ITEMS_ART_DP > 46f)
        assertTrue(VisualSizing.PILL_ART_DP > 40f)
        assertTrue(VisualSizing.emojiFraction(false) > 0.52f)
        assertTrue(VisualSizing.emojiFraction(true) < VisualSizing.emojiFraction(false))
        assertEquals(0.50f, VisualSizing.textFraction(1))
        assertTrue(VisualSizing.textFraction(2) < VisualSizing.textFraction(1))
        assertTrue(VisualSizing.textFraction(3) < VisualSizing.textFraction(2))
        assertTrue(VisualSizing.textFraction(4) < VisualSizing.textFraction(3))
    }

    /* 6. Temporary Item sheet */

    @Test
    fun tempItemRulesHideFreshErrorsAndPickBalancedGrid() {
        assertFalse(TempItemRules.balancedGrid(299.9f, 1f))
        assertTrue(TempItemRules.balancedGrid(300f, 1f))
        assertTrue(TempItemRules.balancedGrid(320f, 1.2f))
        assertFalse("Large text falls back to a wrapping chip flow", TempItemRules.balancedGrid(320f, 1.21f))
        assertNull(TempItemRules.error("Enter the item name", touched = false, submitted = false))
        assertEquals("Enter the item name", TempItemRules.error("Enter the item name", touched = true, submitted = false))
        assertEquals("Enter the item name", TempItemRules.error("Enter the item name", touched = false, submitted = true))
        assertNull(TempItemRules.error(null, touched = true, submitted = true))
    }

    /* 7. Share URbill poster and caption */

    @Test
    fun promoShareKeepsTheOriginalPosterAndCaption() {
        assertTrue(
            "The caption starts with the WhatsApp bold title",
            PromoShare.CAPTION.startsWith("*URbill — Your Business. Your Bill.*\n\n")
        )
        assertTrue(PromoShare.CAPTION.contains("✨ *Everything your business needs:*"))
        assertTrue(PromoShare.CAPTION.contains("*100% Free. Open Source. No Subscriptions.*"))
        assertTrue(PromoShare.CAPTION.contains("https://urbill.ai.studio/"))
        assertTrue(PromoShare.CAPTION.contains("https://github.com/itzSNSR/URbill"))
        assertTrue(PromoShare.CAPTION.endsWith("Developed by SNSR."))
        val poster = PromoShare.preparePoster(context)
        assertEquals("The owner's poster is bundled unchanged", 4_240_922L, poster.length())
        assertEquals(
            "48bfa12f4ad94fc5bc4ad0d3c8c88d25a06c3e1c812c1a2cd30511b23cc4dcd1",
            sha256(poster)
        )
        // A second call reuses the same cache file without changing it.
        val again = PromoShare.preparePoster(context)
        assertEquals(poster.absolutePath, again.absolutePath)
        assertEquals(4_240_922L, again.length())

        val text = PromoShare.textSendIntent()
        assertEquals(Intent.ACTION_SEND, text.action)
        assertEquals("text/plain", text.type)
        // Text-only share and copy use the clean plain caption without WhatsApp asterisks.
        assertEquals(PromoShare.CAPTION_PLAIN, text.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals(PromoShare.TITLE, text.getStringExtra(Intent.EXTRA_SUBJECT))

        assertTrue(PromoShare.copyCaption(context))
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals(PromoShare.CAPTION_PLAIN, cm.primaryClip?.getItemAt(0)?.text?.toString())
        assertFalse(PromoShare.CAPTION_PLAIN.contains("Test Shop"))
    }

    @Test
    fun promoPosterIntentUsesScopedFileProviderGrant() {
        val poster = PromoShare.preparePoster(context)
        assumeTrue(
            "Robolectric does not parse provider meta-data; the live grant runs on a device",
            try {
                FileProvider.getUriForFile(context, "${context.packageName}.files", poster)
                true
            } catch (_: Throwable) {
                false
            }
        )
        val intent = PromoShare.posterSendIntent(context, poster)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals(PromoShare.MIME_PNG, intent.type)
        assertEquals(PromoShare.CAPTION, intent.getStringExtra(Intent.EXTRA_TEXT))
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val uri: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
        assertNotNull(uri)
        assertEquals("content", uri!!.scheme)
        assertEquals("${context.packageName}.files", uri.authority)
        assertNotNull(intent.clipData)
        assertEquals(uri, intent.clipData!!.getItemAt(0).uri)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /* 9. Region form defaults and saved overrides */

    @Test
    fun regionFormKeepsSavedOverridesAndDefaults() {
        assertFalse(RegionForm.customDialSelected("IN", null, null))
        assertFalse(RegionForm.customDialSelected("IN", null, "91"))
        assertTrue("A saved override stays an explicit custom code", RegionForm.customDialSelected("IN", null, "971"))
        assertTrue(RegionForm.customDialSelected("", "Atlantis", "999"))
        assertEquals("91", RegionForm.defaultDial("IN", "1"))
        assertEquals("44", RegionForm.defaultDial("GB", "1"))
        assertEquals("fallback", RegionForm.defaultDial("ZZ", "fallback"))
        assertEquals("91", Countries.of("IN")?.dial)
        assertFalse(RegionForm.customCurrencySelected(Currencies.INR))
        assertTrue(RegionForm.customCurrencySelected(Currency("XAA", "X$", 3, "Test")))
    }

    /* 10. First-launch tutorial origin and one-time hide tour */

    @Test
    fun firstLaunchTutorialStartsOnBillingAndReturnsToTheSeededShop() {
        val store = newStore()
        store.finishSetup("Test Shop", "1 Main Road", "+91", "", null)
        store.finishOnboarding(true)
        await(store)
        assertEquals("billing", store.tutorial)
        assertTrue(store.state.tutorialPractice)
        assertTrue(store.state.products.all { it.id.startsWith(Repository.PRACTICE) })
        store.endTutorial()
        assertNull(store.tutorial)
        assertEquals("billing", store.activeTab)
        assertTrue(store.stack.isEmpty())
        assertFalse(store.state.tutorialPractice)
        assertTrue(store.state.setupDone)
        assertEquals(4, store.state.products.size)
        assertEquals(4, store.onboardingStep)
    }

    @Test
    fun hideTourIsOfferedOnceOnFirstItemsVisit() {
        val store = withSamples()
        store.offerHideTutorial()
        assertEquals("hide", store.tutorial)
        assertTrue(store.state.tutorialPractice)
        assertTrue(store.state.hideTourOffered)
        store.endTutorial()
        assertNull(store.tutorial)
        assertEquals(4, store.state.products.size)
        assertFalse(store.state.products.any { it.archived })
        // Already offered: the Items tab never launches it a second time.
        store.offerHideTutorial()
        assertNull(store.tutorial)
        assertTrue(store.state.hideTourOffered)
    }

    /* 11. PDF on demand with captured options */

    @Test
    fun receiptActionCapturesCurrentOptionsAndTextShareNeedsNoPdf() {
        val store = withSamples()
        val milk = store.state.products.first { it.id == "demo-milk" }
        assertTrue(store.addToCart(milk, 1000))
        store.complete(PayMethod.CASH)
        store.confirmSampleCheckout()
        await(store)
        val bill = store.state.bills.single()
        val thermal = ReceiptOptions(
            template = ReceiptTemplate.THERMAL, paper = PaperSize.MM58,
            showSignature = false, signaturePaidOnly = true, showWatermark = false
        )
        val modern = ReceiptOptions(
            template = ReceiptTemplate.MODERN, paper = PaperSize.A4,
            showSignature = true, signaturePaidOnly = false, showWatermark = true
        )
        val share = SheetRoute.Share("text", bill.no, thermal, bill, requestId = 7L)
        assertEquals(thermal, share.options)
        assertEquals(bill, share.bill)
        assertEquals(7L, share.requestId)
        assertEquals(ReceiptOptions.of(store.state, bill).template, store.state.receiptTemplate)

        // Plain-text share never writes a PDF and uses the captured template and watermark.
        val receipts = File(context.filesDir, "receipts")
        receipts.deleteRecursively()
        val t = ReceiptPdf.plainText(store.state, bill, thermal)
        val m = ReceiptPdf.plainText(store.state, bill, modern)
        assertNotEquals(t, m)
        assertFalse(t.contains(BrandArt.MARK_TEXT))
        assertTrue(m.contains(BrandArt.MARK_TEXT))
        assertTrue(t.contains("TOTAL"))
        assertTrue(t.lines().any { it.startsWith("-----") })
        assertFalse("Plain text must not write a PDF", receipts.exists() && receipts.listFiles()?.isNotEmpty() == true)

        // Each explicit action gets its own output name, so changed options never overwrite a file.
        val n1 = ReceiptPdf.outputName(bill, "101")
        val n2 = ReceiptPdf.outputName(bill, "102")
        assertNotEquals(n1, n2)
        assertTrue(n1.endsWith(".pdf") && n2.endsWith(".pdf"))
        assertTrue(n1.contains("101") && n2.contains("102"))
        assertFalse(ReceiptPdf.outputName(bill, "../../x").contains(".."))
        assertEquals(ReceiptPdf.fileName(bill), ReceiptPdf.outputName(bill, null))
    }

    /* 5. Splash to intro handover */

    @Test
    fun splashStartsAtTheSettledIntroFrame() {
        assertEquals(52f / 180f, INTRO_START_PROGRESS, 0.00001f)
        assertTrue(INTRO_START_PROGRESS > 0f && INTRO_START_PROGRESS < 0.5f)
        assertNotNull(context.getDrawable(R.drawable.urbill_splash_icon))
    }
}
