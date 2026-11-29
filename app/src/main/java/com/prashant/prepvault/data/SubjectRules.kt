package com.prashant.prepvault.data

/** Pure rules for user-added subjects, so they can be unit-tested. */
object SubjectRules {
    const val MAX_NAME_LENGTH = 40

    /** DSA is found by name to pull problems into revision, so it can't be renamed or deleted. */
    fun isLocked(name: String): Boolean = name.equals("DSA", ignoreCase = true)

    /** Trimmed, with runs of spaces collapsed. */
    fun clean(name: String): String = name.trim().replace(Regex("\\s+"), " ")

    /** Why [name] can't be added, or null if it can. Names are unique ignoring case. */
    fun nameError(name: String, existing: Collection<String>): String? {
        val cleaned = clean(name)
        return when {
            cleaned.isEmpty() -> "Enter a name"
            cleaned.length > MAX_NAME_LENGTH -> "Keep it under $MAX_NAME_LENGTH characters"
            existing.any { it.equals(cleaned, ignoreCase = true) } -> "That subject already exists"
            else -> null
        }
    }
}
