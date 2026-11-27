package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderScheduleTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun at(y: Int, m: Int, d: Int, h: Int = 0, min: Int = 0): Long =
        LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()

    private fun reminder(
        repeat: Int,
        time: String,
        start: Long = at(2026, 1, 1),
        mask: Int = 0,
        interval: Int = 1,
        enabled: Boolean = true,
    ): Reminder {
        val (h, m) = time.split(":").map { it.toInt() }
        return Reminder(
            title = "t", repeatType = repeat, timeMinutes = h * 60 + m, weekdaysMask = mask,
            intervalDays = interval, startDate = start, enabled = enabled,
        )
    }

    private fun next(r: Reminder, now: Long) = ReminderSchedule.nextOccurrence(r, now, zone)

    private fun mask(vararg days: DayOfWeek) = days.fold(0) { acc, d -> acc or ReminderSchedule.bit(d) }

    // ---- ONCE ----

    @Test fun once_laterToday() =
        assertEquals(at(2026, 11, 27, 18, 0), next(reminder(RepeatType.ONCE, "18:00", start = at(2026, 11, 27)), at(2026, 11, 27, 9, 0)))

    @Test fun once_alreadyPassed_isNull() =
        assertNull(next(reminder(RepeatType.ONCE, "08:00", start = at(2026, 11, 27)), at(2026, 11, 27, 9, 0)))

    @Test fun once_futureDay() =
        assertEquals(at(2026, 12, 5, 7, 15), next(reminder(RepeatType.ONCE, "07:15", start = at(2026, 12, 5)), at(2026, 11, 27, 9, 0)))

    // ---- DAILY ----

    @Test fun daily_timeAheadToday() =
        assertEquals(at(2026, 11, 27, 20, 0), next(reminder(RepeatType.DAILY, "20:00"), at(2026, 11, 27, 9, 0)))

    @Test fun daily_timeAlreadyPassedToday_goesToTomorrow() =
        assertEquals(at(2026, 11, 28, 8, 30), next(reminder(RepeatType.DAILY, "08:30"), at(2026, 11, 27, 9, 0)))

    @Test fun daily_exactlyNow_goesToTomorrow() =
        assertEquals(at(2026, 11, 28, 9, 0), next(reminder(RepeatType.DAILY, "09:00"), at(2026, 11, 27, 9, 0)))

    @Test fun daily_acrossMonthAndYearEnd() =
        assertEquals(at(2027, 1, 1, 6, 0), next(reminder(RepeatType.DAILY, "06:00"), at(2026, 12, 31, 23, 0)))

    @Test fun daily_startInFuture_waitsForStart() =
        assertEquals(at(2026, 12, 10, 8, 0), next(reminder(RepeatType.DAILY, "08:00", start = at(2026, 12, 10)), at(2026, 11, 27, 9, 0)))

    @Test fun disabled_isNull() =
        assertNull(next(reminder(RepeatType.DAILY, "20:00", enabled = false), at(2026, 11, 27, 9, 0)))

    // ---- WEEKDAYS (2026-11-27 is a Friday) ----

    @Test fun weekdays_todayInMaskAndTimeAhead() =
        assertEquals(
            at(2026, 11, 27, 20, 0),
            next(reminder(RepeatType.WEEKDAYS, "20:00", mask = mask(DayOfWeek.FRIDAY)), at(2026, 11, 27, 9, 0)),
        )

    @Test fun weekdays_laterThisWeek() =
        assertEquals(
            at(2026, 11, 28, 10, 0), // Saturday
            next(reminder(RepeatType.WEEKDAYS, "10:00", mask = mask(DayOfWeek.MONDAY, DayOfWeek.SATURDAY)), at(2026, 11, 27, 9, 0)),
        )

    @Test fun weekdays_wrapsAroundToNextWeek() =
        // Wednesday 10:00, mask Mon + Wed at 09:00: Wednesday's slot passed -> next Monday.
        assertEquals(
            at(2026, 11, 30, 9, 0),
            next(reminder(RepeatType.WEEKDAYS, "09:00", mask = mask(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), at(2026, 11, 25, 10, 0)),
        )

    @Test fun weekdays_sundayToMonday() =
        assertEquals(
            at(2026, 11, 30, 8, 0),
            next(reminder(RepeatType.WEEKDAYS, "08:00", mask = mask(DayOfWeek.MONDAY)), at(2026, 11, 29, 22, 0)),
        )

    @Test fun weekly_sameDayTimePassed_isSevenDaysLater() =
        assertEquals(
            at(2026, 12, 4, 8, 0),
            next(reminder(RepeatType.WEEKDAYS, "08:00", mask = mask(DayOfWeek.FRIDAY)), at(2026, 11, 27, 9, 0)),
        )

    @Test fun weekdays_emptyMask_isNull() =
        assertNull(next(reminder(RepeatType.WEEKDAYS, "08:00", mask = 0), at(2026, 11, 27, 9, 0)))

    @Test fun weekdays_acrossMonthEnd() =
        // Mon 30 Nov 21:00, mask Tue -> Tue 1 Dec.
        assertEquals(
            at(2026, 12, 1, 7, 0),
            next(reminder(RepeatType.WEEKDAYS, "07:00", mask = mask(DayOfWeek.TUESDAY)), at(2026, 11, 30, 21, 0)),
        )

    // ---- EVERY_N_DAYS ----

    @Test fun everyN_acrossMonthEnd() =
        // Start 30 Jan, every 3 days: 30 Jan, 2 Feb, ...; now 31 Jan -> 2 Feb.
        assertEquals(
            at(2026, 2, 2, 9, 0),
            next(reminder(RepeatType.EVERY_N_DAYS, "09:00", start = at(2026, 1, 30), interval = 3), at(2026, 1, 31, 12, 0)),
        )

    @Test fun everyN_february_nonLeapYear() =
        // Start 27 Feb 2026, every 2 days: 27 Feb, 1 Mar (2026 has 28 days in Feb).
        assertEquals(
            at(2026, 3, 1, 9, 0),
            next(reminder(RepeatType.EVERY_N_DAYS, "09:00", start = at(2026, 2, 27), interval = 2), at(2026, 2, 27, 10, 0)),
        )

    @Test fun everyN_acrossYearEnd() =
        // Start 20 Dec 2026, every 5 days: 20, 25, 30 Dec, 4 Jan; now 31 Dec -> 4 Jan.
        assertEquals(
            at(2027, 1, 4, 18, 0),
            next(reminder(RepeatType.EVERY_N_DAYS, "18:00", start = at(2026, 12, 20), interval = 5), at(2026, 12, 31, 8, 0)),
        )

    @Test fun everyN_onMatchingDayTimeAhead() =
        assertEquals(
            at(2026, 11, 27, 20, 0),
            next(reminder(RepeatType.EVERY_N_DAYS, "20:00", start = at(2026, 11, 21), interval = 3), at(2026, 11, 27, 9, 0)),
        )

    @Test fun everyN_onMatchingDayTimePassed_addsN() =
        assertEquals(
            at(2026, 11, 30, 8, 0),
            next(reminder(RepeatType.EVERY_N_DAYS, "08:00", start = at(2026, 11, 21), interval = 3), at(2026, 11, 27, 9, 0)),
        )

    @Test fun everyN_startInFuture() =
        assertEquals(
            at(2026, 12, 15, 8, 0),
            next(reminder(RepeatType.EVERY_N_DAYS, "08:00", start = at(2026, 12, 15), interval = 4), at(2026, 11, 27, 9, 0)),
        )

    @Test fun everyN_zeroInterval_isNull() =
        assertNull(next(reminder(RepeatType.EVERY_N_DAYS, "08:00", interval = 0), at(2026, 11, 27, 9, 0)))
}
