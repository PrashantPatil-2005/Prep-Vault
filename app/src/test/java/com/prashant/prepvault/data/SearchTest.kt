package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {
    private val topics = listOf(
        Topic(id = 1, subjectId = 2, title = "Paging", oneLiner = "fixed frames, avoids deadlock of memory"),
        Topic(id = 2, subjectId = 2, title = "Deadlock", oneLiner = "four conditions"),
    )
    private val problems = listOf(Problem(id = 1, title = "Two Sum", pattern = "Hashing", insight = "store complements"))
    private val apps = listOf(
        ApplicationWithRounds(
            Application(id = 1, company = "Acme", role = "SDE"),
            listOf(Round(id = 1, applicationId = 1, position = 0, name = "System Design")),
        ),
    )

    private fun run(q: String) = Search.run(q, listOf(Subject(1, "DSA"), Subject(2, "OS")), topics, problems, apps)

    @Test fun blankQuery_findsNothing() = assertTrue(run("   ").isEmpty)

    @Test fun titleMatchesComeFirst() = assertEquals(listOf(2L, 1L), run("deadlock").topics.map { it.id })

    @Test fun everyWordMustAppear_anyField() {
        assertEquals(1, run("two hashing").problems.size)
        assertTrue(run("two graphs").problems.isEmpty())
    }

    @Test fun findsApplicationsByRoundNameAndSubjectsByName() {
        assertEquals(1, run("system design").applications.size)
        assertEquals("OS", run("os").subjects.single().name)
    }

    @Test fun matches_ignoresCase() {
        assertTrue(Search.matches("ACME", "acme corp"))
        assertFalse(Search.matches("zzz", "acme corp"))
    }
}
