package com.prashant.prepvault.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.prashant.prepvault.MainActivity
import com.prashant.prepvault.R

/** Where a notification tap should land. Carried as Intent extras into MainActivity. */
data class DeepLink(val destination: String, val id: Long = 0) {
    companion object {
        const val HOME = "home"
        const val TOPIC = "topic"
        const val SUBJECT = "subject"
        /** id = application id: opens the application detail. */
        const val APPLICATION = "application"
        const val DSA_DUE = "dsa_due"
        const val SETTINGS = "settings"
        /** id = application id. */
        const val REVISE_APPLICATION = "revise_application"

        private const val EXTRA_DEST = "com.prashant.prepvault.DEST"
        private const val EXTRA_ID = "com.prashant.prepvault.ID"

        fun from(intent: Intent?): DeepLink? {
            val dest = intent?.getStringExtra(EXTRA_DEST) ?: return null
            return DeepLink(dest, intent.getLongExtra(EXTRA_ID, 0))
        }

        fun intent(context: Context, link: DeepLink): Intent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_DEST, link.destination)
                putExtra(EXTRA_ID, link.id)
            }
    }
}

object NotificationHelper {
    const val CHANNEL_DAILY = "daily_one_liner"
    const val CHANNEL_DSA = "dsa_reminder"
    const val CHANNEL_INTERVIEW = "interview_alerts"
    const val CHANNEL_CUSTOM = "custom_reminders"
    const val CHANNEL_BACKUP = "backup_status"
    /** Reminders use 100+, round alerts 1000+. */
    const val ID_BACKUP = 3

    /** One notification slot per reminder. */
    fun reminderNotificationId(reminderId: Long): Int = (100 + reminderId).toInt()

    /** One notification slot per round per alert kind. */
    fun roundNotificationId(roundId: Long, kind: Int): Int = (1_000 + roundId * 10 + kind).toInt()

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_DAILY, "Daily one-liner", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "One thing to remember, every morning"
                },
                NotificationChannel(CHANNEL_DSA, "DSA reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Evening nudge when DSA problems are due"
                },
                NotificationChannel(CHANNEL_INTERVIEW, "Interview alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "3 days, 1 day and 2 hours before each scheduled round"
                },
                NotificationChannel(CHANNEL_CUSTOM, "Custom reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Reminders you create in Settings"
                },
                NotificationChannel(CHANNEL_BACKUP, "Backup problems", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Posted once when auto backup can't write"
                },
            )
        )
    }

    fun canPost(context: Context): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun post(
        context: Context,
        notificationId: Int,
        channel: String,
        title: String,
        text: String,
        link: DeepLink,
    ) {
        if (!canPost(context)) return
        createChannels(context)
        val pending = PendingIntent.getActivity(
            context,
            notificationId,
            DeepLink.intent(context, link),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_prepvault)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(
                if (channel == CHANNEL_INTERVIEW) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call; nothing to do.
        }
    }
}
