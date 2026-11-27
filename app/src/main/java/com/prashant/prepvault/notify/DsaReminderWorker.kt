package com.prashant.prepvault.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.prashant.prepvault.PrepVaultApp

/** 9 PM: only posts when problems are due. Tap opens the DSA Due tab. */
class DsaReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = (applicationContext as PrepVaultApp).container.repository
        val debug = inputData.getBoolean(Reminders.KEY_DEBUG, false)
        val due = repository.dueProblemCount()
        if (due == 0 && !debug) return Result.success()
        val text = when (due) {
            0 -> "Nothing due right now (debug test)."
            1 -> "1 problem is due for revision. Ten minutes is enough."
            else -> "$due problems are due for revision. Knock out a few before bed."
        }
        NotificationHelper.post(
            applicationContext,
            NotificationHelper.ID_DSA,
            NotificationHelper.CHANNEL_DSA,
            title = "DSA revision",
            text = text,
            link = DeepLink(DeepLink.DSA_DUE),
        )
        return Result.success()
    }
}
