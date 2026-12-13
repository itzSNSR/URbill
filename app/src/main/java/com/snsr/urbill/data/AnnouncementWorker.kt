package com.snsr.urbill.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Hourly best-effort announcement refresh with a network constraint.
 *
 * Android may delay or skip this work; it is never used for billing and a failure only retries
 * later. The last valid list stays cached. A new stable id can produce one notification; a
 * repeated download cannot notify again because the notified ids are persisted.
 */
class AnnouncementWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settings = AnnouncementStore.settings(context)
        if (!settings.notifBackground) return Result.success()
        val before = AnnouncementStore.cached(context).mapTo(hashSetOf()) { it.id }
        val result = AnnouncementStore.refresh(context)
        result.onSuccess { list ->
            AnnouncementNotifier.notifyNew(context, list.filter { it.id !in before }, settings)
        }
        return if (result.isSuccess) Result.success() else Result.retry()
    }
}
