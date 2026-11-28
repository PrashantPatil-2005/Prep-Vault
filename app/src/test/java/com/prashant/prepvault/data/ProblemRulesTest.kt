package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProblemRulesTest {

    private fun p(id: Long, confidence: Int, nextReview: Long?, lastReviewed: Long? = null) =
        Problem(id = id, title = "p$id", confidence = confidence, nextReview = nextReview, lastReviewed = lastReviewed)

    private fun order(vararg problems: Problem) = problems.toList().sortedWith(ProblemRules.revisionOrder).map { it.id }

    // ---- Queue ordering ----

    @Test fun lowestConfidenceComesFirst_evenIfDueLater() =
        assertEquals(listOf(2L, 1L), order(p(1, confidence = 4, nextReview = 100), p(2, confidence = 1, nextReview = 900)))

    @Test fun sameConfidence_earliestDueDateFirst() =
        assertEquals(listOf(2L, 1L), order(p(1, 3, nextReview = 900), p(2, 3, nextReview = 100)))

    @Test fun sameConfidence_unscheduledGoesLast() =
        assertEquals(listOf(2L, 1L), order(p(1, 3, nextReview = null), p(2, 3, nextReview = 900)))

    @Test fun fullTie_leastRecentlyReviewedThenId() =
        assertEquals(
            listOf(3L, 1L, 2L),
            order(p(2, 3, 100, lastReviewed = 50), p(1, 3, 100, lastReviewed = 50), p(3, 3, 100, lastReviewed = null)),
        )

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
