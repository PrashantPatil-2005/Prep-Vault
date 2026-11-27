package com.prashant.prepvault.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure schedule math for reminders. No Android, no database.
 *
 * A reminder fires at [Reminder.timeMinutes] (local time) on the days its repeat rule allows,
 * never before [Reminder.startDate]'s day. "Next occurrence" is strictly after `now`, so a time
 * that already passed today moves to the next allowed day.
 */
object ReminderSchedule {

    /** Next fire time in epoch millis, or null if the reminder will never fire again. */
    fun nextOccurrence(reminder: Reminder, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (!reminder.enabled) return null
        val time = LocalTime.of(reminder.timeMinutes / 60 % 24, reminder.timeMinutes % 60)
        val startDay = Instant.ofEpochMilli(reminder.startDate).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val firstDay = if (startDay.isAfter(today)) startDay else today

        fun at(day: LocalDate): Long = day.atTime(time).atZone(zone).toInstant().toEpochMilli()

        return when (reminder.repeatType) {
            RepeatType.ONCE -> at(startDay).takeIf { it > now }

            RepeatType.DAILY -> {
                val t = at(firstDay)
                if (t > now) t else at(firstDay.plusDays(1))
            }

            RepeatType.WEEKDAYS -> {
                val mask = reminder.weekdaysMask and ALL_DAYS
                if (mask == 0) return null
                // At most 8 days ahead: today (if the time is still ahead) through the same weekday next week.
                (0L..7L).asSequence()
                    .map { firstDay.plusDays(it) }
                    .filter { isSet(mask, it.dayOfWeek) }
                    .map(::at)
                    .firstOrNull { it > now }
            }

            RepeatType.EVERY_N_DAYS -> {
                val n = reminder.intervalDays.toLong()
                if (n < 1) return null
                val offset = firstDay.toEpochDay() - startDay.toEpochDay() // >= 0
                var day = startDay.plusDays(((offset + n - 1) / n) * n)    // first multiple of n on/after firstDay
                if (at(day) <= now) day = day.plusDays(n)
                at(day)
            }

            else -> null
        }
    }

    const val ALL_DAYS = 0b111_1111

    /** Bit for a weekday: Monday = bit 0 ... Sunday = bit 6. */
    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun isSet(mask: Int, day: DayOfWeek): Boolean = mask and bit(day) != 0

    /** Start of the local day containing [millis]. */
    fun startOfDay(millis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
}
