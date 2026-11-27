package com.prashant.prepvault.notify

import android.content.Context

/** Notification times, kept in plain SharedPreferences (no extra dependency). */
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

    private companion object {
        const val KEY_DAILY_H = "daily_hour"
        const val KEY_DAILY_M = "daily_minute"
        const val KEY_DSA_H = "dsa_hour"
        const val KEY_DSA_M = "dsa_minute"
    }
}
