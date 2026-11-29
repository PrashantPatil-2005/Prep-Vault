package com.prashant.prepvault.data

/** Turns pasted lines of "Title - one-liner" into topics to add. Pure, unit-tested. */
object QuickAdd {
    data class Entry(val title: String, val oneLiner: String)

    data class Result(
        val entries: List<Entry>,
        /** Non-blank lines with no separator or an empty side. */
        val invalid: Int,
        /** Titles already in the subject or repeated in the paste. */
        val duplicates: Int,
    )

    /** First " - ", en/em dash or " | " on the line. Spaces are required, so "two-phase" stays whole. */
    private val separator = Regex("\\s+[-–—|]\\s+")

    /** "- ", "* ", "• " or "12. " at the start of a pasted list line. */
    private val bullet = Regex("^\\s*(?:[-*•]|\\d+[.)])\\s+")

    fun parse(text: String, existingTitles: Collection<String> = emptyList()): Result {
        val seen = existingTitles.map { it.trim().lowercase() }.toMutableSet()
        val entries = mutableListOf<Entry>()
        var invalid = 0
        var duplicates = 0
        text.lineSequence().filter { it.isNotBlank() }.forEach { raw ->
            val parts = raw.replaceFirst(bullet, "").trim().split(separator, limit = 2)
            val title = parts[0].trim()
            val oneLiner = parts.getOrNull(1)?.trim().orEmpty()
            when {
                title.isEmpty() || oneLiner.isEmpty() -> invalid++
                !seen.add(title.lowercase()) -> duplicates++
                else -> entries += Entry(title, oneLiner)
            }
        }
        return Result(entries, invalid, duplicates)
    }
}
