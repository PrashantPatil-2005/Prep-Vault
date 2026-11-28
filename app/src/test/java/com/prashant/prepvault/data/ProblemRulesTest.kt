package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProblemRulesTest {

    private fun p(id: Long, confidence: Int, nextReview: Long?, lastReviewed: Long? = null) =
        Problem(id = id, title = "p$id", confidence = confidence, nextReview = nextReview, lastReviewed = lastReviewed)

    // A fixed "now"; review dates are built relative to it so the tests work in any time zone.
    private val now = 1_795_800_000_000L
    private val overdue = Spaced.startOfDay(-5, now)
    private val yesterday = Spaced.startOfDay(-1, now)
    private val today = Spaced.today(now)
    private val tomorrow = Spaced.tomorrow(now)
    private val nextWeek = Spaced.startOfDay(7, now)

    private fun order(vararg problems: Problem) = ProblemRules.queue(problems.toList(), now).map { it.id }

    // ---- Queue ordering ----

    @Test fun dueComesBeforeNotDue_evenWhenNotDueIsWeaker() =
        assertEquals(listOf(2L, 1L), order(p(1, confidence = 1, nextReview = tomorrow), p(2, confidence = 5, nextReview = today)))

    @Test fun mixed_dueGroupThenNotDueGroup_eachByConfidenceThenDate() =
        assertEquals(
            listOf(4L, 3L, 2L, 1L, 6L, 5L, 7L),
            order(
                p(1, confidence = 4, nextReview = overdue),   // due
                p(2, confidence = 2, nextReview = today),     // due, same confidence as 3, later date
                p(3, confidence = 2, nextReview = yesterday), // due
                p(4, confidence = 1, nextReview = today),     // due, weakest
                p(5, confidence = 3, nextReview = tomorrow),  // not due
                p(6, confidence = 1, nextReview = nextWeek),  // not due, weakest
                p(7, confidence = 3, nextReview = nextWeek),  // not due, same confidence as 5, later date
            ),
        )

    @Test fun equalConfidence_overdueBeforeDueToday() =
        assertEquals(listOf(2L, 3L, 1L), order(p(1, 3, today), p(2, 3, overdue), p(3, 3, yesterday)))

    @Test fun dueTodayIsDue_tomorrowIsNot() =
        assertEquals(listOf(2L, 1L), order(p(1, 3, nextReview = tomorrow), p(2, 3, nextReview = today)))

    @Test fun unscheduledIsNotDue_andFollowsDatedOnesOfSameConfidence() =
        assertEquals(listOf(3L, 2L, 1L), order(p(1, 3, nextReview = null), p(2, 3, nextReview = nextWeek), p(3, 5, today)))

    @Test fun tieOnConfidenceAndDate_leastRecentlyReviewedThenId() =
        assertEquals(
            listOf(3L, 1L, 2L),
            order(p(2, 3, today, lastReviewed = 50), p(1, 3, today, lastReviewed = 50), p(3, 3, today, lastReviewed = null)),
        )

    @Test fun tieOnBothKeys_inputOrderDoesNotMatter() {
        val a = p(1, 2, today)
        val b = p(2, 2, today)
        assertEquals(order(a, b), order(b, a))
        assertEquals(listOf(1L, 2L), order(b, a))
    }

    // ---- Got it / Shaky ----

    @Test fun gotIt_raisesConfidenceAndStage() {
        val r = ProblemRules.reviewed(p(1, 3, 0), gotIt = true, now = 1_000)
        assertEquals(4, r.confidence)
        assertEquals(1, r.stage)
        assertEquals(1_000L, r.lastReviewed)
    }

    @Test fun gotIt_stopsAtFive() = assertEquals(5, ProblemRules.reviewed(p(1, 5, 0), gotIt = true).confidence)

    @Test fun shaky_lowersConfidenceAndResetsStage() {
        val r = ProblemRules.reviewed(p(1, 3, 0).copy(stage = 3), gotIt = false)
        assertEquals(2, r.confidence)
        assertEquals(0, r.stage)
    }

    @Test fun shaky_stopsAtOne() = assertEquals(1, ProblemRules.reviewed(p(1, 1, 0), gotIt = false).confidence)

    // ---- v3 -> v4 migration defaults ----
    // These check the SQL and the exported schema. Running the SQL needs a device (upgrade test).

    @Test fun newProblem_defaultsToThree() = assertEquals(Spaced.DEFAULT_CONFIDENCE, Problem(title = "x").confidence)

    @Test fun migrationColumn_matchesExportedSchemaAndDefault() {
        val column = "`confidence` INTEGER NOT NULL DEFAULT ${Spaced.DEFAULT_CONFIDENCE}"
        assertEquals("ALTER TABLE `problems` ADD COLUMN $column", ProblemConfidenceMigration.ADD_COLUMN)
        val schema = File("schemas/com.prashant.prepvault.data.AppDatabase/4.json").readText()
        assertTrue("schemas/4.json problems table must declare $column", schema.contains(column))
    }
}
