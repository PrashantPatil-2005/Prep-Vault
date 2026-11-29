package com.prashant.prepvault.data

import kotlin.math.roundToInt

/** How ready an application's focus subjects are, from confidence ratings. Pure, unit-tested. */
data class Readiness(
    /** 0..100, or null when there is nothing rated yet. All 1s = 0, all 5s = 100. */
    val percent: Int?,
    val items: Int,
    /** Items rated 1 or 2. */
    val weak: Int,
    /** Focus subjects with nothing to revise. */
    val emptySubjects: List<String>,
) {
    companion object {
        fun of(focus: List<Subject>, topics: List<Topic>, problems: List<Problem>): Readiness {
            val empty = mutableListOf<String>()
            val ratings = mutableListOf<Int>()
            focus.forEach { subject ->
                val own = topics.filter { it.subjectId == subject.id }.map { it.confidence } +
                    // Problems belong to DSA, the same rule revision uses.
                    if (subject.name == "DSA") {
                        problems.filterNot(ProblemRules::isBacklog).map { it.confidence }
                    } else {
                        emptyList()
                    }
                if (own.isEmpty()) empty += subject.name
                ratings += own
            }
            val percent = ratings.takeIf { it.isNotEmpty() }?.let {
                ((it.average() - Spaced.MIN_CONFIDENCE) * 100 / (Spaced.MAX_CONFIDENCE - Spaced.MIN_CONFIDENCE)).roundToInt()
            }
            return Readiness(percent, ratings.size, ratings.count { it <= WeakSpots.MAX_CONFIDENCE }, empty)
        }
    }
}
