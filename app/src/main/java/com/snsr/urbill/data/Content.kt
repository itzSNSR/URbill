package com.snsr.urbill.data

import android.content.Context
import com.snsr.urbill.model.Announcement
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Reads content that ships inside the APK. No network is involved and nothing is simulated:
 * if the file is missing or unreadable the app simply shows no announcements.
 */
object AppContent {

    private const val ANNOUNCEMENTS = "notifications/announcements.json"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun announcements(context: Context): List<Announcement> = try {
        val raw = context.assets.open(ANNOUNCEMENTS).bufferedReader().use { it.readText() }
        json.decodeFromString(ListSerializer(Announcement.serializer()), raw)
            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
            .sortedByDescending { it.publishedAt }
    } catch (_: Exception) {
        emptyList()
    }
}
