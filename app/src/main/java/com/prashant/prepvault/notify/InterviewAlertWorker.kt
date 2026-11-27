package com.prashant.prepvault.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.data.InterviewStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** One alert for one interview. Tap opens Revise for that interview. */
class InterviewAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = (applicationContext as PrepVaultApp).container.repository
        val id = inputData.getLong(Reminders.KEY_INTERVIEW_ID, 0)
        val kind = inputData.getInt(Reminders.KEY_KIND, KIND_2_HOURS)
        val interview = repository.getInterview(id) ?: return Result.success()
        if (kind != KIND_DEBUG && interview.status != InterviewStatus.UPCOMING) return Result.success()

        val zdt = Instant.ofEpochMilli(interview.dateTime).atZone(ZoneId.systemDefault())
        val time = zdt.format(DateTimeFormatter.ofPattern("h:mm a"))
        val day = zdt.format(DateTimeFormatter.ofPattern("EEE d MMM"))
        val round = interview.round
        val (title, text) = when (kind) {
            KIND_3_DAYS -> "${interview.company} in 3 days" to
                "$round on $day at $time. Start a Deep revise of your focus subjects."
            KIND_1_DAY -> "${interview.company} tomorrow" to
                "$round at $time. Do a Rapid pass tonight and sleep early."
            KIND_2_HOURS -> "${interview.company} in 2 hours" to
                "$round at $time. One quick Rapid pass, then relax. You've got this."
            else -> "${interview.company} (debug alert)" to "$round on $day at $time. Tap to revise for it."
        }
        NotificationHelper.post(
            applicationContext,
            NotificationHelper.interviewNotificationId(interview.id, kind),
            NotificationHelper.CHANNEL_INTERVIEW,
            title = title,
            text = text,
            link = DeepLink(DeepLink.REVISE_INTERVIEW, interview.id),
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
