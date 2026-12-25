package com.rustym.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRankTest {
    private fun track(id: String, title: String, artist: String, dur: Long = 200) =
        Track(id, title, artist, "", dur)

    @Test fun exactTitleAndArtistMatchComesFirst() {
        val results = listOf(
            track("a", "Believer (Karaoke Version)", "Sing Along Band"),
            track("b", "Believer - Live in Tokyo", "Some Artist"),
            track("c", "Believer", "Imagine Dragons"),
            track("d", "Thunder", "Imagine Dragons"),
        )
        val ranked = SearchRank.rank("believer imagine dragons", results)
        assertEquals("c", ranked.first().id)
        assertTrue(ranked.indexOfFirst { it.id == "a" } > ranked.indexOfFirst { it.id == "c" })
    }

    @Test fun karaokeAndReactionCopiesMoveDown() {
        val clean = track("song", "My Song", "The Band")
        val karaoke = track("kara", "My Song (Karaoke)", "The Band")
        val reaction = track("react", "My Song Reaction", "The Band")
        val ranked = SearchRank.rank("my song", listOf(reaction, karaoke, clean))
        assertEquals(listOf("song", "kara", "react"), ranked.map { it.id })
    }

    @Test fun duplicateUploadsOfSameSongAppearOnce() {
        val official = track("v1", "My Song", "The Band")
        val copy = track("v2", "My Song", "The Band")
        val otherArtist = track("v3", "My Song", "Other Band")
        val ranked = SearchRank.rank("my song", listOf(official, copy, otherArtist))
        assertEquals(listOf("v1", "v3"), ranked.map { it.id })
    }

    @Test fun shortClipsAndHourLoopsAreDropped() {
        val tooShort = track("s", "My Song", "The Band", dur = 8)
        val tooLong = track("l", "My Song 1 hour loop", "The Band", dur = 3600)
        val normal = track("n", "My Song", "The Band", dur = 210)
        val ranked = SearchRank.rank("my song", listOf(tooShort, tooLong, normal))
        assertEquals(listOf("n"), ranked.map { it.id })
    }

    @Test fun accentsAndPunctuationMatch() {
        val results = listOf(
            track("x", "Beyonce - Halo", "Beyoncé"),
            track("y", "Other Song", "Someone"),
        )
        val ranked = SearchRank.rank("beyoncé halo", results)
        assertEquals("x", ranked.first().id)
    }

    @Test fun queryWordKeepsPenaltyOff() {
        // Asking for a cover should not push cover versions down.
        val cover = track("c", "Shape of You (Cover)", "Acoustic Band")
        val other = track("o", "Shape of You", "Other Artist")
        val ranked = SearchRank.rank("shape of you cover", listOf(other, cover))
        assertEquals("c", ranked.first().id)
    }

    @Test fun artistWordsRankToo() {
        val byArtist = track("a1", "Random Title", "Imagine Dragons")
        val unrelated = track("a2", "Imagine", "Someone Else")
        val ranked = SearchRank.rank("imagine dragons", listOf(unrelated, byArtist))
        assertEquals("a1", ranked.first().id)
    }
}
