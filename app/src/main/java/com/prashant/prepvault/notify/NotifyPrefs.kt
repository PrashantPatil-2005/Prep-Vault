package com.prashant.prepvault.notify

import android.content.Context

/** Notification bookkeeping, kept in plain SharedPreferences (no extra dependency). */
class NotifyPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("notify", Context.MODE_PRIVATE)

    /**
     * v1/v2 stored the daily one-liner and DSA times here. Read once by Reminders.startReminders
     * to carry them into the built-in reminders, then cleared. Null = never customised.
     */
    val legacyDailyMinutes: Int?
        get() = legacyMinutes(KEY_DAILY_H, KEY_DAILY_M)
    val legacyDsaMinutes: Int?
        get() = legacyMinutes(KEY_DSA_H, KEY_DSA_M)

    fun clearLegacyTimes() {
        prefs.edit().remove(KEY_DAILY_H).remove(KEY_DAILY_M).remove(KEY_DSA_H).remove(KEY_DSA_M).apply()
    }

    private fun legacyMinutes(hourKey: String, minuteKey: String): Int? =
        if (prefs.contains(hourKey) || prefs.contains(minuteKey)) {
            prefs.getInt(hourKey, 0) * 60 + prefs.getInt(minuteKey, 0)
        } else {
            null
        }

    /** 1 = v1 interview alerts, 2 = v2 round alerts. See Reminders.migrateAlertsIfNeeded. */
    var alertsVersion: Int
        get() = prefs.getInt(KEY_ALERTS_VERSION, 1)
        set(v) = prefs.edit().putInt(KEY_ALERTS_VERSION, v).apply()

    /** < 3 = old periodic daily/DSA workers; 3 = reminders table. See Reminders.startReminders. */
    var remindersVersion: Int
        get() = prefs.getInt(KEY_REMINDERS_VERSION, 1)
        set(v) = prefs.edit().putInt(KEY_REMINDERS_VERSION, v).commit().let { }

    private companion object {
        const val KEY_DAILY_H = "daily_hour"
        const val KEY_DAILY_M = "daily_minute"
        const val KEY_DSA_H = "dsa_hour"
        const val KEY_DSA_M = "dsa_minute"
        const val KEY_ALERTS_VERSION = "alerts_version"
        const val KEY_REMINDERS_VERSION = "reminders_version"
    }
}
