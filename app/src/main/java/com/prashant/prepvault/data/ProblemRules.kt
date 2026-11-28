package com.prashant.prepvault.data

/** Pure rules for DSA problems (no database), so they can be unit-tested. */
object ProblemRules {

    /**
     * THE revision order for problems; every screen that queues problems goes through here.
     *
     * Due problems (due today or overdue) come first, then the ones not due yet. Inside each
     * group: lowest confidence, then earliest due date (unscheduled last). Ties on both are
     * broken by least recently reviewed, then id, so the result is stable.
     */
    fun queue(problems: List<Problem>, now: Long = System.currentTimeMillis()): List<Problem> =
        problems.sortedWith(
            compareBy<Problem> { !Spaced.isDue(it.nextReview, now) } // false (due) sorts first
                .thenBy { it.confidence }
                .thenBy { it.nextReview ?: Long.MAX_VALUE }
                .thenBy { it.lastReviewed ?: 0L }
                .thenBy { it.id },
        )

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
