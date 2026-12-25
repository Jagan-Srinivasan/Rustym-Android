package com.rustym.mobile.data

import java.text.Normalizer
import java.util.Locale

/**
 * Ranks search results the way a listener expects: the song or artist that matches the
 * words typed comes first, and karaoke / loop / reaction copies move down the list.
 * The original server order is kept for equal scores.
 */
object SearchRank {
    private val STOP = setOf(
        "the", "a", "an", "of", "and", "official", "video", "audio",
        "lyrics", "lyric", "song", "songs", "full", "hd", "4k",
    )

    /** Words that usually mean a copy or a non-song upload, with the score cut. */
    private val PENALTIES = listOf(
        "reaction" to 18, "karaoke" to 14, "nightcore" to 12, "sped up" to 12,
        "speed up" to 12, "slowed" to 10, "reverb" to 10, "8d" to 10,
        "behind the scenes" to 12, "making of" to 10, "teaser" to 10, "trailer" to 8,
        "mashup" to 8, "tribute" to 6, "ringtone" to 8, "instrumental" to 6,
        "cover" to 4, "live" to 3, "loop" to 4, "1 hour" to 8,
    )

    /** Lower-case, accent-free words only, so "Beyoncé" matches "beyonce". */
    fun normalize(s: String): String {
        val plain = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        return plain.replace(Regex("[^a-z0-9]+"), " ").trim()
    }

    private fun tokens(query: String): List<String> {
        val all = normalize(query).split(' ').filter { it.isNotEmpty() }
        val useful = all.filter { it !in STOP }
        return (useful.ifEmpty { all }).distinct()
    }

    fun score(query: String, title: String, artist: String, durationSec: Long = 0L): Int {
        val nq = normalize(query)
        if (nq.isEmpty()) return 0
        val nt = normalize(title)
        val na = normalize(artist)
        var score = 0
        if (nt.contains(nq)) score += 14
        if (na.contains(nq)) score += 8
        val titleWords = nt.split(' ')
        val wanted = tokens(query)
        for (tok in wanted) {
            if (titleWords.contains(tok)) score += 8
            else if (nt.contains(tok)) score += 5
            if (na.contains(tok)) score += 4
        }
        // Bonus when every wanted word appears somewhere in title or artist.
        if (wanted.isNotEmpty() && wanted.all { nt.contains(it) || na.contains(it) }) score += 6
        // Penalties only for words the user did not type (so "cover songs" still works).
        val hay = "$nt $na"
        for ((word, penalty) in PENALTIES) {
            if (hay.contains(word) && !nq.contains(word)) score -= penalty
        }
        // Prefer normal song lengths over short clips and hour-long loops.
        if (durationSec in 45..480) score += 1
        return score
    }

    /** Scores, drops noise, sorts by relevance and removes duplicate uploads of the same song. */
    fun rank(query: String, tracks: List<Track>): List<Track> {
        data class Scored(val track: Track, val score: Int, val at: Int)

        val seenIds = HashSet<String>()
        val scored = ArrayList<Scored>()
        tracks.forEachIndexed { index, t ->
            if (t.id.isBlank() || t.title.isBlank()) return@forEachIndexed
            if (t.durationSec > 0 && (t.durationSec < 15 || t.durationSec > 1800)) return@forEachIndexed
            if (!seenIds.add(t.id)) return@forEachIndexed
            scored += Scored(t, score(query, t.title, t.artist, t.durationSec), index)
        }
        val sorted = scored.sortedWith(compareByDescending<Scored> { it.score }.thenBy { it.at })

        // Same song by the same artist appears once (the best-scored upload wins).
        val seenVersions = HashSet<String>()
        val out = ArrayList<Track>()
        for (s in sorted) {
            val version = normalize(s.track.title) + "|" + normalize(s.track.artist)
            if (!seenVersions.add(version)) continue
            out += s.track
        }
        return out
    }
}
