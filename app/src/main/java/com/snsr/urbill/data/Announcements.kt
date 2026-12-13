package com.snsr.urbill.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.snsr.urbill.BuildConfig
import com.snsr.urbill.MainActivity
import com.snsr.urbill.R
import com.snsr.urbill.model.Announcement
import com.snsr.urbill.state.AppState
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Live announcements.
 *
 * The app downloads one small JSON file from the public repository, keeps the last good copy on
 * the phone, and shows it offline. A failed check never clears the cached list and never blocks
 * billing. Stable ids decide read/dismiss state, so a repeated download cannot show a message
 * twice.
 */
object AnnouncementStore {

    const val URL = "https://raw.githubusercontent.com/itzSNSR/URbill/main/notifications/announcements.json"
    private const val ASSET = "notifications/announcements.json"
    private const val FILE = "announcements-cache.json"
    private const val PREFS = "urbill_announcements"
    private const val LAST_CHECK = "last_check"
    private const val REFRESH_MS = 55L * 60L * 1000L
    private const val MAX_BYTES = 256L * 1024

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Serializable
    private data class Envelope(val announcements: List<Announcement> = emptyList())

    /** Last good cached list, or the copy that ships in the APK. */
    fun cached(context: Context): List<Announcement> {
        val file = File(context.filesDir, FILE)
        if (file.isFile) {
            val parsed = parse(file.readText(), BuildConfig.VERSION_CODE)
            if (parsed != null) return parsed
        }
        val bundled = try {
            context.assets.open(ASSET).bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            return emptyList()
        }
        return parse(bundled, BuildConfig.VERSION_CODE).orEmpty()
    }

    /** Parses a live or cached body. Null means the file is not a valid announcement list. */
    fun parse(raw: String, installedCode: Int = BuildConfig.VERSION_CODE): List<Announcement>? {
        val text = raw.removePrefix("\uFEFF").trim()
        if (text.isEmpty()) return null
        val list = try {
            if (text.startsWith("[")) json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(Announcement.serializer()), text)
            else json.decodeFromString(Envelope.serializer(), text).announcements
        } catch (_: Exception) {
            return null
        }
        return sanitize(list, installedCode)
    }

    fun sanitize(raw: List<Announcement>, installedCode: Int): List<Announcement> {
        val seen = hashSetOf<String>()
        return raw.mapNotNull { item ->
            val id = item.id.trim()
            if (!Regex("[A-Za-z0-9._-]{1,64}").matches(id) || !seen.add(id)) return@mapNotNull null
            if (item.minVersionCode > installedCode) return@mapNotNull null
            val title = item.title.trim().take(120)
            val body = item.body.trim().take(2000)
            if (title.isEmpty() || body.isEmpty()) return@mapNotNull null
            val level = when (item.level.lowercase()) {
                "update", "warning", "high", "danger" -> item.level.lowercase()
                else -> "info"
            }
            Announcement(
                id = id, title = title, body = body,
                publishedAt = item.publishedAt.coerceAtLeast(0L),
                level = level, link = safeLink(item.link),
                minVersionCode = item.minVersionCode.coerceAtLeast(0)
            )
        }.sortedByDescending { it.publishedAt }
    }

    /** Only an HTTPS GitHub link can be opened from an announcement. */
    fun safeLink(link: String?): String? {
        val raw = link?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            val uri = URI(raw)
            val host = uri.host?.lowercase()
            if (uri.scheme?.lowercase() == "https" &&
                host in setOf("github.com", "raw.githubusercontent.com") &&
                uri.userInfo == null && uri.port in setOf(-1, 443)
            ) raw.take(300) else null
        } catch (_: Exception) {
            null
        }
    }

    fun lastChecked(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LAST_CHECK, 0L)

    fun shouldRefresh(context: Context, now: Long = System.currentTimeMillis()): Boolean =
        now - lastChecked(context) > REFRESH_MS

    /**
     * Downloads the live list and replaces the cache only when the response is valid.
     * Returns the newly displayed list, or a failure with a sentence the owner can act on.
     */
    suspend fun refresh(context: Context): Result<List<Announcement>> {
        return try {
            val raw = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { fetch() }
            val list = parse(raw, BuildConfig.VERSION_CODE)
                ?: return Result.failure(IllegalStateException("The announcement file on GitHub is invalid."))
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val file = File(context.filesDir, FILE)
                val temp = File(context.filesDir, "$FILE.tmp")
                temp.outputStream().use { stream ->
                    stream.write(raw.toByteArray(Charsets.UTF_8))
                    stream.flush()
                    stream.fd.sync()
                }
                if (file.exists()) file.delete()
                check(temp.renameTo(file)) { "Could not keep the announcement copy" }
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong(LAST_CHECK, System.currentTimeMillis()).apply()
            }
            Result.success(list)
        } catch (error: Exception) {
            Result.failure(
                IllegalStateException(
                    if (error.message?.contains("HTTP", true) == true) "GitHub did not return the announcement file."
                    else "Cannot reach GitHub. The saved announcements are still available."
                )
            )
        }
    }

    private fun fetch(): String {
        val uri = URI(URL)
        check(uri.scheme == "https" && uri.host == "raw.githubusercontent.com")
        val connection = (URL(URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "URbill-Android")
        }
        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IllegalStateException("GitHub HTTP $code")
            val length = connection.contentLengthLong
            if (length > MAX_BYTES) throw IllegalStateException("The announcement file is too large.")
            val out = StringBuilder()
            var total = 0L
            connection.inputStream.bufferedReader().use { reader ->
                val buffer = CharArray(4096)
                while (true) {
                    val read = reader.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) throw IllegalStateException("The announcement file is too large.")
                    out.append(buffer, 0, read)
                }
            }
            return out.toString()
        } finally {
            connection.disconnect()
        }
    }

    /** Settings for the background worker, read from the committed DataStore blob. */
    suspend fun settings(context: Context): AppState {
        val raw = try {
            AppPreferences(context).settings()
        } catch (_: Exception) {
            null
        } ?: return AppState()
        return try {
            Json { ignoreUnknownKeys = true }.decodeFromString(AppState.serializer(), raw)
        } catch (_: Exception) {
            AppState()
        }
    }
}

object AnnouncementNotifier {

    private const val CHANNEL = "urbill_announcements"
    private const val CHANNEL_SILENT = "urbill_announcements_silent"
    private const val PREFS = "urbill_announcements"
    private const val NOTIFIED = "notified_ids"

    fun notifyNew(context: Context, candidates: List<Announcement>, state: AppState) {
        if (!state.notifAnnouncements || !state.notifSystem) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val already = prefs.getStringSet(NOTIFIED, emptySet()).orEmpty().toMutableSet()
        val fresh = candidates.filter {
            it.id !in already && it.id !in state.announcementsRead && it.id !in state.announcementsCleared
        }
        if (fresh.isEmpty()) return
        val channel = ensureChannel(context, state.notifSound)
        val pending = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = NotificationManagerCompat.from(context)
        for (item in fresh) {
            val notification = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(item.title)
                .setContentText(item.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(item.body))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setSilent(!state.notifSound)
                .setGroup(CHANNEL)
                .build()
            try {
                manager.notify(item.id.hashCode() and 0x7FFFFFFF, notification)
                already += item.id
            } catch (_: SecurityException) {
                return
            }
        }
        prefs.edit().putStringSet(NOTIFIED, already).apply()
    }

    fun channelId(context: Context, sound: Boolean): String = ensureChannel(context, sound)

    private fun ensureChannel(context: Context, sound: Boolean): String {
        if (Build.VERSION.SDK_INT < 26) return CHANNEL
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val id = if (sound) CHANNEL else CHANNEL_SILENT
        if (manager.getNotificationChannel(id) == null) {
            val channel = NotificationChannel(
                id, if (sound) "URbill announcements" else "URbill announcements (silent)",
                if (sound) NotificationManager.IMPORTANCE_DEFAULT else NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "News from the URbill developer"
                enableVibration(sound)
            }
            manager.createNotificationChannel(channel)
        }
        return id
    }
}

/** One periodic worker. It is a best-effort check, not an alarm: Android may delay it. */
object AnnouncementWork {

    const val NAME = "urbill-announcements"

    fun schedule(context: Context) {
        val constraints = androidx.work.Constraints.Builder()
            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
            .build()
        val request = androidx.work.PeriodicWorkRequestBuilder<AnnouncementWorker>(
            1, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            NAME, androidx.work.ExistingPeriodicWorkPolicy.UPDATE, request
        )
    }

    fun cancel(context: Context) {
        androidx.work.WorkManager.getInstance(context).cancelUniqueWork(NAME)
    }
}
