package com.prashant.prepvault.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.prashant.prepvault.PrepVaultApp

/** 8:30 AM: a random one-liner from due or low-confidence topics. Tap opens that topic. */
class DailyOneLinerWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = (applicationContext as PrepVaultApp).container.repository
        val debug = inputData.getBoolean(Reminders.KEY_DEBUG, false)
        // Debug falls back to any topic so the notification can always be tested.
        val topic = repository.randomOneLinerTopic() ?: if (debug) repository.randomTopic() else null
        if (topic == null) {
            if (debug) {
                NotificationHelper.post(
                    applicationContext, NotificationHelper.ID_DAILY, NotificationHelper.CHANNEL_DAILY,
                    "Today's one-liner (debug)", "No topics yet. Add one in the Library.",
                    DeepLink(DeepLink.TOPIC, 0),
                )
            }
            return Result.success()
        }
        val subject = repository.getSubject(topic.subjectId)?.name.orEmpty()
        NotificationHelper.post(
            applicationContext,
            NotificationHelper.ID_DAILY,
            NotificationHelper.CHANNEL_DAILY,
            title = if (subject.isEmpty()) topic.title else "$subject · ${topic.title}",
            text = topic.oneLiner,
            link = DeepLink(DeepLink.TOPIC, topic.id),
        )
        return Result.success()
    }
}
