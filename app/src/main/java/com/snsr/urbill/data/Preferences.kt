package com.snsr.urbill.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.prefsStore: DataStore<Preferences> by preferencesDataStore(name = "urbill_prefs")

/**
 * Everything that is not a record: theme, language, layout, one-time migration marks and the
 * shop profile. Values are read once at start-up and written through on change.
 */
class AppPreferences(private val context: Context) {

    object Keys {
        val settings = stringPreferencesKey("settings.v1")
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val language = stringPreferencesKey("language")
        val layout = stringPreferencesKey("layout")
        val setupDone = booleanPreferencesKey("setup_done")
        val demoMode = booleanPreferencesKey("demo_mode")
        val tutorialSeen = stringPreferencesKey("tutorial_seen")
        val storeName = stringPreferencesKey("store_name")
        val storeAddress = stringPreferencesKey("store_address")
        val storePhone = stringPreferencesKey("store_phone")
        val storeTaxId = stringPreferencesKey("store_tax_id")
        val storeUpi = stringPreferencesKey("store_upi")
        val logoPath = stringPreferencesKey("logo_path")
        val logoEmoji = stringPreferencesKey("logo_emoji")
        val showLogoOnReceipt = booleanPreferencesKey("show_logo_receipt")
        val billPrefix = stringPreferencesKey("bill_prefix")
        val receiptTemplate = stringPreferencesKey("receipt_template")
        val paperSize = stringPreferencesKey("paper_size")
        val barcodeEnabled = booleanPreferencesKey("barcode_enabled")
        val barcodeSound = booleanPreferencesKey("barcode_sound")
        val barcodeVibrate = booleanPreferencesKey("barcode_vibrate")
        val barcodeContinuous = booleanPreferencesKey("barcode_continuous")
        val statsRange = stringPreferencesKey("stats_range")
        val lastBackupAt = longPreferencesKey("last_backup_at")
        val announcementLastSeen = longPreferencesKey("announcement_last_seen")
        val updateCheckAt = longPreferencesKey("update_check_at")
        val updateOfferedCode = intPreferencesKey("update_offered_code")
        val jsonImportDone = booleanPreferencesKey("json_import_done")
        val taxMigrationAsked = booleanPreferencesKey("tax_migration_asked")
        val reducedMotion = booleanPreferencesKey("reduced_motion")
        val tutorialsEnabled = booleanPreferencesKey("tutorials_enabled")
    }

    suspend fun settings(): String? = context.prefsStore.data.first()[Keys.settings]

    suspend fun read(): Map<String, Any?> {
        val prefs = context.prefsStore.data.first()
        return mapOf(
            "theme" to prefs[Keys.theme],
            "accent" to prefs[Keys.accent],
            "language" to prefs[Keys.language],
            "layout" to prefs[Keys.layout],
            "setupDone" to prefs[Keys.setupDone],
            "demoMode" to prefs[Keys.demoMode],
            "tutorialSeen" to prefs[Keys.tutorialSeen],
            "storeName" to prefs[Keys.storeName],
            "storeAddress" to prefs[Keys.storeAddress],
            "storePhone" to prefs[Keys.storePhone],
            "storeTaxId" to prefs[Keys.storeTaxId],
            "storeUpi" to prefs[Keys.storeUpi],
            "logoPath" to prefs[Keys.logoPath],
            "logoEmoji" to prefs[Keys.logoEmoji],
            "showLogoOnReceipt" to prefs[Keys.showLogoOnReceipt],
            "billPrefix" to prefs[Keys.billPrefix],
            "receiptTemplate" to prefs[Keys.receiptTemplate],
            "paperSize" to prefs[Keys.paperSize],
            "barcodeEnabled" to prefs[Keys.barcodeEnabled],
            "barcodeSound" to prefs[Keys.barcodeSound],
            "barcodeVibrate" to prefs[Keys.barcodeVibrate],
            "barcodeContinuous" to prefs[Keys.barcodeContinuous],
            "statsRange" to prefs[Keys.statsRange],
            "lastBackupAt" to prefs[Keys.lastBackupAt],
            "announcementLastSeen" to prefs[Keys.announcementLastSeen],
            "updateCheckAt" to prefs[Keys.updateCheckAt],
            "updateOfferedCode" to prefs[Keys.updateOfferedCode],
            "jsonImportDone" to prefs[Keys.jsonImportDone],
            "taxMigrationAsked" to prefs[Keys.taxMigrationAsked],
            "reducedMotion" to prefs[Keys.reducedMotion],
            "tutorialsEnabled" to prefs[Keys.tutorialsEnabled]
        )
    }

    suspend fun putString(key: Preferences.Key<String>, value: String?) = write(key, value)

    suspend fun putBoolean(key: Preferences.Key<Boolean>, value: Boolean) = write(key, value)

    suspend fun putLong(key: Preferences.Key<Long>, value: Long) = write(key, value)

    suspend fun putInt(key: Preferences.Key<Int>, value: Int) = write(key, value)

    private suspend fun <T> write(key: Preferences.Key<T>, value: T?) {
        context.prefsStore.edit { prefs ->
            if (value == null) prefs.remove(key) else prefs[key] = value
        }
    }
}
