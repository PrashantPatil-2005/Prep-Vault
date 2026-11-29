package com.prashant.prepvault.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentPackTest {
    private val sample = """
        # OS
        ## Deadlock
        Four conditions must hold.
        - one
        - two

        ## No one-liner

        # Problems
        Two Sum | Arrays | Easy | two-sum | Use a map
        Bad line
    """.trimIndent()

    private val subjects = listOf(Subject(id = 1, name = "OS"))

    @Test
    fun parsesTopicsAndProblems() {
        val parsed = ContentPack.parse(sample)
        assertEquals(
            listOf(ContentPack.PackTopic("OS", "Deadlock", "Four conditions must hold.", "- one\n- two")),
            parsed.topics,
        )
        assertEquals("https://leetcode.com/problems/two-sum/", parsed.problems.single().link)
        assertEquals(Difficulty.EASY, parsed.problems.single().difficulty)
        assertEquals(2, parsed.invalid)
    }

    @Test
    fun handlesWindowsLineEndingsAndByteOrderMark() {
        val parsed = ContentPack.parse("﻿# OS\r\n## A\r\nline\r\n")
        assertEquals("line", parsed.topics.single().oneLiner)
        assertEquals(0, parsed.invalid)
    }

    @Test
    fun planSkipsWhatExistsIgnoringCase() {
        val plan = ContentPack.plan(
            ContentPack.parse(sample),
            subjects,
            listOf(Topic(subjectId = 1, title = "DEADLOCK", oneLiner = "mine")),
            listOf(Problem(title = "two sum")),
        )
        assertTrue(plan.isEmpty)
        assertEquals(2, plan.duplicates)
        assertTrue(plan.newSubjects.isEmpty())
    }

    @Test
    fun planTakesOneTopicPerSubjectInTurn() {
        val text = "# os\n## a\nx\n## b\nx\n# New\n## c\nx\n"
        val plan = ContentPack.plan(ContentPack.parse(text), subjects, emptyList(), emptyList())
        assertEquals(listOf("a", "c", "b"), plan.topics.map { it.title })
        assertEquals(listOf("New"), plan.newSubjects)
    }

    @Test
    fun newTopicsAreSpreadOverDays() {
        assertEquals(1L, ContentPack.dueInDays(0))
        assertEquals(1L, ContentPack.dueInDays(ContentPack.NEW_PER_DAY - 1))
        assertEquals(2L, ContentPack.dueInDays(ContentPack.NEW_PER_DAY))
    }

    @Test
    fun importedProblemsStayOutOfRevisionUntilSolved() {
        val imported = Problem(title = "x")
        assertTrue(ProblemRules.isBacklog(imported))
        val solved = ProblemRules.scheduleIfSolved(imported.copy(solved = true), now = 0)
        assertFalse(ProblemRules.isBacklog(solved))
        assertEquals(Spaced.newItemNextReview(0), solved.nextReview)
        assertEquals(null, ProblemRules.scheduleIfSolved(imported).nextReview)
    }

    /** The packs shipped in the app must read cleanly. */
    @Test
    fun starterContentIsClean() {
        val files = File("src/main/assets/content").listFiles()!!.sorted()
        val parsed = files.map { ContentPack.parse(it.readText()) }
        files.zip(parsed).forEach { (file, pack) -> assertEquals(file.name, 0, pack.invalid) }

        val topics = parsed.flatMap { it.topics }
        val problems = parsed.flatMap { it.problems }
        val plan = ContentPack.plan(ContentPack.Parsed(topics, problems, 0), emptyList(), emptyList(), emptyList())
        assertEquals(0, plan.duplicates)
        assertEquals(75, problems.size)
        assertEquals(
            setOf("OS", "DBMS", "CN", "OOP", "System Design", "AI/ML", "DevOps", "DSA"),
            topics.map { it.subject }.toSet(),
        )
        topics.forEach { assertTrue(it.title, it.oneLiner.length <= 220 && it.notes.isNotBlank()) }
        problems.forEach { assertTrue(it.title, it.link.matches(Regex("https://leetcode.com/problems/[a-z0-9-]+/"))) }
    }
}
