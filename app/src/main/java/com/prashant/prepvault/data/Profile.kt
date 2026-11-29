package com.prashant.prepvault.data

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId

/** The single local user. No account, never leaves the phone except inside a backup file. */
@Serializable
data class Profile(
    val name: String,
    /** College or current company. */
    val organisation: String = "",
    val targetRole: String = "",
    /** Start of the local day, epoch millis. */
    val goalDate: Long? = null,
)

object ProfileRules {
    const val MAX_NAME_LENGTH = 40

    fun isValidName(name: String): Boolean = name.trim().length in 1..MAX_NAME_LENGTH

    /** First word, for the Home greeting. */
    fun firstName(name: String): String = name.trim().substringBefore(' ')

    /** Whole days from today to the goal date: 0 = today, negative = passed. */
    fun daysToGoal(goalDate: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Long {
        fun day(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay()
        return day(goalDate) - day(now)
    }

    fun goalText(goalDate: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String =
        when (val days = daysToGoal(goalDate, now, zone)) {
            0L -> "Goal date is today"
            1L -> "1 day to your goal"
            in 2..Long.MAX_VALUE -> "$days days to your goal"
            else -> "Goal date has passed"
        }
}
