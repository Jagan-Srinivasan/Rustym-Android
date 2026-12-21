package com.rustym.mobile.data

/**
 * Portable pieces of Limusic's discovery behaviour, adapted to Rustym's NewPipe/InnerTube stack.
 *
 * All functions block: call them from a background thread. They are deliberately stateless so the
 * player and the home screen can share the same selection and de-duplication rules.
 */
object Recommendations {
    /** Extend the queue while this many songs (or fewer) remain after the current one. */
    const val AUTOPLAY_LOOKAHEAD = 3

    /** How many songs to append in one autoplay/radio round. */
    const val AUTOPLAY_APPEND = 8

    /**
     * Radio-style recommendations for [track]. Limusic prefers its own radio source and falls back
     * to provider ordering; Rustym uses YouTube Music's `next` radio first, then NewPipe's related
     * items, then an artist search so signed-out users get the same behaviour.
     */
    @Throws(Exception::class)
    fun radio(track: Track, limit: Int = AUTOPLAY_APPEND): List<Track> {
        if (track.isLocal || track.id.isBlank()) return emptyList()
        val out = LinkedHashMap<String, Track>()

        fun add(candidates: List<Track>) {
            for (candidate in candidates) {
                if (candidate.id == track.id || candidate.isLocal || candidate.id.isBlank()) continue
                out.putIfAbsent(candidate.id, candidate)
                if (out.size >= limit) return
            }
        }

        add(runCatching { Ytm.nextRadio("RDAMVM${track.id}", track.id) }.getOrDefault(emptyList()))
        if (out.size < limit) add(runCatching { Yt.related(track.id, limit) }.getOrDefault(emptyList()))
        if (out.size < limit && track.artist.isNotBlank()) {
            add(runCatching { Yt.search("${track.artist} songs") }.getOrDefault(emptyList()))
        }
        return out.values.take(limit)
    }

    /** Radio recommendations with songs already in the timeline removed. */
    @Throws(Exception::class)
    fun forQueue(track: Track, existingIds: Set<String>, limit: Int = AUTOPLAY_APPEND): List<Track> =
        radio(track, limit + existingIds.size).filterNot { it.id in existingIds }.take(limit)

    /**
     * Playlist discovery shelves: search public playlists, then turn the best matches into
     * playable shelves. This mirrors Limusic's recommendation shelves without importing KMP models.
     */
    @Throws(Exception::class)
    fun playlistShelves(
        query: String,
        maxPlaylists: Int = 3,
        perPlaylist: Int = 12,
        excludeIds: Set<String> = emptySet(),
    ): List<Shelf> {
        if (query.isBlank()) return emptyList()
        return runCatching { Yt.playlistHints(query, maxPlaylists) }.getOrDefault(emptyList())
            .mapNotNull { hint ->
                val tracks = runCatching { Yt.playlistTracks(hint.url, perPlaylist) }.getOrDefault(emptyList())
                    .filterNot { it.id in excludeIds }
                if (tracks.isEmpty()) null else Shelf(hint.title, tracks)
            }
    }

    /** "Because you played …" shelves, generated from the user's own listening history. */
    @Throws(Exception::class)
    fun becauseShelves(seeds: List<Track>, maxShelves: Int = 2, perShelf: Int = 8): List<Shelf> {
        val seen = seeds.map { it.id }.toSet()
        return seeds
            .filterNot { it.isLocal || it.artist.isBlank() }
            .distinctBy { it.artist.lowercase() }
            .take(maxShelves)
            .mapNotNull { seed ->
                val tracks = radio(seed, perShelf + seen.size).filterNot { it.id in seen }
                if (tracks.isEmpty()) null else Shelf("Because you played ${seed.title}", tracks.take(perShelf))
            }
    }

    /**
     * Limusic's home rule: a song may appear in only one shelf. The quick-picks ids are passed in as
     * [excludeIds] so the same track is never shown twice on the home page.
     */
    fun dedupeShelves(
        shelves: List<Shelf>,
        excludeIds: Set<String> = emptySet(),
        maxShelves: Int = Int.MAX_VALUE,
        perShelf: Int = 12,
    ): List<Shelf> {
        val seen = excludeIds.toMutableSet()
        val out = ArrayList<Shelf>()
        for (shelf in shelves) {
            if (out.size >= maxShelves) break
            val fresh = ArrayList<Track>()
            for (track in shelf.tracks) {
                if (track.id.isEmpty() || track.id in seen) continue
                seen += track.id
                fresh += track
                if (fresh.size >= perShelf) break
            }
            if (fresh.isNotEmpty()) out += Shelf(shelf.title, fresh)
        }
        return out
    }
}
