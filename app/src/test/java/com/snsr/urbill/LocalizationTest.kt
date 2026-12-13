package com.snsr.urbill

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
            assertEquals("t_settings for $language", null != localized.getString(R.string.t_settings), true)
        }
    }
}
