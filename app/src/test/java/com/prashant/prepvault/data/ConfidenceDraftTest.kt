package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rule used by both the problem sheet and the topic screen: only Save writes. */
class ConfidenceDraftTest {
    private val writes = mutableListOf<Int>()
    private val write: (Int) -> Unit = { writes += it }

    @Test fun movingTheSlider_writesNothing() {
        val d = ConfidenceDraft(stored = 3).moved(5)
        assertEquals(5, d.shown)
        assertTrue(d.hasChange)
        assertTrue(writes.isEmpty())
    }

    @Test fun cancel_doesNotPersist() {
        val d = ConfidenceDraft(stored = 3).moved(5).cancelled()
        assertEquals(3, d.shown)
        assertFalse(d.hasChange)
        d.save(write)
        assertTrue(writes.isEmpty())
    }

    @Test fun save_persistsTheNewValueOnce() {
        ConfidenceDraft(stored = 3).moved(1).moved(4).save(write)
        assertEquals(listOf(4), writes)
    }

    @Test fun save_withoutAChange_writesNothing() {
        ConfidenceDraft(stored = 3).save(write)
        ConfidenceDraft(stored = 3).moved(5).moved(3).save(write)
        assertTrue(writes.isEmpty())
    }

    @Test fun untouchedDraft_followsStoredValue() =
        assertEquals(2, ConfidenceDraft(stored = 2, pending = null).shown)

    @Test fun values_stayInRange() {
        assertEquals(5, ConfidenceDraft(stored = 3).moved(9).shown)
        assertEquals(1, ConfidenceDraft(stored = 3).moved(0).shown)
    }
}
