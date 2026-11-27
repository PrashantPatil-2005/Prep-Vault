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
import androidx.work.workDataOf
import com.prashant.prepvault.data.Interview
import com.prashant.prepvault.data.InterviewStatus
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

    // ---- Interview alerts: one-time work per interview per alert kind ----

    /**
     * Replaces all alerts for this interview. Unique names mean an edit overwrites the old
     * schedule; alerts whose time has already passed (or non-upcoming interviews) are cancelled.
     */
    fun scheduleInterview(interview: Interview) {
        val now = System.currentTimeMillis()
        InterviewAlertWorker.KINDS.forEach { kind ->
            val name = interviewWorkName(interview.id, kind)
            val at = alertTime(interview.dateTime, kind)
            if (interview.status != InterviewStatus.UPCOMING || at <= now) {
                work.cancelUniqueWork(name)
            } else {
                val request = OneTimeWorkRequestBuilder<InterviewAlertWorker>()
                    .setInitialDelay(at - now, TimeUnit.MILLISECONDS)
                    .setInputData(interviewData(interview.id, kind))
                    .addTag(TAG_INTERVIEW)
                    .build()
                work.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
            }
        }
    }

    fun cancelInterview(interviewId: Long) {
        InterviewAlertWorker.KINDS.forEach { work.cancelUniqueWork(interviewWorkName(interviewId, it)) }
    }

    /** After a backup import: drop every interview alert and schedule the imported ones. */
    fun rescheduleAllInterviews(interviews: List<Interview>) {
        work.cancelAllWorkByTag(TAG_INTERVIEW)
        interviews.forEach(::scheduleInterview)
    }

    // ---- Hidden debug: fire each notification once, 1 minute from now ----

    fun debugDaily() = debugEnqueue(DailyOneLinerWorker::class.java, workDataOf(KEY_DEBUG to true))
    fun debugDsa() = debugEnqueue(DsaReminderWorker::class.java, workDataOf(KEY_DEBUG to true))
    fun debugInterview(interviewId: Long) = debugEnqueue(
        InterviewAlertWorker::class.java,
        interviewData(interviewId, InterviewAlertWorker.KIND_DEBUG),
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
        const val TAG_INTERVIEW = "interview_alert"
        const val KEY_DEBUG = "debug"
        const val KEY_INTERVIEW_ID = "interview_id"
        const val KEY_KIND = "kind"

        fun interviewWorkName(interviewId: Long, kind: Int) = "interview_${interviewId}_$kind"

        private fun interviewData(interviewId: Long, kind: Int) =
            workDataOf(KEY_INTERVIEW_ID to interviewId, KEY_KIND to kind)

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
