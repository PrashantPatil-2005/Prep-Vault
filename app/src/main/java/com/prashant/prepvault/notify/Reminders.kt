package com.prashant.prepvault.notify

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.prashant.prepvault.data.RoundFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** All WorkManager scheduling lives here. */
class Reminders(private val context: Context, private val prefs: NotifyPrefs) {
    private val work get() = WorkManager.getInstance(context)

    // ---- Daily one-liner and DSA reminder: 24 h periodic work aligned to the chosen time ----

    /** Called on every app start. KEEP leaves already-scheduled work alone. */
    fun ensureDailyScheduled() {
        scheduleDaily(ExistingPeriodicWorkPolicy.KEEP)
        scheduleDsa(ExistingPeriodicWorkPolicy.KEEP)
    }

    /** Called after the user changes a time in Settings: re-align to the new time. */
    fun rescheduleDaily() {
        scheduleDaily(ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE)
        scheduleDsa(ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE)
    }

    private fun scheduleDaily(policy: ExistingPeriodicWorkPolicy) {
        val request = PeriodicWorkRequestBuilder<DailyOneLinerWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntil(prefs.dailyHour, prefs.dailyMinute), TimeUnit.MILLISECONDS)
            .build()
        work.enqueueUniquePeriodicWork(WORK_DAILY, policy, request)
    }

    private fun scheduleDsa(policy: ExistingPeriodicWorkPolicy) {
        val request = PeriodicWorkRequestBuilder<DsaReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntil(prefs.dsaHour, prefs.dsaMinute), TimeUnit.MILLISECONDS)
            .build()
        work.enqueueUniquePeriodicWork(WORK_DSA, policy, request)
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
    fun migrateAlertsIfNeeded(loadStates: suspend () -> List<RoundFlow.State>, scope: kotlinx.coroutines.CoroutineScope) {
        if (prefs.alertsVersion >= ALERTS_VERSION) return
        scope.launch {
            work.cancelAllWorkByTag(LEGACY_TAG_INTERVIEW).await()
            resyncAll(loadStates())
            prefs.alertsVersion = ALERTS_VERSION
        }
    }

    // ---- Hidden debug: fire each notification once, 1 minute from now ----

    fun debugDaily() = debugEnqueue(DailyOneLinerWorker::class.java, workDataOf(KEY_DEBUG to true))
    fun debugDsa() = debugEnqueue(DsaReminderWorker::class.java, workDataOf(KEY_DEBUG to true))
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
        const val WORK_DAILY = "daily_one_liner"
        const val WORK_DSA = "dsa_reminder"
        const val TAG_ROUND = "round_alert"
        /** v1 tag, only used to cancel leftovers after the upgrade. */
        const val LEGACY_TAG_INTERVIEW = "interview_alert"
        const val ALERTS_VERSION = 2
        const val KEY_DEBUG = "debug"
        const val KEY_ROUND_ID = "round_id"
        const val KEY_KIND = "kind"

        fun roundWorkName(roundId: Long, kind: Int) = "round_${roundId}_$kind"
        fun appTag(applicationId: Long) = "app_$applicationId"

        private fun roundData(roundId: Long, kind: Int) =
            workDataOf(KEY_ROUND_ID to roundId, KEY_KIND to kind)

        /** Millis until the next occurrence of hour:minute (today if still ahead, else tomorrow). */
        fun delayUntil(hour: Int, minute: Int, now: ZonedDateTime = ZonedDateTime.now()): Long {
            var next = now.with(LocalTime.of(hour, minute)).withSecond(0).withNano(0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            return next.toInstant().toEpochMilli() - now.toInstant().toEpochMilli()
        }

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
