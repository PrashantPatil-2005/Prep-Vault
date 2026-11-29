package com.prashant.prepvault.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA: normal text needs a contrast ratio of at least 4.5. */
class ContrastTest {
    private fun ratio(a: Color, b: Color): Float {
        val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (high + 0.05f) / (low + 0.05f)
    }

    private fun check(label: String, text: Color, background: Color) {
        val ratio = ratio(text, background)
        assertTrue("$label contrast is $ratio", ratio >= 4.5f)
    }

    @Test
    fun accentsAreReadable() {
        Accent.entries.forEach { accent ->
            check("$accent light tag", accent.light.onContainer, accent.light.container)
            check("$accent dark tag", accent.dark.onContainer, accent.dark.container)
            check("$accent light text", accent.light.color, LightColors.surfaceContainerHighest)
            check("$accent dark text", accent.dark.color, DarkColors.surfaceContainerHighest)
        }
    }

    @Test
    fun schemeTextIsReadable() {
        listOf("light" to LightColors, "dark" to DarkColors).forEach { (name, c) ->
            check("$name surface", c.onSurface, c.surface)
            check("$name muted", c.onSurfaceVariant, c.surfaceContainerHighest)
            check("$name primary button", c.onPrimary, c.primary)
            check("$name primary container", c.onPrimaryContainer, c.primaryContainer)
            check("$name secondary container", c.onSecondaryContainer, c.secondaryContainer)
            check("$name tertiary container", c.onTertiaryContainer, c.tertiaryContainer)
        }
    }

    @Test
    fun heroTextIsReadable() {
        HeroGradient.forEach { check("hero", OnHero, it) }
    }

    @Test
    fun accentByIdIsStableAndNeverRed() {
        (1L..24L).forEach { id -> assertTrue(Accent.forId(id) != Accent.RED) }
        assertTrue((1L..8L).map { Accent.forId(it) }.toSet().size == 8)
        assertTrue(Accent.forId(1) == Accent.forId(9))
    }
}
