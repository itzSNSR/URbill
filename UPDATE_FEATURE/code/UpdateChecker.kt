package com.snsr.urbill.update

import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * One small JSON file published in the repository. No server, no login, no Firebase.
 *
 * File: https://raw.githubusercontent.com/itzSNSR/URbill/main/UPDATE_FEATURE/update.json
 */
@Serializable
data class UpdateInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val releaseUrl: String = "",
    val notes: String = "",
    val mandatory: Boolean = false,
    val publishedAt: String = ""
)

object UpdateCenter {

    /** Change this only if the file moves in the repository. */
    const val MANIFEST_URL =
        "https://raw.githubusercontent.com/itzSNSR/URbill/main/UPDATE_FEATURE/update.json"

    private const val PREFS = "urbill_update"
    private const val KEY_LAST = "last_check"
    private const val CHECK_EVERY_MS = 24L * 60L * 60L * 1000L

    /** idle, checking, latest, available, error */
    var state by mutableStateOf("idle")
        private set
    var info by mutableStateOf<UpdateInfo?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var checkedAt by mutableStateOf(0L)
        private set

    fun init(context: Context) {
        if (checkedAt == 0L) {
            checkedAt = prefs(context).getLong(KEY_LAST, 0L)
        }
    }

    /** A quiet check runs at most once per day. */
    fun shouldAutoCheck(context: Context): Boolean {
        init(context)
        return System.currentTimeMillis() - checkedAt > CHECK_EVERY_MS
    }

    fun installedVersionName(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (_: Exception) {
        "?"
    }

    fun installedCode(context: Context): Int = try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else info.versionCode
    } catch (_: Exception) {
        0
    }

    /**
     * Reads the small JSON file and compares versionCode, never versionName.
     * Returns true when the check completed (with or without a newer build).
     */
    suspend fun refresh(context: Context, force: Boolean = false): Boolean {
        init(context)
        if (!force && state == "checking") return false
        state = "checking"
        error = null
        return try {
            val remote = withContext(Dispatchers.IO) { fetch() }
            info = remote
            checkedAt = System.currentTimeMillis()
            prefs(context).edit().putLong(KEY_LAST, checkedAt).apply()
            state = if (remote.versionCode > installedCode(context)) "available" else "latest"
            true
        } catch (e: Exception) {
            error = when (e) {
                is IOException -> "Cannot reach GitHub. Check your internet connection and try again."
                else -> e.message ?: "The update check failed."
            }
            state = "error"
            false
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun fetch(): UpdateInfo {
        val connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "URbill-Android")
        }
        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw IOException("GitHub returned HTTP $code")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return Json { ignoreUnknownKeys = true }.decodeFromString(UpdateInfo.serializer(), body)
        } finally {
            connection.disconnect()
        }
    }
}
