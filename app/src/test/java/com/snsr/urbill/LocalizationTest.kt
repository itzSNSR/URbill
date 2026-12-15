package com.snsr.urbill

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import org.robolectric.Robolectric
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocalizationTest {

    @Test
    fun everyLanguageFolderHasItsOwnNavigationText() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val expected = mapOf(
            "en" to "Billing",
            "ml" to "ബില്ലിംഗ്",
            "hi" to "बिलिंग",
            "ta" to "பில்லிங்",
            "te" to "బిల్లింగ్",
            "ar" to "الفوترة",
            "es" to "Facturación",
            "fr" to "Facturation"
        )
        expected.forEach { (language, billing) ->
            val configuration = Configuration(base.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(language))
            }
            val localized = base.createConfigurationContext(configuration)
            assertEquals("t_billing for $language", billing, localized.getString(R.string.t_billing))
            val temporary = localized.getString(R.string.s8_temporary)
            val currency = localized.getString(R.string.s8_billing_currency)
            assertEquals(language == "en", temporary == "Temporary Item")
            assertEquals(language == "en", currency == "Billing currency")
            // Section 12 labels are translated in every language folder, not left as fallback English.
            assertEquals("s12_get_started for $language", language == "en", localized.getString(R.string.s12_get_started) == "Get started")
            assertEquals("s12_hidden for $language", language == "en", localized.getString(R.string.s12_hidden) == "Hidden")
            assertEquals("s12_share_urbill for $language", language == "en", localized.getString(R.string.s12_share_urbill) == "Share URbill")
            assertTrue("s12_country_code for $language", localized.getString(R.string.s12_country_code).isNotBlank())
            assertEquals(language == "ar", localized.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL)
            assertEquals("t_settings for $language", null != localized.getString(R.string.t_settings), true)
        }
    }

    @Test fun wrappedArabicContentKeepsActivityResultOwnerAndRtl() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            val activity = controller.get()
            var registered = false
            activity.setContent {
                LocalizedApp("ar") {
                    assertEquals(activity, LocalActivityResultRegistryOwner.current)
                    assertEquals(LayoutDirection.Rtl, LocalLayoutDirection.current)
                    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { }
                    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                    androidx.compose.runtime.SideEffect { registered = true }
                }
            }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(250, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals(true, registered)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
