package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeakSpotsTest {
    private fun t(id: Long, confidence: Int, last: Long? = null) =
        Topic(id = id, subjectId = 1, title = "t$id", oneLiner = "x", confidence = confidence, lastReviewed = last)

    private fun p(id: Long, confidence: Int, last: Long? = null) =
        Problem(id = id, title = "p$id", confidence = confidence, lastReviewed = last)

    @Test fun onlyOneAndTwoCount() {
        assertTrue(WeakSpots.list(listOf(t(1, 3), t(2, 5)), listOf(p(1, 4))).isEmpty())
        assertEquals(2, WeakSpots.list(listOf(t(1, 2)), listOf(p(1, 1))).size)
    }

    @Test fun weakestFirst_thenLeastRecentlyReviewed_mixingBothKinds() = assertEquals(
        listOf("p1", "t2", "p2", "t1"),
        WeakSpots.list(listOf(t(1, 2, last = 900), t(2, 2)), listOf(p(1, 1), p(2, 2, last = 100))).map { it.title },
    )
}
