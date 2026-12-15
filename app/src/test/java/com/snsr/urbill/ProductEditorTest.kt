package com.snsr.urbill

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.data.*
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.net.HttpURLConnection
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal fun testPicture(app: Application, width: Int = 640, height: Int = 320): File {
    val file = File.createTempFile("original", ".jpg", app.cacheDir)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(Color.RED)
    file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
    bitmap.recycle()
    return file
}

internal fun freshShop(app: Application): AppStore {
    runBlocking(Dispatchers.IO) {
        UrbillDatabase.get(app).clearAllTables()
        AppPreferences(app).putString(AppPreferences.Keys.settings, null)
    }
    val store = AppStore(app)
    settle { !store.loading }
    store.finishSetup("Test", "Test", "+91", "", null)
    store.finishOnboarding(false)
    settle { !store.saving }
    assertNull(store.storageError)
    return store
}

internal fun settle(ready: () -> Boolean) {
    val deadline = System.nanoTime() + 20_000_000_000L
    while (!ready() && System.nanoTime() < deadline) {
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(8)
    }
    assertTrue("Asynchronous operation timed out", ready())
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProductEditorTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var store: AppStore

    @Before fun start() { store = freshShop(app) }

    private fun open(id: String? = null): ProductEditorSession {
        store.push(Route.Editor(id))
        return requireNotNull(store.editor)
    }
    private fun pick(session: ProductEditorSession, file: File = testPicture(app)): ProductCrop {
        store.pickProductPhoto(session, Uri.fromFile(file))
        settle { !session.picking }
        assertEquals(Route.Crop, store.stack.last())
        return requireNotNull(session.crop)
    }
    private fun done(session: ProductEditorSession): File {
        val crop = requireNotNull(session.crop)
        store.finishProductCrop(session, crop)
        store.finishProductCrop(session, crop)
        settle { !crop.busy }
        assertSame(session.route, store.stack.last())
        assertSame(session, store.editor)
        assertEquals("photo", session.markMode)
        assertTrue(session.markChosen)
        assertTrue(Color.red(requireNotNull(session.preview).getPixel(10, 10)) > 220)
        return File(app.filesDir, requireNotNull(session.photo)).also { assertTrue(it.isFile) }
    }
    private fun save(session: ProductEditorSession): Product {
        store.saveEditor(session)
        store.saveEditor(session)
        settle { !store.saving }
        assertNull(store.storageError)
        assertNull(store.editor)
        return store.state.products.single { it.id == session.draft.id }
    }
    private fun added(): Product {
        val form = open()
        form.rename("Test item")
        form.price = "12"
        pick(form)
        done(form)
        return save(form)
    }

    @Test fun addRawFieldsScannerGalleryCropCommitColdReloadAndBackup() {
        val form = open()
        val id = form.draft.id
        with(form) {
            rename("Tea")
            price = "012."
            mrp = "020.00"
            cost = "7.5"
            customUnit = "pouch"
            patch { it.copy(unit = SellUnit.CUSTOM, cats = listOf("tea"), color = "#ABCDEF") }
            hex = "#ABCDEF"
            advancedColor = true
            rules = listOf(PriceRule(2000, 2000))
            newRulePrice = "9."
            newRuleQty = "02"
            special = true
            trackStock = true
            stockStr = "-2.50"
            lowStr = "01.5"
            barcodeInput = "0099"
            emojiQuery = "moon"
            imageQuery = "Tea"
            markMode = "photo"
        }
        store.openScanner("assign")
        val scanner = store.stack.last() as Route.Scanner
        assertTrue(store.acceptBarcode(form, scanner, "000123"))
        assertFalse(store.acceptBarcode(form, scanner, "late"))
        store.push(Route.Gallery)
        val original = testPicture(app, 3200, 1800)
        val crop = pick(form, original)
        assertTrue(requireNotNull(loadStoredImage(app, crop.source, 1600)).width <= 1600)
        crop.rotation = 45f
        crop.zoom = 1.5f
        crop.offX = .25f
        crop.offY = -.15f
        val image = done(form)
        assertTrue(original.exists())
        assertFalse(File(app.filesDir, crop.source).exists())
        assertEquals(id, form.draft.id)
        assertTrue(form.isNew)
        assertEquals("Tea", form.name)
        assertEquals(listOf("012.", "020.00", "7.5", "-2.50", "01.5", "9.", "02", "0099", "moon", "Tea"),
            listOf(form.price, form.mrp, form.cost, form.stockStr, form.lowStr, form.newRulePrice,
                form.newRuleQty, form.barcodeInput, form.emojiQuery, form.imageQuery))
        assertEquals("Custom", form.group)
        assertTrue(form.advancedColor)
        assertEquals("#ABCDEF", form.hex)
        assertFalse(store.state.products.any { it.id == id })
        assertFalse(runBlocking { store.exportPayload() }.products.any { it.id == id })
        form.price = "012.00"
        form.rename("Chicken")
        val saved = save(form)
        assertEquals(Product(id, "Chicken", 1200, SellUnit.CUSTOM, "pouch", Visual("image", image.name),
            "#ABCDEF", listOf("tea"), 2000, 750, listOf(PriceRule(2000, 2000)), true,
            listOf("000123"), trackStock = true, stockMilli = -2500, lowStockMilli = 1500), saved)
        store = AppStore(app)
        settle { !store.loading }
        assertEquals(saved, open(id).draft)
        assertNotNull(loadStoredImage(app, saved.visual.value))
        val payload = runBlocking { store.exportPayload() }
        val archive = BackupCodec.decode(BackupCodec.encode(payload, BackupFiles.collect(app, payload), 12, "1.5.1"))
        assertArrayEquals(image.readBytes(), archive.media[image.name])
    }

    @Test fun editCancelRecropReplaceAndRemoveKeepOriginalUntilCommit() {
        val saved = added()
        val original = File(app.filesDir, saved.visual.value)
        val bytes = original.readBytes()
        val form = open(saved.id)
        form.rename("Changed")
        val abandoned = File(app.filesDir, pick(form, testPicture(app, 160, 500)).source)
        store.back()
        assertFalse(abandoned.exists())
        assertEquals(saved.visual.value, form.photo)
        store.openProductCrop(form, saved.visual.value)
        val first = done(form)
        store.openProductCrop(form, first.name)
        val second = done(form)
        assertFalse(first.exists())
        assertArrayEquals(bytes, original.readBytes())
        assertEquals("Changed", form.name)
        store.back()
        settle { !second.exists() }
        val again = open(saved.id)
        assertEquals(saved, again.draft)
        pick(again)
        val replacement = done(again)
        val committed = save(again)
        assertEquals(replacement.name, committed.visual.value)
        assertFalse(original.exists())
        val removal = open(saved.id)
        removal.chooseMark(Visual("none", ""))
        assertTrue(replacement.isFile)
        save(removal)
        assertFalse(replacement.exists())
    }

    @Test fun anotherProductAndHistoricalSaleRetainTheSameFileAndBackup() {
        val p = added()
        val photo = File(app.filesDir, p.visual.value)
        assertTrue(store.saveProduct(p.copy(id = "copy")))
        val form = open(p.id)
        pick(form)
        done(form)
        save(form)
        assertTrue(photo.isFile)
        val copy = store.state.products.single { it.id == "copy" }
        assertTrue(store.addToCart(copy))
        store.complete(PayMethod.CASH)
        settle { !store.saving }
        assertNull(store.storageError)
        store.tab("items")
        val edit = open(copy.id)
        edit.chooseMark(Visual("emoji", "🍵"))
        save(edit)
        assertTrue(photo.isFile)
        val payload = runBlocking { store.exportPayload() }
        assertEquals(photo.name, payload.bills.single().items.single().visual.value)
        assertArrayEquals(photo.readBytes(), BackupFiles.collect(app, payload)[photo.name])
    }

    @Test fun failedReadsInvalidFormAndFailedRoomTransactionKeepOriginal() {
        val p = added()
        val file = File(app.filesDir, p.visual.value)
        val form = open(p.id)
        val broken = File.createTempFile("bad", ".jpg", app.cacheDir).also { it.writeText("bad") }
        store.pickProductPhoto(form, Uri.fromFile(broken))
        settle { !form.picking }
        assertNull(form.crop)
        val crop = pick(form)
        File(app.filesDir, crop.source).delete()
        store.finishProductCrop(form, crop)
        settle { !crop.busy }
        assertSame(crop, form.crop)
        assertEquals(p.visual.value, form.photo)
        store.pop()
        pick(form)
        done(form)
        form.price = ""
        store.saveEditor(form)
        assertSame(form, store.editor)
        assertTrue(file.exists())
        form.price = "20"
        // Force a revision conflict in the actual Room transaction.
        val other = AppStore(app)
        settle { !other.loading }
        val previous = store
        store = other
        val concurrent = open(p.id)
        concurrent.rename("Concurrent")
        save(concurrent)
        store = previous
        store.saveEditor(form)
        settle { !store.saving }
        assertNotNull(store.storageError)
        assertTrue(file.exists())
        assertEquals(p.visual, runBlocking { store.exportPayload() }.products.single { it.id == p.id }.visual)
    }

    @Test fun delayedDownloadDismissedSheetAndOldBarcodeCannotTouchNextVisit() {
        val form = open()
        store.openScanner("assign")
        val scanner = store.stack.last() as Route.Scanner
        store.back()
        store.openSheet(SheetRoute.ImageUrl(form.draft.id))
        val gate = CountDownLatch(1)
        val file = File(app.filesDir, form.filePrefix + "late.jpg").also { testPicture(app).copyTo(it) }
        store.requestImage(form) {
            gate.await(8, TimeUnit.SECONDS)
            RemoteImage.Saved(file.name)
        }
        store.closeSheet()
        gate.countDown()
        settle { !file.exists() }
        assertNull(form.photo)
        pick(form)
        val oldCrop = requireNotNull(form.crop)
        store.finishProductCrop(form, oldCrop)
        store.back()
        store.back()
        val next = open()
        settle { !oldCrop.busy }
        assertFalse(store.acceptBarcode(form, scanner, "stale"))
        store.pickProductPhoto(form, Uri.fromFile(testPicture(app)))
        assertNull(next.photo)
        assertTrue(next.draft.barcodes.isEmpty())
        assertSame(next.route, store.stack.last())
    }

    @Test fun httpsFixtureUsesRealDownloaderAndGalleryReuseNeverDeletesBorrowedFile() {
        val form = open()
        val source = testPicture(app, 300, 300)
        form.imageUrl = "https://example.test/image.jpg"
        store.openSheet(SheetRoute.ImageUrl(form.draft.id))
        store.requestImage(form) {
            fetchImageToStorage(app, form.imageUrl, form.filePrefix) { url ->
                object : HttpURLConnection(url) {
                    override fun getResponseCode() = 200
                    override fun getContentType() = "image/jpeg"
                    override fun getContentLengthLong() = source.length()
                    override fun getInputStream() = source.inputStream()
                    override fun connect() {}
                    override fun disconnect() {}
                    override fun usingProxy() = false
                }
            }
        }
        settle { !form.picking }
        assertNull(store.sheet)
        done(form)
        form.rename("URL")
        form.price = "1"
        val p = save(form)
        val other = open()
        store.push(Route.Gallery)
        store.openProductCrop(other, p.visual.value)
        done(other)
        store.back()
        assertNotNull(loadStoredImage(app, p.visual.value))
        assertTrue(imageUrlProblem("http://example.test") != null)
    }

    @Test fun modeChangesDoNotOverwriteSelectedMarksOrManualChoice() {
        val form = open()
        form.rename("Chicken")
        assertEquals("emoji", form.draft.visual.kind)
        form.chooseMark(Visual("text", "AB"))
        form.markMode = "photo"
        form.rename("Moon")
        assertEquals(Visual("text", "AB"), form.draft.visual)
        form.chooseMark(Visual("emoji", "🌕"))
        form.markMode = "text"
        form.price = "35"
        assertEquals(Visual("emoji", "🌕"), save(form).visual)
    }

    @Test fun activityRecreationRetainsViewModelFormAndLiveCrop() {
        val activity = org.robolectric.Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup()
        fun retained() = androidx.lifecycle.ViewModelProvider(activity.get())[AppStore::class.java]
        store = retained()
        settle { !store.loading }
        val form = open()
        form.rename("Partial")
        form.price = "01."
        val crop = pick(form)
        crop.rotation = 32f
        activity.recreate()
        assertSame(store, retained())
        assertSame(form, retained().editor)
        assertEquals("01.", form.price)
        assertSame(crop, form.crop)
        assertEquals(32f, crop.rotation, 0f)
        done(form)
        store.back()
        activity.pause().stop().destroy()
    }

    @Test fun nativePixelsFollowPanRotationAndZoomAndCoverCorners() {
        val bitmap = Bitmap.createBitmap(600, 300, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.RED)
        android.graphics.Canvas(bitmap).drawRect(300f, 0f, 600f, 300f,
            android.graphics.Paint().apply { color = Color.BLUE })
        val source = File(app.filesDir, "img-stripes.jpg")
        source.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 98, it)) }
        bitmap.recycle()
        fun render(angle: Float, pan: Float, zoom: Float): Bitmap {
            val name = requireNotNull(saveSquareCrop(app, source.name, angle, zoom, pan, 0f, 1f))
            return requireNotNull(loadStoredImage(app, name))
        }
        val turn = render(90f, 0f, 1f)
        assertTrue(Color.red(turn.getPixel(150, 30)) > 220)
        assertTrue(Color.blue(turn.getPixel(150, 270)) > 220)
        val left = render(0f, 1f, 2f)
        assertEquals(150, left.width)
        assertTrue(Color.red(left.getPixel(120, 75)) > 220)
        val diagonal = render(45f, 5f, 1f)
        for (x in listOf(3, 296)) for (y in listOf(3, 296)) {
            val pixel = diagonal.getPixel(x, y)
            assertTrue("Empty corner at $x $y", maxOf(Color.red(pixel), Color.blue(pixel)) > 180)
        }
    }
}
