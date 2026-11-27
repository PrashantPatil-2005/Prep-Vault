package com.prashant.prepvault.notify

import android.content.Context

/** Notification times and alert bookkeeping, kept in plain SharedPreferences (no extra dependency). */
class NotifyPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("notify", Context.MODE_PRIVATE)

    var dailyHour: Int
        get() = prefs.getInt(KEY_DAILY_H, 8)
        set(v) = prefs.edit().putInt(KEY_DAILY_H, v).apply()
    var dailyMinute: Int
        get() = prefs.getInt(KEY_DAILY_M, 30)
        set(v) = prefs.edit().putInt(KEY_DAILY_M, v).apply()
    var dsaHour: Int
        get() = prefs.getInt(KEY_DSA_H, 21)
        set(v) = prefs.edit().putInt(KEY_DSA_H, v).apply()
    var dsaMinute: Int
        get() = prefs.getInt(KEY_DSA_M, 0)
        set(v) = prefs.edit().putInt(KEY_DSA_M, v).apply()

    /** 1 = v1 interview alerts, 2 = v2 round alerts. See Reminders.migrateAlertsIfNeeded. */
    var alertsVersion: Int
        get() = prefs.getInt(KEY_ALERTS_VERSION, 1)
        set(v) = prefs.edit().putInt(KEY_ALERTS_VERSION, v).apply()

    private companion object {
        const val KEY_DAILY_H = "daily_hour"
        const val KEY_DAILY_M = "daily_minute"
        const val KEY_DSA_H = "dsa_hour"
        const val KEY_DSA_M = "dsa_minute"
        const val KEY_ALERTS_VERSION = "alerts_version"
    }
}
