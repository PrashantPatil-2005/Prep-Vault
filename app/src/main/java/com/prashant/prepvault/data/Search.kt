package com.prashant.prepvault.data

/** Pure search over what is already in memory. Every word must appear somewhere, ignoring case. */
object Search {
    data class Results(
        val subjects: List<Subject> = emptyList(),
        val topics: List<Topic> = emptyList(),
        val problems: List<Problem> = emptyList(),
        val applications: List<ApplicationWithRounds> = emptyList(),
    ) {
        val isEmpty: Boolean get() = subjects.isEmpty() && topics.isEmpty() && problems.isEmpty() && applications.isEmpty()
    }

    fun matches(query: String, vararg fields: String): Boolean {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.isNotEmpty() && words.all { w -> fields.any { it.contains(w, ignoreCase = true) } }
    }

    fun run(
        query: String,
        subjects: List<Subject>,
        topics: List<Topic>,
        problems: List<Problem>,
        applications: List<ApplicationWithRounds>,
    ): Results = Results(
        subjects = subjects.filter { matches(query, it.name) },
        // Title hits first, then matches found only in the text.
        topics = topics.filter { matches(query, it.title, it.oneLiner, it.shortNotes) }
            .sortedWith(compareBy({ !matches(query, it.title) }, { it.title.lowercase() })),
        problems = problems.filter { matches(query, it.title, it.pattern, it.insight, it.platform) }
            .sortedWith(compareBy({ !matches(query, it.title) }, { it.title.lowercase() })),
        applications = applications.filter { a ->
            matches(
                query,
                a.application.company, a.application.role, a.application.notes,
                a.rounds.joinToString(" ") { "${it.name} ${it.notes}" },
            )
        },
    )
}
