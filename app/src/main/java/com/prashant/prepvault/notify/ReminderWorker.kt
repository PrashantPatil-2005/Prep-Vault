package com.prashant.prepvault.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.data.LinkType
import com.prashant.prepvault.data.Reminder
import com.prashant.prepvault.data.ReminderKind
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.RepeatType

/**
 * One reminder occurrence. Posts the notification for its kind, then chains the next occurrence
 * (ONCE reminders disable themselves instead). Debug runs post once and change nothing.
 *
 * - DAILY_ONE_LINER: random one-liner from due or low-confidence topics; tap opens the topic.
 * - DSA_DUE: only if problems are due; tap opens DSA on the Due tab.
 * - CUSTOM_TEXT: the title; tap opens the linked subject / topic / application, else Home.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as PrepVaultApp).container
        val repository = container.repository
        val id = inputData.getLong(Reminders.KEY_REMINDER_ID, 0)
        val debug = inputData.getBoolean(Reminders.KEY_DEBUG, false)
        val reminder = repository.getReminder(id) ?: return Result.success()
        if (!debug && !reminder.enabled) return Result.success()

        post(repository, reminder, debug)

        if (!debug) {
            if (reminder.repeatType == RepeatType.ONCE) {
                repository.saveReminder(reminder.copy(enabled = false))
            } else {
                // Re-read in case it was edited while this occurrence was waiting.
                repository.getReminder(id)?.let(container.reminders::scheduleNextAfterFiring)
            }
        }
        return Result.success()
    }

    private suspend fun post(repository: Repository, r: Reminder, debug: Boolean) {
        val nid = NotificationHelper.reminderNotificationId(r.id)
        when (r.kind) {
            ReminderKind.DAILY_ONE_LINER -> {
                val topic = repository.randomOneLinerTopic() ?: if (debug) repository.randomTopic() else null
                if (topic == null) {
                    if (debug) {
                        NotificationHelper.post(
                            applicationContext, nid, NotificationHelper.CHANNEL_DAILY,
                            "${r.title} (debug)", "No topics yet. Add one in the Library.", DeepLink(DeepLink.HOME),
                        )
                    }
                    return
                }
                val subject = repository.getSubject(topic.subjectId)?.name.orEmpty()
                NotificationHelper.post(
                    applicationContext, nid, NotificationHelper.CHANNEL_DAILY,
                    title = if (subject.isEmpty()) topic.title else "$subject · ${topic.title}",
                    text = topic.oneLiner,
                    link = DeepLink(DeepLink.TOPIC, topic.id),
                )
            }

            ReminderKind.DSA_DUE -> {
                val due = repository.dueProblemCount()
                if (due == 0 && !debug) return
                val text = when (due) {
                    0 -> "Nothing due right now (debug test)."
                    1 -> "1 problem is due for revision. Ten minutes is enough."
                    else -> "$due problems are due for revision. Knock out a few before bed."
                }
                NotificationHelper.post(
                    applicationContext, nid, NotificationHelper.CHANNEL_DSA,
                    title = r.title, text = text, link = DeepLink(DeepLink.DSA_DUE),
                )
            }

            else -> {
                val (text, link) = linkTarget(repository, r)
                NotificationHelper.post(
                    applicationContext, nid, NotificationHelper.CHANNEL_CUSTOM,
                    title = if (debug) "${r.title} (debug)" else r.title,
                    text = text,
                    link = link,
                )
            }
        }
    }

    /** Body text and tap target for a custom reminder. Missing links fall back to Home. */
    private suspend fun linkTarget(repository: Repository, r: Reminder): Pair<String, DeepLink> = when (r.linkType) {
        LinkType.SUBJECT -> repository.getSubject(r.linkId)
            ?.let { "Open ${it.name}" to DeepLink(DeepLink.SUBJECT, it.id) }
        LinkType.TOPIC -> repository.getTopic(r.linkId)
            ?.let { "${it.title}: ${it.oneLiner}" to DeepLink(DeepLink.TOPIC, it.id) }
        LinkType.APPLICATION -> repository.getApplication(r.linkId)
            ?.let { "Open ${it.company}" to DeepLink(DeepLink.APPLICATION, it.id) }
        else -> null
    } ?: ("PrepVault reminder" to DeepLink(DeepLink.HOME))
}
