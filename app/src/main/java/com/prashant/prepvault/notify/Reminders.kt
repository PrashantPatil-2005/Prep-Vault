package com.prashant.prepvault.notify

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.prashant.prepvault.data.Reminder
import com.prashant.prepvault.data.ReminderKind
import com.prashant.prepvault.data.ReminderSchedule
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.RoundFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** All WorkManager scheduling lives here. */
class Reminders(private val context: Context, private val prefs: NotifyPrefs) {
    private val work get() = WorkManager.getInstance(context)

    // ---- Reminders: one one-time work per enabled reminder, unique name reminder_<id> ----

    /**
     * Idempotent: enqueue the reminder's next occurrence, or cancel it if disabled / never again.
     * [replace] = true after an edit (new time takes effect); false on app start (KEEP: an already
     * pending occurrence is left alone, so opening the app never resets anything).
     */
    fun syncReminder(reminder: Reminder, replace: Boolean) {
        val name = reminderWorkName(reminder.id)
        val next = ReminderSchedule.nextOccurrence(reminder, System.currentTimeMillis())
        if (next == null) {
            work.cancelUniqueWork(name)
            return
        }
        val policy = if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
        work.enqueueUniqueWork(name, policy, reminderRequest(reminder.id, next))
    }

    /** Cancels a reminder's pending occurrence (the reminder is being deleted). */
    fun cancelReminder(reminderId: Long) {
        work.cancelUniqueWork(reminderWorkName(reminderId))
    }

    /**
     * All reminders. With [replace] (import, upgrade) every pending reminder job is dropped first
     * and re-created; the cancel is awaited so it can't land after the new enqueues.
     */
    suspend fun syncAllReminders(reminders: List<Reminder>, replace: Boolean) {
        if (replace) work.cancelAllWorkByTag(TAG_REMINDER).await()
        reminders.forEach { syncReminder(it, replace) }
    }

    /**
     * Called by ReminderWorker while it runs: chain the next occurrence after the current one.
     * APPEND_OR_REPLACE because REPLACE would cancel the running worker itself.
     */
    fun scheduleNextAfterFiring(reminder: Reminder) {
        val next = ReminderSchedule.nextOccurrence(reminder, System.currentTimeMillis()) ?: return
        work.enqueueUniqueWork(reminderWorkName(reminder.id), ExistingWorkPolicy.APPEND_OR_REPLACE, reminderRequest(reminder.id, next))
    }

    private fun reminderRequest(reminderId: Long, at: Long) =
        OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay((at - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_REMINDER_ID to reminderId))
            .addTag(TAG_REMINDER)
            .build()

    /**
     * App start. The first time after the v3 upgrade: cancel the retired periodic daily/DSA
     * workers, copy the old notification times into the built-in reminders, and schedule
     * everything fresh (guarded by NotifyPrefs.remindersVersion). Afterwards: KEEP sync.
     */
    fun startReminders(repository: Repository, scope: CoroutineScope) {
        scope.launch {
            if (prefs.remindersVersion < REMINDERS_VERSION) {
                work.cancelUniqueWork(LEGACY_WORK_DAILY).await()
                work.cancelUniqueWork(LEGACY_WORK_DSA).await()
                repository.ensureBuiltInReminders()
                prefs.legacyDailyMinutes?.let { m ->
                    repository.reminderByKind(ReminderKind.DAILY_ONE_LINER)?.let { repository.saveReminder(it.copy(timeMinutes = m)) }
                }
                prefs.legacyDsaMinutes?.let { m ->
                    repository.reminderByKind(ReminderKind.DSA_DUE)?.let { repository.saveReminder(it.copy(timeMinutes = m)) }
                }
                syncAllReminders(repository.allReminders(), replace = true)
                prefs.clearLegacyTimes()
                prefs.remindersVersion = REMINDERS_VERSION
            } else {
                syncAllReminders(repository.allReminders(), replace = false)
            }
        }
    }

    // ---- Round alerts: one-time work per round per alert kind ----

    /**
     * Idempotent: for every round of this application, schedule its three alerts if
     * RoundFlow.wantsAlerts (in-progress application, SCHEDULED round with a date), otherwise
     * cancel them. Unique names per round id mean a reschedule replaces the old alerts.
     * Alerts whose time has already passed are skipped.
     */
    fun syncApplication(state: RoundFlow.State) {
        val now = System.currentTimeMillis()
        state.rounds.forEach { round ->
            val dateTime = round.dateTime
            InterviewAlertWorker.KINDS.forEach { kind ->
                val name = roundWorkName(round.id, kind)
                val at = dateTime?.let { alertTime(it, kind) }
                if (!RoundFlow.wantsAlerts(state.application, round) || at == null || at <= now) {
                    work.cancelUniqueWork(name)
                } else {
                    val request = OneTimeWorkRequestBuilder<InterviewAlertWorker>()
                        .setInitialDelay(at - now, TimeUnit.MILLISECONDS)
                        .setInputData(roundData(round.id, kind))
                        .addTag(TAG_ROUND)
                        .addTag(appTag(state.application.id))
                        .build()
                    work.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
                }
            }
        }
    }

    /** Cancels a single round's alerts (the round is being deleted). */
    fun cancelRound(roundId: Long) {
        InterviewAlertWorker.KINDS.forEach { work.cancelUniqueWork(roundWorkName(roundId, it)) }
    }

    /** Cancels every alert of an application (the application is being deleted). */
    fun cancelApplication(applicationId: Long) {
        work.cancelAllWorkByTag(appTag(applicationId))
    }

    /**
     * After a backup import or the v2 upgrade: drop every round alert and schedule from the data.
     * The cancel is awaited so it can never land after the new enqueues.
     */
    suspend fun resyncAll(states: List<RoundFlow.State>) {
        work.cancelAllWorkByTag(TAG_ROUND).await()
        states.forEach(::syncApplication)
    }

    /**
     * One-time switch from v1 interview alerts to v2 round alerts after the DB migration.
     * Guarded by NotifyPrefs.alertsVersion so it runs once.
     */
    fun migrateAlertsIfNeeded(loadStates: suspend () -> List<RoundFlow.State>, scope: CoroutineScope) {
        if (prefs.alertsVersion >= ALERTS_VERSION) return
        scope.launch {
            work.cancelAllWorkByTag(LEGACY_TAG_INTERVIEW).await()
            resyncAll(loadStates())
            prefs.alertsVersion = ALERTS_VERSION
        }
    }

    // ---- Hidden debug: fire a notification once, 1 minute from now (schedules are not changed) ----

    fun debugReminder(reminderId: Long) = debugEnqueue(
        ReminderWorker::class.java,
        workDataOf(KEY_REMINDER_ID to reminderId, KEY_DEBUG to true),
    )

    fun debugRound(roundId: Long) = debugEnqueue(
        InterviewAlertWorker::class.java,
        roundData(roundId, InterviewAlertWorker.KIND_DEBUG),
    )

    private fun debugEnqueue(worker: Class<out ListenableWorker>, data: Data) {
        val request = OneTimeWorkRequest.Builder(worker)
            .setInitialDelay(1, TimeUnit.MINUTES)
            .setInputData(data)
            .build()
        work.enqueue(request)
    }

    companion object {
        /** Retired v1/v2 periodic workers; cancelled once after the v3 upgrade. */
        const val LEGACY_WORK_DAILY = "daily_one_liner"
        const val LEGACY_WORK_DSA = "dsa_reminder"
        const val TAG_REMINDER = "reminder"
        const val REMINDERS_VERSION = 3
        const val TAG_ROUND = "round_alert"
        /** v1 tag, only used to cancel leftovers after the upgrade. */
        const val LEGACY_TAG_INTERVIEW = "interview_alert"
        const val ALERTS_VERSION = 2
        const val KEY_DEBUG = "debug"
        const val KEY_REMINDER_ID = "reminder_id"
        const val KEY_ROUND_ID = "round_id"
        const val KEY_KIND = "kind"

        fun reminderWorkName(reminderId: Long) = "reminder_$reminderId"
        fun roundWorkName(roundId: Long, kind: Int) = "round_${roundId}_$kind"
        fun appTag(applicationId: Long) = "app_$applicationId"

        private fun roundData(roundId: Long, kind: Int) =
            workDataOf(KEY_ROUND_ID to roundId, KEY_KIND to kind)

        /** 3 days before at 7 PM, the day before at 8 PM, and 2 hours before. */
        fun alertTime(interviewAt: Long, kind: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
            val date = Instant.ofEpochMilli(interviewAt).atZone(zone).toLocalDate()
            return when (kind) {
                InterviewAlertWorker.KIND_3_DAYS -> date.minusDays(3).atTime(19, 0).atZone(zone).toInstant().toEpochMilli()
                InterviewAlertWorker.KIND_1_DAY -> date.minusDays(1).atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
                else -> interviewAt - TimeUnit.HOURS.toMillis(2)
            }
        }
    }
}
