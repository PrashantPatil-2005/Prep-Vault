package com.prashant.prepvault.backup

import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.Reminder
import com.prashant.prepvault.data.ReminderKind
import com.prashant.prepvault.data.RepeatType
import com.prashant.prepvault.data.RoundStatus
import com.prashant.prepvault.data.Subject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private val subjects = """[{"id":1,"name":"DSA","isTemplated":false},{"id":2,"name":"OS","isTemplated":false}]"""

    @Test fun v1_isConvertedWithMigrationMapping() {
        val v1 = """
            {"version":1,"exportedAt":1000,"subjects":$subjects,"topics":[],"problems":[],
             "interviews":[
               {"id":5,"company":"A","dateTime":2000,"round":"OA","status":0},
               {"id":6,"company":"B","dateTime":3000,"round":"HR","status":1},
               {"id":7,"company":"C","dateTime":4000,"round":"Managerial","status":2},
               {"id":8,"company":"D","dateTime":5000,"round":"Technical","status":3}],
             "interviewFocus":[{"interviewId":5,"subjectId":1}]}
        """.trimIndent()
        val b = BackupCodec.decode(v1)
        assertFalse(b.hasReminders)
        assertEquals(
            listOf(ApplicationStatus.IN_PROGRESS, ApplicationStatus.IN_PROGRESS, ApplicationStatus.OFFER, ApplicationStatus.REJECTED),
            b.applications.sortedBy { it.id }.map { it.status },
        )
        assertEquals(
            listOf(RoundStatus.SCHEDULED, RoundStatus.CLEARED, RoundStatus.CLEARED, RoundStatus.NOT_CLEARED),
            b.rounds.sortedBy { it.id }.map { it.status },
        )
        val r5 = b.rounds.first { it.id == 5L }
        assertEquals(5L, r5.applicationId)
        assertEquals("OA", r5.name)
        assertEquals(2000L, r5.dateTime)
        assertEquals(5L, b.applicationFocus.single().applicationId)
    }

    @Test fun v2_decodesWithoutReminders() {
        val v2 = """
            {"version":2,"exportedAt":1000,"subjects":$subjects,"topics":[],"problems":[],
             "applications":[{"id":1,"company":"A","role":"","status":0,"jdLink":"","notes":"","createdAt":1}],
             "rounds":[{"id":1,"applicationId":1,"position":0,"name":"OA","dateTime":null,"status":0,"notes":""}],
             "applicationFocus":[]}
        """.trimIndent()
        val b = BackupCodec.decode(v2)
        assertFalse(b.hasReminders)
        assertTrue(b.reminders.isEmpty())
        assertEquals(1, b.rounds.size)
    }

    @Test fun v3_roundTripKeepsReminders() {
        val original = Backup(
            exportedAt = 1000,
            subjects = listOf(Subject(1, "DSA")),
            topics = emptyList(), problems = emptyList(),
            applications = emptyList(), rounds = emptyList(), applicationFocus = emptyList(),
            reminders = listOf(
                Reminder(
                    id = 3, title = "Mock interview prep", kind = ReminderKind.CUSTOM_TEXT,
                    repeatType = RepeatType.WEEKDAYS, timeMinutes = 20 * 60, weekdaysMask = 0b0000101,
                    startDate = 0, linkType = 1, linkId = 1,
                ),
            ),
        )
        val b = BackupCodec.decode(BackupCodec.encode(original))
        assertTrue(b.hasReminders)
        assertEquals(original.reminders, b.reminders)
    }

    @Test(expected = IllegalArgumentException::class)
    fun newerVersion_isRejected() {
        BackupCodec.decode("""{"version":99,"exportedAt":1}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun garbage_isRejected() {
        BackupCodec.decode("not json")
    }
}
