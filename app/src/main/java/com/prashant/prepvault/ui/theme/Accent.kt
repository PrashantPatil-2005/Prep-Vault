package com.prashant.prepvault.ui.theme

import androidx.compose.ui.graphics.Color
import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.RoundStatus
import com.prashant.prepvault.data.TopicStatus

/**
 * One hue in a given theme. [color] is for text, icons and bars on the page;
 * [container] with [onContainer] is for tags, avatars and tinted cards.
 */
data class AccentColors(val color: Color, val container: Color, val onContainer: Color)

enum class Accent(val light: AccentColors, val dark: AccentColors) {
    INDIGO(
        AccentColors(Color(0xFF4338CA), Color(0xFFE2DFFF), Color(0xFF17125C)),
        AccentColors(Color(0xFFC3C0FF), Color(0xFF35309A), Color(0xFFE2DFFF)),
    ),
    TEAL(
        AccentColors(Color(0xFF00696B), Color(0xFFBDF1F0), Color(0xFF002021)),
        AccentColors(Color(0xFF6FE0E0), Color(0xFF004F51), Color(0xFFBDF1F0)),
    ),
    ORANGE(
        AccentColors(Color(0xFF9A4600), Color(0xFFFFDCC6), Color(0xFF321300)),
        AccentColors(Color(0xFFFFB786), Color(0xFF753400), Color(0xFFFFDCC6)),
    ),
    PINK(
        AccentColors(Color(0xFFA93A73), Color(0xFFFFD8E7), Color(0xFF3D0025)),
        AccentColors(Color(0xFFFFAFD2), Color(0xFF872159), Color(0xFFFFD8E7)),
    ),
    GREEN(
        AccentColors(Color(0xFF1B6C30), Color(0xFFC3EFC4), Color(0xFF002108)),
        AccentColors(Color(0xFF8CD893), Color(0xFF00531F), Color(0xFFC3EFC4)),
    ),
    BLUE(
        AccentColors(Color(0xFF00629D), Color(0xFFCFE5FF), Color(0xFF001D34)),
        AccentColors(Color(0xFF99CBFF), Color(0xFF004A78), Color(0xFFCFE5FF)),
    ),
    VIOLET(
        AccentColors(Color(0xFF7B3FB5), Color(0xFFF1DBFF), Color(0xFF2D0050)),
        AccentColors(Color(0xFFDEB7FF), Color(0xFF62259B), Color(0xFFF1DBFF)),
    ),
    AMBER(
        AccentColors(Color(0xFF7A5900), Color(0xFFFFDEA0), Color(0xFF261A00)),
        AccentColors(Color(0xFFF9BC4A), Color(0xFF5C4200), Color(0xFFFFDEA0)),
    ),
    RED(
        AccentColors(Color(0xFFBA1A1A), Color(0xFFFFDAD6), Color(0xFF410002)),
        AccentColors(Color(0xFFFFB4AB), Color(0xFF93000A), Color(0xFFFFDAD6)),
    ),
    ;

    companion object {
        /** Hues that only mean "which one is this". Red is left out: it means trouble. */
        private val identity = listOf(INDIGO, TEAL, ORANGE, PINK, GREEN, BLUE, VIOLET, AMBER)

        /** Stable by database id, so a subject or company keeps its color after a rename. */
        fun forId(id: Long): Accent = identity[Math.floorMod(id - 1, identity.size.toLong()).toInt()]

        fun forDifficulty(difficulty: Int): Accent = when (difficulty) {
            0 -> GREEN
            1 -> AMBER
            else -> RED
        }

        fun forConfidence(confidence: Int): Accent = when {
            confidence <= 2 -> RED
            confidence == 3 -> AMBER
            else -> GREEN
        }

        fun forTopicStatus(status: Int): Accent = when (status) {
            TopicStatus.DONE -> GREEN
            TopicStatus.LEARNING -> AMBER
            else -> BLUE
        }

        fun forApplicationStatus(status: Int): Accent = when (status) {
            ApplicationStatus.OFFER -> GREEN
            ApplicationStatus.REJECTED -> RED
            ApplicationStatus.WITHDRAWN -> VIOLET
            else -> BLUE
        }

        fun forRoundStatus(status: Int, resultPending: Boolean): Accent = when {
            resultPending -> AMBER
            status == RoundStatus.CLEARED -> GREEN
            status == RoundStatus.NOT_CLEARED -> RED
            status == RoundStatus.SKIPPED -> VIOLET
            status == RoundStatus.SCHEDULED -> BLUE
            else -> INDIGO
        }
    }
}
