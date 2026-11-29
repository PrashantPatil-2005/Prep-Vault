package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadinessTest {
    private val dsa = Subject(1, "DSA")
    private val os = Subject(2, "OS")
    private val cn = Subject(4, "CN")

    private fun t(subject: Long, confidence: Int) =
        Topic(subjectId = subject, title = "t", oneLiner = "x", confidence = confidence)

    private fun p(confidence: Int) = Problem(title = "p", confidence = confidence, solved = true)

    @Test fun nothingRated_hasNoPercent() {
        val r = Readiness.of(listOf(os), emptyList(), listOf(p(5)))
        assertNull(r.percent)
        assertEquals(listOf("OS"), r.emptySubjects)
    }

    @Test fun scaleRunsFromZeroToHundred() {
        assertEquals(0, Readiness.of(listOf(os), listOf(t(2, 1)), emptyList()).percent)
        assertEquals(100, Readiness.of(listOf(os), listOf(t(2, 5)), emptyList()).percent)
        assertEquals(50, Readiness.of(listOf(os), listOf(t(2, 3)), emptyList()).percent)
    }

    @Test fun toSolveProblemsDoNotCount() {
        val r = Readiness.of(listOf(dsa), emptyList(), listOf(Problem(title = "p")))
        assertNull(r.percent)
        assertEquals(listOf("DSA"), r.emptySubjects)
    }

    @Test fun problemsCountOnlyWhenDsaIsAFocus_andOtherSubjectsAreIgnored() {
        val r = Readiness.of(listOf(dsa, cn), listOf(t(2, 1)), listOf(p(2), p(4)))
        assertEquals(2, r.items)
        assertEquals(1, r.weak)
        assertEquals(50, r.percent)
        assertEquals(listOf("CN"), r.emptySubjects)
    }
}
