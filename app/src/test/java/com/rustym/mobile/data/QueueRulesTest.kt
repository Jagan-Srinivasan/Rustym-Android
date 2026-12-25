package com.rustym.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueRulesTest {
    private fun track(
        id: String,
        autoplay: Boolean = false,
        queued: Boolean = false,
        suggested: Boolean = false,
    ) = Track(id, "Song $id", "Artist", "", 180, autoplay = autoplay, queued = queued, suggested = suggested)

    @Test fun nextIndexWrapsOnlyWithRepeatAll() {
        assertEquals(1, QueueRules.nextIndex(3, 0, repeatAll = false))
        assertNull(QueueRules.nextIndex(3, 2, repeatAll = false))
        assertEquals(0, QueueRules.nextIndex(3, 2, repeatAll = true))
        assertNull(QueueRules.nextIndex(0, 0, repeatAll = true))
    }

    @Test fun prevIndexWrapsOnlyWithRepeatAll() {
        assertEquals(1, QueueRules.prevIndex(3, 2, repeatAll = false))
        assertNull(QueueRules.prevIndex(3, 0, repeatAll = false))
        assertEquals(2, QueueRules.prevIndex(3, 0, repeatAll = true))
        assertNull(QueueRules.prevIndex(0, 0, repeatAll = true))
    }

    @Test fun playNextGoesBehindEarlierPlayNextRows() {
        val items = listOf(track("a"), track("b", queued = true), track("c", queued = true), track("d"))
        // After the playing row (0), skip the two queued rows so adds stay in order.
        assertEquals(3, QueueRules.playNextIndex(items, 0))
        // No queued rows: the next song goes right after the playing row.
        assertEquals(1, QueueRules.playNextIndex(listOf(track("a"), track("b")), 0))
    }

    @Test fun enqueueGoesAheadOfAutoplayFiller() {
        val items = listOf(track("a"), track("b"), track("c", autoplay = true), track("d"))
        assertEquals(2, QueueRules.enqueueAt(items, 0))
        // Only autoplay rows after the current row: insert before them.
        assertEquals(1, QueueRules.enqueueAt(listOf(track("a"), track("c", autoplay = true)), 0))
        // Nothing after the current row: append at the tail.
        assertEquals(1, QueueRules.enqueueAt(listOf(track("a")), 0))
    }

    @Test fun absorbAutoplaySkipsDuplicatesAndLocalTracks() {
        val items = listOf(track("a"), track("b", autoplay = true))
        val fresh = listOf(
            track("b"), track("a"), track("c"),
            Track("local-1", "Local", "Artist", "", 10, local = "content://x"),
            track("d"), track("e"),
        )
        val (merged, added) = QueueRules.absorbAutoplay(items, fresh, cap = 2)
        assertEquals(2, added)
        assertEquals(listOf("a", "b", "c", "d"), merged.map { it.id })
        assertEquals(true, merged.last().autoplay)
        assertEquals(false, merged.first().autoplay)
    }

    @Test fun trimPlayedKeepsBoundedTail() {
        val items = (0 until 10).map { track("t$it") }
        // keep = 3 played rows before the playing row (t5, t6, t7) + t8 + t9 after it.
        val (trimmed, index) = QueueRules.trimPlayed(items, current = 8, keep = 3)
        assertEquals(listOf("t5", "t6", "t7", "t8", "t9"), trimmed.map { it.id })
        assertEquals(3, index)

        val (same, sameIndex) = QueueRules.trimPlayed(items, current = 2, keep = 3)
        assertEquals(10, same.size)
        assertEquals(2, sameIndex)
    }

    @Test fun shuffleUpcomingKeepsPlayingHeadAndOrderOfGroups() {
        val items = listOf(
            track("a"),
            track("p1", queued = true),
            track("p2", queued = true),
            track("f1", autoplay = true),
            track("s1", suggested = true),
            track("m1"),
            track("m2"),
        )
        val out = QueueRules.shuffleUpcoming(items, current = 0).map { it.id }
        assertEquals("a", out.first())
        // Play next rows stay in order and come before all other upcoming rows.
        assertEquals(listOf("p1", "p2"), out.subList(1, 3))
        // Playlist rows stay ahead of the autoplay/suggested filler.
        val rest = out.drop(3)
        assertEquals(setOf("m1", "m2"), rest.take(2).toSet())
        assertEquals(setOf("f1", "s1"), rest.drop(2).toSet())
    }

    @Test fun radioSeedFromPlaylistId() {
        assertNull(QueueRules.radioSeedFor(null))
        assertNull(QueueRules.radioSeedFor(" "))
        assertEquals("RDAMPLPLabc", QueueRules.radioSeedFor("VLPLabc"))
        assertEquals("RDAMPL123", QueueRules.radioSeedFor("123"))
        assertEquals("RDAMPLVMxyz", QueueRules.radioSeedFor("VMxyz"))
    }
}
