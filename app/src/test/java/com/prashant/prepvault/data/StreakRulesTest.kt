package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StreakRulesTest {
    private val today = 20_000L
    private fun days(vararg ago: Int) = ago.map { StudyDay(today - it, 2) }

    @Test fun noHistory_isZero() = assertEquals(0, StreakRules.current(emptyList(), today))

    @Test fun countsConsecutiveDaysEndingToday() = assertEquals(3, StreakRules.current(days(0, 1, 2, 4), today))

    @Test fun yesterdayStillCounts_untilTodayEnds() = assertEquals(2, StreakRules.current(days(1, 2), today))

    @Test fun aMissedDayBreaksIt() = assertEquals(0, StreakRules.current(days(2, 3), today))

    @Test fun lastWeek_includesTodayAndSixDaysBefore() =
        assertEquals(6, StreakRules.lastWeek(days(0, 3, 6, 7, 30), today))

    @Test fun migrationTable_matchesExportedSchema() {
        val schema = File("schemas/com.prashant.prepvault.data.AppDatabase/5.json").readText()
        val exported = StudyDaysMigration.CREATE_TABLE.replace("`study_days`", "`\${TABLE_NAME}`")
        assertTrue("schemas/5.json must contain the migration's CREATE TABLE", schema.contains(exported))
    }
}
