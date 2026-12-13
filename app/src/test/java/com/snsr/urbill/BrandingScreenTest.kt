package com.snsr.urbill

import android.app.Activity
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.state.Route
import com.snsr.urbill.state.SheetRoute
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Regression cover for the owner-reported Store logo and Signature crashes.
 *
 * These tests render the real screens through [AppRoot] and let every pending frame run, so a
 * failure surfaces the actual throw site instead of an assumption about it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BrandingScreenTest {

    private fun idle(times: Int = 6) {
        repeat(times) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    /** Boots the real activity with a completed setup, so the app shell renders. */
    private fun launchStore(): Pair<Activity, AppStore> {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        idle()
        val store = AppStore(ApplicationProvider.getApplicationContext())
        // Wait for the asynchronous first load, then finish setup the way the owner does.
        val deadline = System.nanoTime() + 15_000_000_000L
        while ((store.loading || store.saving) && System.nanoTime() < deadline) {
            idle(1)
        }
        store.finishSetup("Test Store", "1 Main Road", "+91", "", null)
        store.startRealBilling(false, false)
        idle()
        return activity to store
    }

    @Test
    fun storeInformationPageRenders() {
        val (activity, store) = launchStore()
        store.push(Route.Settings("set-store"))
        idle()
        assertFalse("Store information page finished the activity", activity.isFinishing)
    }

    @Test
    fun logoPickerSheetRenders() {
        val (activity, store) = launchStore()
        store.openSheet(SheetRoute.LogoPick)
        idle()
        assertFalse("Store logo sheet finished the activity", activity.isFinishing)
    }

    @Test
    fun signatureScreenRenders() {
        val (activity, store) = launchStore()
        store.push(Route.Signature)
        idle()
        assertFalse("Signature screen finished the activity", activity.isFinishing)
    }

    @Test
    fun logoSheetUsableAfterLeavingAndReturning() {
        val (activity, store) = launchStore()
        store.openSheet(SheetRoute.LogoPick)
        idle()
        store.closeSheet()
        idle()
        store.push(Route.Settings("set-store"))
        idle()
        store.pop()
        idle()
        store.openSheet(SheetRoute.LogoPick)
        idle()
        assertFalse("Reopening the logo sheet finished the activity", activity.isFinishing)
        assertNotNull(store.sheet)
    }
}
