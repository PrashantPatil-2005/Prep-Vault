package com.prashant.prepvault.data

/**
 * An unsaved confidence edit. Moving the slider only changes [pending]; the database is written
 * by [save] alone. Leaving the screen or tapping Cancel just drops the draft.
 */
data class ConfidenceDraft(val stored: Int, val pending: Int? = null) {
    /** What the slider shows. */
    val shown: Int get() = pending ?: stored
    val hasChange: Boolean get() = shown != stored

    fun moved(value: Int): ConfidenceDraft {
        val v = value.coerceIn(Spaced.MIN_CONFIDENCE, Spaced.MAX_CONFIDENCE)
        return copy(pending = v.takeIf { it != stored })
    }

    fun cancelled(): ConfidenceDraft = copy(pending = null)

    /** Calls [write] once with the new value, only if it differs from the stored one. */
    fun save(write: (Int) -> Unit) {
        if (hasChange) write(shown)
    }
}
