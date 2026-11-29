package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickAddTest {

    @Test fun parsesTitleAndOneLiner() = assertEquals(
        listOf(QuickAdd.Entry("Deadlock", "Four conditions must hold")),
        QuickAdd.parse("Deadlock - Four conditions must hold").entries,
    )

    @Test fun acceptsDashesPipesAndStripsBullets() {
        val r = QuickAdd.parse("- Paging – fixed size blocks\n2. Semaphore — a counter\n• Mutex | one owner")
        assertEquals(listOf("Paging", "Semaphore", "Mutex"), r.entries.map { it.title })
    }

    @Test fun hyphenatedWordsStayWhole() = assertEquals(
        "Two-phase commit",
        QuickAdd.parse("Two-phase commit - prepare then commit").entries.single().title,
    )

    @Test fun onlyTheFirstSeparatorSplits() = assertEquals(
        "pro - con", QuickAdd.parse("Index - pro - con").entries.single().oneLiner,
    )

    @Test fun blankLinesIgnored_badLinesCounted() {
        val r = QuickAdd.parse("\n\nJust a title\nA - ok\nB - \n")
        assertEquals(1, r.entries.size)
        assertEquals(2, r.invalid)
    }

    @Test fun duplicatesAreSkipped_againstExistingAndWithinPaste() {
        val r = QuickAdd.parse("Paging - a\npaging - b\nDeadlock - c", existingTitles = listOf("DEADLOCK"))
        assertEquals(listOf("Paging"), r.entries.map { it.title })
        assertEquals(2, r.duplicates)
    }
}
