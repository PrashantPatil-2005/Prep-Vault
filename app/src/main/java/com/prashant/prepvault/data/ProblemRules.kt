package com.prashant.prepvault.data

/** Pure rules for DSA problems (no database), so they can be unit-tested. */
object ProblemRules {

    /**
     * Revision order for problems: lowest confidence first, then earliest due date
     * (unscheduled last), then least recently reviewed, then id for a stable result.
     */
    val revisionOrder: Comparator<Problem> =
        compareBy<Problem> { it.confidence }
            .thenBy { it.nextReview ?: Long.MAX_VALUE }
            .thenBy { it.lastReviewed ?: 0L }
            .thenBy { it.id }

    /** "Got it" / "Shaky": same stage, date and confidence rules as topics. */
    fun reviewed(problem: Problem, gotIt: Boolean, now: Long = System.currentTimeMillis()): Problem {
        val r = if (gotIt) Spaced.gotIt(problem.stage, problem.confidence, now) else Spaced.shaky(problem.confidence, now)
        return problem.copy(
            stage = r.stage,
            nextReview = r.nextReview,
            confidence = r.confidence,
            lastReviewed = r.lastReviewed,
        )
    }
}
