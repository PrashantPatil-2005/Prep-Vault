package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ProfileRulesTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun at(day: Int, hour: Int = 0) =
        LocalDateTime.of(2026, 11, day, hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test fun nameIsRequiredAndLimited() {
        assertFalse(ProfileRules.isValidName("   "))
        assertTrue(ProfileRules.isValidName("Asha"))
        assertFalse(ProfileRules.isValidName("a".repeat(41)))
    }

    @Test fun firstName_isTheFirstWord() = assertEquals("Asha", ProfileRules.firstName("  Asha Rao "))

    @Test fun goalText_countsWholeDaysRegardlessOfTime() {
        assertEquals("1 day to your goal", ProfileRules.goalText(at(29), at(28, 23), zone))
        assertEquals("12 days to your goal", ProfileRules.goalText(at(29), at(17, 1), zone))
        assertEquals("Goal date is today", ProfileRules.goalText(at(29), at(29, 18), zone))
        assertEquals("Goal date has passed", ProfileRules.goalText(at(28), at(29, 1), zone))
    }
}
