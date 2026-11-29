package com.prashant.prepvault.data

/** What to study first: anything rated 1 or 2. Pure, unit-tested. */
object WeakSpots {
    const val MAX_CONFIDENCE = 2

    data class Item(
        val id: Long,
        val title: String,
        val confidence: Int,
        val isProblem: Boolean,
        val lastReviewed: Long?,
    )

    fun topics(all: List<Topic>): List<Topic> =
        all.filter { it.confidence <= MAX_CONFIDENCE }
            .sortedWith(compareBy<Topic> { it.confidence }.thenBy { it.lastReviewed ?: 0L }.thenBy { it.id })

    fun problems(all: List<Problem>): List<Problem> = all.filter { it.confidence <= MAX_CONFIDENCE }

    /** Mixed list for Home: weakest first, then least recently reviewed. */
    fun list(topics: List<Topic>, problems: List<Problem>): List<Item> =
        (
            topics(topics).map { Item(it.id, it.title, it.confidence, false, it.lastReviewed) } +
                problems(problems).map { Item(it.id, it.title, it.confidence, true, it.lastReviewed) }
            )
            .sortedWith(compareBy<Item> { it.confidence }.thenBy { it.lastReviewed ?: 0L }.thenBy { it.title.lowercase() })
}
