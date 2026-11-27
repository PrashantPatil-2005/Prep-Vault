package com.prashant.prepvault.ui.settings

import com.prashant.prepvault.data.Reminder
import com.prashant.prepvault.data.ReminderSchedule
import com.prashant.prepvault.data.RepeatType
import com.prashant.prepvault.ui.components.formatTime
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("EEE d MMM")
private val nextFormat = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a")

fun reminderTime(minutes: Int): String = formatTime(minutes / 60 % 24, minutes % 60)

fun shortDayName(day: DayOfWeek): String = day.getDisplayName(TextStyle.SHORT, Locale.getDefault())

private fun day(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dayFormat)

/** "Every day 8:30 AM", "Every Mon, Wed 8:00 PM", "Every 3 days from Tue 1 Dec 9:00 AM", "Once on Tue 1 Dec 9:00 AM". */
fun reminderSummary(r: Reminder): String {
    val time = reminderTime(r.timeMinutes)
    return when (r.repeatType) {
        RepeatType.ONCE -> "Once on ${day(r.startDate)} $time"
        RepeatType.WEEKDAYS -> {
            val days = DayOfWeek.entries.filter { ReminderSchedule.isSet(r.weekdaysMask, it) }
            when (days.size) {
                0 -> "No days picked"
                7 -> "Every day $time"
                else -> "Every ${days.joinToString(", ") { shortDayName(it) }} $time"
            }
        }
        RepeatType.EVERY_N_DAYS ->
            if (r.intervalDays == 1) "Every day $time" else "Every ${r.intervalDays} days from ${day(r.startDate)} $time"
        else -> "Every day $time"
    }
}

/** "Next: Sat 28 Nov, 8:30 AM", "Off", or "No upcoming time" (e.g. a ONCE reminder in the past). */
fun reminderNext(r: Reminder, now: Long = System.currentTimeMillis()): String {
    if (!r.enabled) return "Off"
    val next = ReminderSchedule.nextOccurrence(r, now) ?: return "No upcoming time"
    return "Next: " + Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault()).format(nextFormat)
}
