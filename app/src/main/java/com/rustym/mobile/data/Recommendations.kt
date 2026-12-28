package com.rustym.mobile.data

/**
 * Portable pieces of Limusic's discovery behaviour, adapted to Rustym's NewPipe/InnerTube stack.
 *
 * All functions block: call them from a background thread. Results are cached for a short time so
 * switching moods or reopening the home page does not repeat the same network work.
 */
object Recommendations {
    /** Extend the queue while this many songs (or fewer) remain after the current one. */
    const val AUTOPLAY_LOOKAHEAD = 3

    /** How many songs to append in one autoplay/radio round. */
    const val AUTOPLAY_APPEND = 8

    private const val RADIO_POOL = 32
    private const val CACHE_TTL_MS = 10L * 60 * 1000

    private data class Timed<T>(val at: Long, val value: T)

    private val radioCache = LinkedHashMap<String, Timed<List<Track>>>()
    private val shelfCache = LinkedHashMap<String, Timed<List<Shelf>>>()

    // The lock is only held to read or write the map, never during the network call,
    // so parallel home discovery requests do not wait for each other.
    private fun cachedRadio(key: String, compute: () -> List<Track>): List<Track> {
        val now = System.currentTimeMillis()
        synchronized(this) { radioCache[key]?.let { if (now - it.at < CACHE_TTL_MS) return it.value } }
        val value = compute()
        synchronized(this) {
            radioCache[key] = Timed(now, value)
            while (radioCache.size > 64) radioCache.remove(radioCache.keys.first())
        }
        return value
    }

    private fun cachedShelves(key: String, compute: () -> List<Shelf>): List<Shelf> {
        val now = System.currentTimeMillis()
        synchronized(this) { shelfCache[key]?.let { if (now - it.at < CACHE_TTL_MS) return it.value } }
        val value = compute()
        synchronized(this) {
            shelfCache[key] = Timed(now, value)
            while (shelfCache.size > 16) shelfCache.remove(shelfCache.keys.first())
        }
        return value
    }

    /** Called when the user pulls to refresh so the next load really hits the network. */
    @Synchronized
    fun clearCache() {
        radioCache.clear()
        shelfCache.clear()
    }

    /**
     * Radio-style recommendations for [track]. YouTube Music radio is used when signed in; otherwise
     * NewPipe's related list is used. [useRelated] is false for home shelves where a full watch-page
     * lookup would be too expensive - there an artist search is enough.
     */
    @Throws(Exception::class)
    fun radio(
        track: Track,
        limit: Int = AUTOPLAY_APPEND,
        useRelated: Boolean = true,
    ): List<Track> {
        if (track.isLocal || track.id.isBlank()) return emptyList()
        return cachedRadio("${track.id}:$useRelated:${Auth.loggedIn}") {
            val out = LinkedHashMap<String, Track>()

            fun add(candidates: List<Track>) {
                for (candidate in candidates) {
                    if (candidate.id == track.id || candidate.isLocal || candidate.id.isBlank()) continue
                    out.putIfAbsent(candidate.id, candidate)
                    if (out.size >= RADIO_POOL) return
                }
            }

            if (Auth.loggedIn) {
                add(runCatching { Ytm.nextRadio("RDAMVM${track.id}", track.id) }.getOrDefault(emptyList()))
            }
            if (useRelated && out.size < RADIO_POOL) {
                add(runCatching { Yt.related(track.id, RADIO_POOL) }.getOrDefault(emptyList()))
            }
            if (out.size < RADIO_POOL && track.artist.isNotBlank()) {
                add(runCatching { Yt.search("${track.artist} songs") }.getOrDefault(emptyList()))
            }
            out.values.take(RADIO_POOL)
        }.take(limit)
    }

    /** Radio recommendations with songs already in the timeline removed. */
    @Throws(Exception::class)
    fun forQueue(
        track: Track,
        existingIds: Set<String>,
        limit: Int = AUTOPLAY_APPEND,
    ): List<Track> = radio(track, RADIO_POOL)
        .filterNot { it.id in existingIds }
        .take(limit)

    /**
     * Playlist discovery shelves: search public playlists, then turn the best matches into
     * playable shelves. This mirrors Limusic's recommendation shelves without importing KMP models.
     */
    @Throws(Exception::class)
    fun playlistShelves(
        query: String,
        maxPlaylists: Int = 1,
        perPlaylist: Int = 8,
        excludeIds: Set<String> = emptySet(),
    ): List<Shelf> {
        if (query.isBlank()) return emptyList()
        return cachedShelves("$query:$maxPlaylists:$perPlaylist") {
            runCatching { Yt.playlistHints(query, maxPlaylists) }.getOrDefault(emptyList())
                .mapNotNull { hint ->
                    val tracks = runCatching { Yt.playlistTracks(hint.url, perPlaylist) }
                        .getOrDefault(emptyList())
                    if (tracks.isEmpty()) null else Shelf(hint.title, tracks)
                }
        }.mapNotNull { shelf ->
            val tracks = shelf.tracks.filterNot { it.id in excludeIds }
            if (tracks.isEmpty()) null else Shelf(shelf.title, tracks)
        }
    }

    /** "Because you played …" shelves, generated from the user's own listening history. */
    @Throws(Exception::class)
    fun becauseShelves(
        seeds: List<Track>,
        maxShelves: Int = 1,
        perShelf: Int = 6,
    ): List<Shelf> {
        val seen = seeds.map { it.id }.toSet()
        return seeds
            .filterNot { it.isLocal || it.artist.isBlank() }
            .distinctBy { it.artist.lowercase() }
            .take(maxShelves)
            .mapNotNull { seed ->
                val tracks = radio(seed, perShelf + seen.size, useRelated = false)
                    .filterNot { it.id in seen }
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
