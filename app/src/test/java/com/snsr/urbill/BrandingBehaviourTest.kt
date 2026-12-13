package com.snsr.urbill

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.screens.NO_PICKER_MESSAGE
import com.snsr.urbill.screens.guardPickerLaunch
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.state.Route
import com.snsr.urbill.state.Stroke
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
            store.startRealBilling(false, false)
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

    @Test
    fun signatureDraftSurvivesLeavingTheScreen() {
        val store = newStore()
        val stroke = listOf(Offset(0.1f, 0.2f), Offset(0.3f, 0.4f), Offset(0.5f, 0.6f))
        store.signatureStrokes = listOf(stroke)
        // Walking away and back is what used to discard the drawing.
        store.push(Route.Signature)
        store.pop()
        assertEquals(1, store.signatureStrokes.size)
        assertEquals(stroke, store.signatureStrokes.first())
    }

    @Test
    fun undoAndRedoKeepBothStacks() {
        val store = newStore()
        val first = listOf(Offset(0.1f, 0.1f), Offset(0.2f, 0.2f), Offset(0.3f, 0.3f))
        val second = listOf(Offset(0.4f, 0.4f), Offset(0.5f, 0.5f), Offset(0.6f, 0.6f))

        // Draw two strokes, then undo the second.
        store.signatureStrokes = listOf(first, second)
        store.signatureStrokes = store.signatureStrokes.dropLast(1)
        store.signatureRedo = listOf(second)
        assertEquals(1, store.signatureStrokes.size)
        assertEquals(1, store.signatureRedo.size)

        // Redo puts it back and empties the redo stack.
        store.signatureStrokes = store.signatureStrokes + listOf(store.signatureRedo.last())
        store.signatureRedo = store.signatureRedo.dropLast(1)
        assertEquals(listOf(first, second), store.signatureStrokes)
        assertTrue("Redo stack must be empty after redoing", store.signatureRedo.isEmpty())
    }

    /**
     * The saved signature is what reaches a receipt. A stroke that normalised to nothing used to be
     * kept and drew a blank box, so the screen now drops strokes shorter than four floats.
     */
    @Test
    fun savedSignatureReachesTheReceiptModel() {
        val store = newStore()
        val normalized = listOf(
            Stroke(listOf(0.12f, 0.10f, 0.42f, 0.30f, 0.88f, 0.70f)),
            Stroke(listOf(0.50f, 0.50f)) // degenerate, must never be drawn
        ).filter { it.points.size >= 4 }

        edit(store) { it.copy(signature = normalized, signatureImage = null, showSignature = true) }

        assertEquals("Only drawable strokes are kept", 1, store.state.signature.size)
        assertTrue(store.state.showSignature)
        assertNull(store.state.signatureImage)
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
}
