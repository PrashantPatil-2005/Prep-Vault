package com.prashant.prepvault.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.data.RoundFlow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** One alert for one scheduled round. Tap opens Revise for the round's application. */
class InterviewAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = (applicationContext as PrepVaultApp).container.repository
        val roundId = inputData.getLong(Reminders.KEY_ROUND_ID, 0)
        val kind = inputData.getInt(Reminders.KEY_KIND, KIND_2_HOURS)
        val round = repository.getRound(roundId) ?: return Result.success()
        val app = repository.getApplication(round.applicationId) ?: return Result.success()
        // Re-check: the round may have been cleared, failed, skipped or rescheduled since.
        if (kind != KIND_DEBUG && !RoundFlow.wantsAlerts(app, round)) return Result.success()

        val at = round.dateTime
        val zdt = at?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) }
        val time = zdt?.format(DateTimeFormatter.ofPattern("h:mm a")) ?: "time not set"
        val day = zdt?.format(DateTimeFormatter.ofPattern("EEE d MMM")) ?: "date not set"
        val label = "${app.company} · ${round.name}"
        val (title, text) = when (kind) {
            KIND_3_DAYS -> "$label in 3 days" to "$day at $time. Start a Deep revise of your focus subjects."
            KIND_1_DAY -> "$label tomorrow" to "At $time. Do a Rapid pass tonight and sleep early."
            KIND_2_HOURS -> "$label in 2 hours" to "At $time. One quick Rapid pass, then relax. You've got this."
            else -> "$label (debug alert)" to "$day at $time. Tap to revise for it."
        }
        NotificationHelper.post(
            applicationContext,
            NotificationHelper.roundNotificationId(round.id, kind),
            NotificationHelper.CHANNEL_INTERVIEW,
            title = title,
            text = text,
            link = DeepLink(DeepLink.REVISE_APPLICATION, app.id),
        )
        return Result.success()
    }

    companion object {
        const val KIND_3_DAYS = 0
        const val KIND_1_DAY = 1
        const val KIND_2_HOURS = 2
        const val KIND_DEBUG = 9
        val KINDS = listOf(KIND_3_DAYS, KIND_1_DAY, KIND_2_HOURS)
    }
}
