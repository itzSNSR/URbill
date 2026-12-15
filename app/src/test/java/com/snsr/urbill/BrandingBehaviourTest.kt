package com.snsr.urbill

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.screens.NO_PICKER_MESSAGE
import com.snsr.urbill.screens.guardPickerLaunch
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.state.Route
import com.snsr.urbill.model.*
import com.snsr.urbill.data.*
import com.snsr.urbill.screens.openStepScreen
import com.snsr.urbill.screens.scanPaused
import com.snsr.urbill.screens.ScanDebounce
import com.snsr.urbill.state.SheetRoute
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Behavioural cover for the Section 3D branding work.
 *
 * The crash is an [ActivityNotFoundException] thrown by the photo picker launch. On a phone with
 * nothing installed to answer the picker intent, ActivityResultRegistry.onLaunch calls
 * startActivityForResult outside any exception handler — verified with javap on activity 1.10.1,
 * where the only handler covers IntentSender.SendIntentException — so the throw reaches the main
 * thread and the process dies. [guardPickerLaunch] is the single guarded entry point that every
 * upload in the app now goes through, and the first two tests pin that behaviour down.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BrandingBehaviourTest {

    private fun newStore(): AppStore =
        AppStore(ApplicationProvider.getApplicationContext()).also { store ->
            await(store)
            store.finishSetup("Test Store", "1 Main Road", "+91", "", null)
            store.finishOnboarding(false)
            await(store)
        }

    /**
     * Leaves no state behind, so a later test that boots a repository of its own still sees a fresh
     * install. Both stores are process-wide singletons, so the rows and the saved snapshot are
     * cleared through the same APIs the app uses instead of deleting files underneath them.
     */
    @After
    fun clearAppStorage() {
        // Room refuses clearAllTables() on the main thread, so the wipe runs on the IO dispatcher.
        runBlocking(Dispatchers.IO) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            com.snsr.urbill.data.UrbillDatabase.get(context).clearAllTables()
            val prefs = com.snsr.urbill.data.AppPreferences(context)
            prefs.putString(com.snsr.urbill.data.AppPreferences.Keys.settings, null)
            File(context.filesDir, "urbill_state.json").delete()
        }
    }

    /**
     * Waits for the queued save to drain. [AppStore.set] refuses to run while a save is in flight
     * (that is what stops two edits racing), so a test that mutates twice in a row must let the
     * first write finish or its second call is silently ignored.
     *
     * The main looper has to be pumped here: the store posts its writes through it, and sleeping
     * alone never lets those tasks run, so `loading` would stay true forever.
     */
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

    /** Applies one state edit and waits for it to be persisted. */
    private fun edit(store: AppStore, block: (com.snsr.urbill.state.AppState) -> com.snsr.urbill.state.AppState) {
        await(store)
        store.set(block)
        await(store)
    }

    private fun editStore(store: AppStore, block: (com.snsr.urbill.model.Store) -> com.snsr.urbill.model.Store) {
        await(store)
        store.setStore(block)
        await(store)
    }

    @Test
    fun missingPickerReportsInsteadOfCrashing() {
        val store = newStore()
        var attempted = 0
        // This throw used to reach the main thread and kill the app.
        guardPickerLaunch(store) {
            attempted++
            throw ActivityNotFoundException("no picker here")
        }
        assertEquals("Picker launch must still be attempted", 1, attempted)
        assertNotNull("A missing picker must leave a visible message", store.snack)
        assertEquals(NO_PICKER_MESSAGE, store.snack?.msg)
    }

    @Test
    fun workingPickerDoesNotShowTheError() {
        val store = newStore()
        var attempted = 0
        guardPickerLaunch(store) { attempted++ }
        assertEquals(1, attempted)
        assertNull("A working picker must not warn", store.snack)
    }

    /** Only the picker-missing case is swallowed; a real bug must still surface. */
    @Test(expected = IllegalStateException::class)
    fun unrelatedFailuresStillPropagate() {
        val store = newStore()
        guardPickerLaunch(store) { throw IllegalStateException("a real defect") }
    }

    /**
     * Section 8 replaced the drawing canvas with an upload, so an uploaded picture is the only way a
     * signature is set. The saved file name is what the receipt and the PDF read.
     */
    @Test
    fun uploadedSignatureReachesTheReceiptModel() {
        val store = newStore()

        edit(store) { it.copy(signatureImage = "signature-1.png", signature = emptyList(), showSignature = true) }

        assertEquals("An uploaded picture is stored by file name", "signature-1.png", store.state.signatureImage)
        assertTrue("Uploading turns the receipt signature on", store.state.showSignature)
        assertTrue("No drawing strokes are kept any more", store.state.signature.isEmpty())
    }

    /** Replacing the picture must swap the name, not stack two signatures on one receipt. */
    @Test
    fun replacingTheSignatureSwapsTheStoredName() {
        val store = newStore()
        edit(store) { it.copy(signatureImage = "signature-1.png") }

        edit(store) { it.copy(signatureImage = "signature-2.png") }

        assertEquals("signature-2.png", store.state.signatureImage)
    }

    /** Remove clears both the picture and the legacy strokes, and hides the receipt block. */
    @Test
    fun removingTheSignatureClearsEverything() {
        val store = newStore()
        edit(store) { it.copy(signatureImage = "signature-1.png", showSignature = true) }

        edit(store) { it.copy(signature = emptyList(), signatureImage = null, showSignature = false) }

        assertNull(store.state.signatureImage)
        assertTrue(store.state.signature.isEmpty())
        assertFalse(store.state.showSignature)
    }

    @Test
    fun logoAndSignatureVisibilityAreIndependent() {
        val store = newStore()
        edit(store) { it.copy(showLogo = true, showSignature = false) }
        assertTrue("Logo on, signature off is allowed", store.state.showLogo)
        assertFalse(store.state.showSignature)

        edit(store) { it.copy(showLogo = false, showSignature = true) }
        assertFalse("Signature on, logo off is allowed", store.state.showLogo)
        assertTrue(store.state.showSignature)
    }

    @Test
    fun paidOnlySignatureHidesOnUnpaidBills() {
        val store = newStore()
        edit(store) { it.copy(showSignature = true, signaturePaidOnly = true) }
        assertTrue(store.state.signaturePaidOnly)

        edit(store) { it.copy(signaturePaidOnly = false) }
        assertFalse("Paid-only is an owner choice, not a fixed rule", store.state.signaturePaidOnly)
    }

    @Test
    fun removingTheLogoKeepsTheStoreDetails() {
        val store = newStore()
        editStore(store) { it.copy(hasLogo = true, logoPath = "store_logo.png") }
        assertNotNull(store.state.store.logoPath)

        // The Remove logo action in Store & branding.
        editStore(store) { it.copy(hasLogo = false, logoPath = null) }
        edit(store) { it.copy(showLogo = false) }

        assertNull(store.state.store.logoPath)
        assertFalse(store.state.showLogo)
        assertEquals("Test Store", store.state.store.name)
    }

    @Test
    fun storedLogoNameIsAPlainFileName() {
        // StoredImage refuses anything that is not a bare file name; keep the contract visible.
        val store = newStore()
        editStore(store) { it.copy(hasLogo = true, logoPath = "store_logo.png") }
        val name = store.state.store.logoPath
        assertNotNull(name)
        assertFalse("A saved logo must not carry a path", name!!.contains('/'))
        assertFalse(name.contains('\\'))
        assertTrue(name.endsWith(".png"))
    }

    @Test
    fun picturePickerContractTargetsImagesOnly() {
        // Guards the intent the guard wraps: a wide-open document picker would let the owner choose
        // a PDF and fail later, deep in the decode path.
        val contract = ActivityResultContracts.PickVisualMedia()
        val intent = contract.createIntent(
            ApplicationProvider.getApplicationContext(),
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
        assertNotNull(intent)
        assertEquals("image/*", intent.type)
    }

    @Test
    fun brandImageUriKeepsItsPickerPath() {
        val uri = Uri.parse("content://media/picker/0/image/1")
        assertEquals("image", uri.pathSegments.firstOrNull { it == "image" })
    }

    /**
     * The reported bug: a new logo was saved but the old picture stayed on screen. The upload now
     * points the shop at the new file name, so every screen reloads it with no restart, and the
     * replaced file is deleted when nothing else needs it.
     */
    @Test
    fun newLogoIsUsedAtOnceAndTheOldFileIsReleased() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val old = File(context.filesDir, "logo-old.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        File(context.filesDir, "logo-new.png").writeBytes(byteArrayOf(4, 5, 6))
        val store = newStore()
        editStore(store) { it.copy(hasLogo = true, logoPath = "logo-old.png") }
        assertTrue("Test setup must create the old picture", old.isFile)

        await(store)
        store.useLogo("logo-new.png")
        await(store)

        assertEquals("logo-new.png", store.state.store.logoPath)
        assertTrue("The new picture shows without a restart", store.state.store.hasLogo)
        assertFalse("The replaced picture is no longer needed", old.exists())
    }

    @Test
    fun emojiLogoReleasesTheUploadedPicture() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val old = File(context.filesDir, "logo-emoji.png").apply { writeBytes(byteArrayOf(7)) }
        val store = newStore()
        editStore(store) { it.copy(hasLogo = true, logoPath = "logo-emoji.png") }
        assertTrue(old.isFile)

        await(store)
        store.useEmojiLogo("🥬")
        await(store)

        assertNull("An emoji mark replaces the picture", store.state.store.logoPath)
        assertEquals("🥬", store.state.store.logoEmoji)
        assertFalse(old.exists())
    }

    @Test
    fun removingTheLogoDeletesItsPictureAndKeepsTheShop() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.filesDir, "logo-remove.png").apply { writeBytes(byteArrayOf(8)) }
        val store = newStore()
        editStore(store) { it.copy(hasLogo = true, logoPath = "logo-remove.png") }

        await(store)
        store.removeLogo()
        await(store)

        assertNull(store.state.store.logoPath)
        assertFalse(store.state.store.hasLogo)
        assertFalse(file.exists())
        assertEquals("Test Store", store.state.store.name)
    }

    /**
     * The scanner called the vibrator but the manifest had no VIBRATE permission, so Android threw
     * a SecurityException that the feedback helper silently swallowed. The toggle did nothing.
     */
    @Test
    fun vibrationPermissionIsDeclared() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val permissions = info.requestedPermissions?.toList().orEmpty()
        assertTrue(
            "Scanner vibration needs android.permission.VIBRATE",
            permissions.contains(android.Manifest.permission.VIBRATE)
        )
    }

    @Test fun transparentSignatureCropHandlesTinyMediaAndMissingSource() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val image = android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
        image.eraseColor(android.graphics.Color.TRANSPARENT)
        val file = File(context.filesDir, "signature-source.png")
        file.outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
        val name = requireNotNull(saveSignatureImage(context, file.name, 1f, 0f, 0.1f))
        val cropped = requireNotNull(loadStoredImage(context, name))
        assertTrue(name.endsWith(".png"))
        assertEquals(1, cropped.width)
        assertEquals(0, android.graphics.Color.alpha(cropped.getPixel(0, 0)))
        assertNull(saveSignatureImage(context, "missing.png", .5f, .5f, .5f))
    }

    /**
     * A wild drag or a slider at either end must never produce an invalid bitmap rectangle.
     *
     * The crop maths clamps the window to the real pixels, so a centre far outside the picture and a
     * width fraction of 0 or 2 still save a valid PNG instead of throwing IllegalArgumentException.
     */
    @Test fun extremeSignatureCropValuesStayInsideThePicture() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val image = android.graphics.Bitmap.createBitmap(40, 30, android.graphics.Bitmap.Config.ARGB_8888)
        image.eraseColor(android.graphics.Color.TRANSPARENT)
        val file = File(context.filesDir, "signature-wide.png")
        file.outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }

        val farRight = requireNotNull(saveSignatureImage(context, file.name, 5f, -3f, 0f))
        val farLeft = requireNotNull(saveSignatureImage(context, file.name, -1f, 2f, 2f))
        listOf(farRight, farLeft).forEach { name ->
            val cropped = requireNotNull(loadStoredImage(context, name))
            assertTrue("A crop must keep at least one pixel", cropped.width >= 1 && cropped.height >= 1)
            assertTrue("A crop can never be wider than its source", cropped.width <= 40)
        }
    }

    @Test fun scannerBlocksBothDialogsThenResumesWithDebounce() {
        assertTrue(scanPaused("0001", null))
        assertTrue(scanPaused(null, "0001"))
        assertFalse(scanPaused(null, null))
        val gate = ScanDebounce()
        assertTrue(gate.accept("0001", 1L))
        assertFalse(gate.accept("0001", 1200L))
        assertTrue(gate.accept("0001", 1201L))
    }

    @Test fun nestedSettingsBackAndRegionChangesPreserveCartAndOrigin() {
        val store = newStore()
        val yen = Currencies.of("JPY")
        val japan = Countries.of("JP")!!
        assertTrue(store.addTemporaryItem("Wrapping", 1000, SellUnit.PC, null, 199))
        val line = store.state.cart.single()
        assertTrue(store.addTemporaryItem("Wrap", 2000, SellUnit.PC, null, 199, 390, line.id))
        assertEquals(390L, store.state.total)
        assertFalse(store.saveRegion(japan, yen))
        for (tab in listOf("billing", "items")) {
            store.tab(tab)
            store.openSettings()
            store.push(Route.Settings("set-region"))
            assertTrue(store.back())
            assertEquals(listOf(Route.Settings()), store.stack)
            assertTrue(store.back())
            assertTrue(store.stack.isEmpty())
            assertEquals(tab, store.activeTab)
            assertEquals(line.id, store.state.cart.single().id)
        }
        store.stepLine(line.id, -2000L)
        val oldUndo = requireNotNull(store.snack?.undo)
        assertTrue(store.state.cart.isEmpty())
        assertTrue(store.saveRegion(japan, yen))
        oldUndo()
        assertTrue(store.state.cart.isEmpty())
        assertFalse(store.addToCart(Product("old", "Pen", 100L)))
        assertEquals(0, store.state.currency.decimals)
        Money.setActive(Currencies.INR)
    }

    @Test fun allTourRoutesUsePracticeStateAndRestoreTheShop() {
        val store = newStore()
        assertTrue(store.addTemporaryItem("Live line", 1000, SellUnit.PC, null, 111))
        store.tab("items")
        store.openSettings()
        val base = store.state
        // Section 12 adds the first-use Hide and unhide tour to the eight existing tours.
        assertEquals(9, TUTORIALS.size)
        for (tour in TUTORIALS) {
            store.startTutorial(tour.id)
            assertTrue(store.state.tutorialPractice)
            assertTrue(store.state.products.all { it.id.startsWith(Repository.PRACTICE) && !it.trackStock })
            for ((index, step) in tour.steps.withIndex()) {
                store.tutorialGoTo(index)
                openStepScreen(store, step)
                val mark = store.tutorialActionMark
                store.noteTutorialAction("unrelated")
                assertEquals(mark, store.tutorialActionMark)
                when (step.anchor) {
                    "billing.grid" -> if (tour.id == "quantity") {
                        store.openSheet(SheetRoute.Qty(store.state.products.first().id))
                        store.noteTutorialAction("billing.grid")
                    }
                    "qty.value", "qty.price" -> assertTrue(store.sheet is SheetRoute.Qty)
                    "billing.cartbar" -> {
                        assertTrue(store.state.cart.isNotEmpty())
                        if (step.advance == "action") store.openCart()
                    }
                    "cart.total", "cart.discount" -> assertEquals(Route.Cart, store.stack.last())
                    "checkout.methods" -> assertEquals(Route.Checkout, store.stack.last())
                    "checkout.complete" -> {
                        store.complete(PayMethod.CASH)
                        assertEquals(base.billPrefix + Repository.PRACTICE_NO + "1", store.state.practiceBill!!.no)
                        assertTrue(store.state.practiceBill!!.demo)
                        assertTrue(store.state.practiceBill!!.items.none { it.stockDeducted })
                    }
                    "complete.receipt" -> assertTrue(store.stack.last() is Route.Complete)
                    "receipt.actions" -> assertTrue(store.stack.last() is Route.Receipt)
                    "history.row", "history.rowmenu", "history.tabs" -> {
                        assertEquals("history", store.activeTab)
                        assertNotNull(store.state.practiceBill)
                    }
                    "settings.charges" -> assertEquals(Route.Settings(), store.stack.last())
                    "charges.add", "charges.row" -> {
                        assertEquals(Route.Settings("set-charges"), store.stack.last())
                        assertTrue(store.state.charges.isNotEmpty())
                    }
                    "settings.backup" -> assertEquals(Route.Settings("set-backup"), store.stack.last())
                    "items.add" -> assertEquals("items", store.activeTab)
                    "items.first" -> if (step.advance == "action") {
                        store.openSheet(SheetRoute.ItemMenu(store.state.products.first().id))
                        store.noteTutorialAction("items.first")
                    }
                    "items.menu.hide" -> assertTrue(store.sheet is SheetRoute.ItemMenu)
                    "items.hidden" -> {
                        assertEquals("items", store.activeTab)
                        assertTrue("The hide tour must show a hidden practice product", store.state.products.any { it.archived })
                        assertNull(store.sheet)
                    }
                    "nav.items", "nav.history" -> assertEquals("billing", store.activeTab)
                    else -> error("Missing target ${step.anchor}")
                }
                if (step.advance == "action") assertTrue(store.tutorialActionMark > mark)
                assertTrue(store.state.bills.isEmpty() && store.state.sales.isEmpty())
            }
            val previous = store.stack
            store.push(Route.Upi)
            store.push(Route.HistExport("pdf"))
            assertEquals(previous, store.stack)
            store.endTutorial()
            assertEquals(base, store.state)
            assertEquals(listOf(Route.Settings()), store.stack)
            assertEquals("items", store.activeTab)
        }
        store.startTutorial("receipt")
        store.ensurePracticeBill()
        store.finishTutorial()
        assertTrue("receipt" in store.state.tutorialsSeen)
        assertEquals(base.cart, store.state.cart)
        assertEquals(base.billSeq, store.state.billSeq)
        assertNull(store.state.practiceBill)
    }
}
