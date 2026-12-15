package com.snsr.urbill

import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Exercise the real Compose route host. Only the external photo picker is substituted. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h760dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorScreenTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    private fun tap(label: String) {
        ui.onNodeWithText(label).performScrollTo().performClick()
        ui.waitForIdle()
    }

    private fun evidence(name: String) {
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val dir = File("build/reports/editor").apply { mkdirs() }
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }

    @Test fun pickerDoneRecomposesTheSameFormAndShowsSavedImageAcrossTheCatalogue() {
        val app = ui.activity.application
        val store = freshShop(app)
        val image = testPicture(app, 480, 720)
        var pickerLaunched = false
        val registry = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>,
                                             input: I, options: androidx.core.app.ActivityOptionsCompat?) {
                    check(contract is ActivityResultContracts.PickVisualMedia)
                    pickerLaunched = true
                    check(dispatchResult(requestCode, Uri.fromFile(image)))
                }
            }
        }
        store.set { it.copy(hideTourOffered = true) }
        store.push(Route.Editor())
        val session = requireNotNull(store.editor)
        val restoration = StateRestorationTester(ui)
        restoration.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registry) {
                UrbillTheme(ThemeMode.LIGHT, Accent.GREEN) { MainHost(store) }
            }
        }
        ui.onAllNodes(hasSetTextAction())[0].performTextReplacement("Red pot")
        ui.onAllNodes(hasSetTextAction())[1].performTextReplacement("012.50")
        tap("Photo")
        ui.onNodeWithText("Add a picture of your product").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Remove photo").assertDoesNotExist()
        ui.onNodeWithText("Pick photo").performScrollTo().assertHeightIsAtLeast(48.dp)
        evidence("01-empty")
        tap("Pick photo")
        assertTrue("External picker was never launched", pickerLaunched)
        settle { !session.picking }
        assertNotNull("Picker did not return to crop: ${store.snack?.msg} / ${store.stack}", session.crop)
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Done") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        val crop = requireNotNull(session.crop)
        ui.onNodeWithContentDescription("Rotate left").performScrollTo().assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp).performClick()
        ui.runOnIdle { assertEquals(270f, crop.rotation, 0f) }
        restoration.emulateSavedInstanceStateRestore()
        ui.runOnIdle {
            assertSame(crop, session.crop)
            assertEquals(270f, crop.rotation, 0f)
            assertTrue(File(app.filesDir, crop.source).isFile)
        }
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Done") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription("Rotate right").performScrollTo().performClick()
        ui.onNodeWithContentDescription("Reset").performClick()
        ui.runOnIdle { assertEquals(0f, crop.rotation, 0f) }
        evidence("02-crop")
        ui.onNodeWithText("Done").performClick()
        ui.waitForIdle()
        settle { !crop.busy }
        assertNotNull("Missing crop preview", session.preview)
        ui.waitForIdle()
        ui.runOnIdle {
            assertSame(session, store.editor)
            assertEquals("Red pot", session.name)
            assertEquals("012.50", session.price)
            assertTrue(session.scroll.value > 0)
        }
        ui.onNodeWithText("Remove photo").performScrollTo().assertIsDisplayed()
        ui.onAllNodesWithContentDescription("Product photo").onLast().assertIsDisplayed()
        evidence("03-preview")
        restoration.emulateSavedInstanceStateRestore()
        ui.onNodeWithText("012.50").assertExists()
        ui.onNodeWithText("Save product").performClick()
        ui.waitForIdle()
        settle { !store.saving }
        assertNull(store.storageError)
        assertNull(store.editor)
        fun expectPicture() {
            ui.waitUntil(15_000) {
                ui.onAllNodesWithContentDescription("Product photo", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            ui.onAllNodesWithContentDescription("Product photo", useUnmergedTree = true).onFirst().assertIsDisplayed()
        }
        expectPicture()
        evidence("05-grid")
        ui.runOnIdle { store.set { it.copy(layout = "list") } }
        expectPicture()
        evidence("06-list")
        ui.runOnIdle { store.tab("items") }
        expectPicture()
        evidence("07-items")
        ui.runOnIdle { store.push(Route.Editor(session.draft.id)) }
        ui.onNodeWithText("Replace photo").performScrollTo().assertIsDisplayed()
        tap("Crop")
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Done") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Done").performClick()
        ui.waitForIdle()
        settle { store.editor?.crop == null }
        ui.onNodeWithText("Save changes").performClick()
        ui.waitForIdle()
        settle { !store.saving }
        assertNull(store.storageError)
        assertNull(store.editor)
        expectPicture()
    }

    @Test fun narrowLargeTypeSelectorAllThemesAndAccents() {
        val store = freshShop(ui.activity.application)
        store.push(Route.Editor())
        val form = requireNotNull(store.editor)
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var accent by mutableStateOf(Accent.GREEN)
        form.markMode = "photo"
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.4f)) {
                UrbillTheme(mode, accent) { Box(Modifier.width(320.dp)) { MainHost(store) } }
            }
        }
        for (theme in ThemeMode.values()) for (color in Accent.values()) {
            ui.runOnIdle { mode = theme; accent = color }
            ui.onNodeWithText("Photo").performScrollTo().assertIsSelected().assertHeightIsAtLeast(48.dp)
            ui.onNodeWithText("Pick photo").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            if (color == Accent.GREEN) evidence("04-narrow-$theme")
        }
        tap("Emoji")
        ui.onNodeWithText("Emoji mark").assertExists()
        tap("Text")
        ui.onNodeWithText("Text").assertIsSelected()
        tap("Photo")
        ui.onNodeWithText("Add a picture of your product").assertExists()
    }

    @Test fun renderedActionsAcrossTabsSheetsDialogSettingsAndReceipt() {
        val store = freshShop(ui.activity.application)
        store.set { it.copy(hideTourOffered = true) }
        store.push(Route.Editor())
        val form = requireNotNull(store.editor)
        form.rename("Blue mug")
        form.price = "49"
        form.markMode = "photo"
        store.saveEditor(form)
        settle { !store.saving }
        val product = store.state.products.single { it.id == form.draft.id }
        assertTrue(store.addToCart(product))
        store.complete(com.snsr.urbill.model.PayMethod.CASH)
        settle { !store.saving }
        store.tab("history")
        ui.setContent {
            UrbillTheme(ThemeMode.LIGHT, Accent.GREEN) {
                MainHost(store)
                com.snsr.urbill.screens.SheetAndDialogHost(store)
            }
        }
        evidence("08-history")
        ui.runOnIdle { store.openSheet(SheetRoute.HistFilter) }
        ui.onNodeWithText("Reset").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        ui.onNodeWithText("Apply").assertIsDisplayed().performClick()
        ui.runOnIdle { store.push(Route.Receipt(store.state.bills.single().no)) }
        ui.onNodeWithText("View PDF").assertExists()
        evidence("09-receipt")
        ui.runOnIdle { store.tab("sales") }
        ui.onNodeWithContentDescription("Export report").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        evidence("10-stats")
        ui.runOnIdle { store.openSettings("set-backup") }
        ui.onNodeWithText("Restore from a backup").performScrollTo().assertIsDisplayed()
        evidence("11-backup")
        ui.runOnIdle {
            store.tab("items")
            store.openDialog(DialogRoute.ProductDelete(product.id))
        }
        ui.onNodeWithText("Keep").assertIsDisplayed().performClick()
        ui.runOnIdle {
            assertTrue(product in store.state.products)
            store.push(Route.Editor(product.id))
            requireNotNull(store.editor).markMode = "photo"
        }
        tap("Image URL")
        ui.onNodeWithText("Search in browser").performScrollTo().assertExists()
        ui.runOnIdle { store.back() }
        ui.runOnIdle { assertEquals(product, store.editor?.draft) }
    }
}
