package com.prashant.prepvault.data

/**
 * Study content written as plain text. Pure, unit-tested.
 *
 * ```
 * # Subject name
 * ## Topic title
 * The one-liner (first line under the title).
 * - note lines (optional)
 *
 * # Problems
 * Title | pattern | Easy/Medium/Hard | LeetCode slug or full link | insight
 * ```
 *
 * Importing only ever adds: anything whose title already exists is skipped.
 */
object ContentPack {
    data class PackTopic(val subject: String, val title: String, val oneLiner: String, val notes: String)

    data class PackProblem(
        val title: String,
        val pattern: String,
        val difficulty: Int,
        val link: String,
        val insight: String,
    )

    data class Parsed(val topics: List<PackTopic>, val problems: List<PackProblem>, val invalid: Int)

    /** What an import would add. */
    data class Plan(
        val newSubjects: List<String>,
        /** In study order: one topic from each subject in turn. */
        val topics: List<PackTopic>,
        val problems: List<PackProblem>,
        val duplicates: Int,
        val invalid: Int,
    ) {
        val isEmpty: Boolean get() = topics.isEmpty() && problems.isEmpty()
    }

    /** How many new topics become due per day, so an import doesn't pile up on tomorrow. */
    const val NEW_PER_DAY = 10

    private const val PROBLEMS_SECTION = "Problems"
    private const val LEETCODE = "https://leetcode.com/problems/"

    fun parse(text: String): Parsed {
        val topics = mutableListOf<PackTopic>()
        val problems = mutableListOf<PackProblem>()
        var invalid = 0
        var subject: String? = null
        var title: String? = null
        val body = mutableListOf<String>()

        fun closeTopic() {
            val name = title ?: return
            val lines = body.dropWhile { it.isBlank() }
            val oneLiner = lines.firstOrNull()?.trim().orEmpty()
            val owner = subject
            if (owner == null || owner == PROBLEMS_SECTION || name.isEmpty() || oneLiner.isEmpty()) {
                invalid++
            } else {
                topics += PackTopic(owner, name, oneLiner, lines.drop(1).joinToString("\n").trim())
            }
            title = null
            body.clear()
        }

        text.removePrefix("﻿").lineSequence().forEach { line ->
            when {
                line.startsWith("## ") -> {
                    closeTopic()
                    title = line.removePrefix("## ").trim()
                }
                line.startsWith("# ") -> {
                    closeTopic()
                    val name = line.removePrefix("# ").trim()
                    subject = if (name.equals(PROBLEMS_SECTION, ignoreCase = true)) PROBLEMS_SECTION else name
                }
                title != null -> body += line.trimEnd()
                line.isBlank() -> Unit
                subject == PROBLEMS_SECTION -> {
                    val problem = parseProblem(line)
                    if (problem == null) invalid++ else problems += problem
                }
                else -> invalid++
            }
        }
        closeTopic()
        return Parsed(topics, problems, invalid)
    }

    private fun parseProblem(line: String): PackProblem? {
        val parts = line.split("|", limit = 5).map { it.trim() }
        if (parts.size < 3 || parts[0].isEmpty()) return null
        val difficulty = when (parts[2].lowercase()) {
            "easy" -> Difficulty.EASY
            "medium" -> Difficulty.MEDIUM
            "hard" -> Difficulty.HARD
            else -> return null
        }
        val slug = parts.getOrElse(3) { "" }
        val link = when {
            slug.isEmpty() || slug.startsWith("http") -> slug
            else -> "$LEETCODE$slug/"
        }
        return PackProblem(parts[0], parts[1], difficulty, link, parts.getOrElse(4) { "" })
    }

    fun plan(
        parsed: Parsed,
        subjects: List<Subject>,
        topics: List<Topic>,
        problems: List<Problem>,
    ): Plan {
        val idByName = subjects.associate { it.name.lowercase() to it.id }
        val nameById = subjects.associate { it.id to it.name.lowercase() }
        val seenTopics = topics.mapTo(mutableSetOf()) { nameById[it.subjectId].orEmpty() to it.title.trim().lowercase() }
        val seenProblems = problems.mapTo(mutableSetOf()) { it.title.trim().lowercase() }
        var duplicates = 0
        var invalid = parsed.invalid

        val fresh = parsed.topics.filter { topic ->
            val subject = topic.subject.lowercase()
            when {
                subject !in idByName && SubjectRules.nameError(topic.subject, emptyList()) != null -> {
                    invalid++
                    false
                }
                !seenTopics.add(subject to topic.title.lowercase()) -> {
                    duplicates++
                    false
                }
                else -> true
            }
        }
        val freshProblems = parsed.problems.filter { problem ->
            seenProblems.add(problem.title.lowercase()).also { if (!it) duplicates++ }
        }
        val newSubjects = fresh.map { it.subject }.distinctBy { it.lowercase() }.filter { it.lowercase() !in idByName }
        return Plan(newSubjects, interleave(fresh), freshProblems, duplicates, invalid)
    }

    /** One from each subject in turn, keeping each subject's own order. */
    private fun interleave(topics: List<PackTopic>): List<PackTopic> {
        val groups = topics.groupBy { it.subject.lowercase() }.values.toList()
        val longest = groups.maxOfOrNull { it.size } ?: 0
        return (0 until longest).flatMap { i -> groups.mapNotNull { it.getOrNull(i) } }
    }

    /** Days from today until the topic at [index] in a plan is first due. The first batch: tomorrow. */
    fun dueInDays(index: Int): Long = 1L + index / NEW_PER_DAY
}
