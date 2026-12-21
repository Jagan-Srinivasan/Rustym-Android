package com.rustym.mobile.data

/**
 * Pure queue-order rules adapted from Limusic's `QueueState` helpers. Rustym's Media3 timeline is
 * the source of truth, so these functions return a new list plus the adjusted play index instead of
 * owning a player. All of them keep played rows and the playing row in place.
 */
object QueueRules {
    const val KEEP_PLAYED = 200
    const val AUTOPLAY_BATCH = 8

    /** Play next goes immediately after the playing row, behind earlier Play next adds (FIFO). */
    fun playNextIndex(items: List<Track>, current: Int): Int {
        var at = (current + 1).coerceAtMost(items.size)
        while (at < items.size && items[at].queued) at++
        return at
    }

    /** Add to queue goes at the tail, but ahead of autoplay filler. */
    fun enqueueAt(items: List<Track>, current: Int): Int {
        val start = (current + 1).coerceAtMost(items.size)
        val firstAutoplay = items.subList(start, items.size).indexOfFirst { it.autoplay }
        return if (firstAutoplay < 0) items.size else start + firstAutoplay
    }

    /**
     * A manual add replaces a copy already waiting in the unplayed part. The indexes are returned
     * descending so the caller can remove them from Media3 before inserting the new row; the
     * playing row itself is never included.
     */
    fun duplicateInsertIndices(items: List<Track>, current: Int, id: String): List<Int> =
        (current + 1 until items.size).filter { i ->
            val t = items[i]
            t.id == id && (t.queued || t.queuedEnd || t.autoplay)
        }.sortedDescending()

    /** Remove an upcoming or played row; the currently playing row stays. */
    fun removeAt(items: List<Track>, current: Int, index: Int): Pair<List<Track>, Int>? {
        if (index !in items.indices || index == current) return null
        val out = items.toMutableList()
        out.removeAt(index)
        return out to if (index < current) current - 1 else current
    }

    /** Reorder only upcoming rows, and take away their autoplay mark once the user moves them. */
    fun move(items: List<Track>, current: Int, from: Int, to: Int): List<Track>? {
        val first = current + 1
        if (from < first || to < first || from >= items.size || to >= items.size || from == to) return null
        val out = items.toMutableList()
        out[from] = out[from].copy(autoplay = false, suggested = false)
        out.add(to, out.removeAt(from))
        return out
    }

    /** Append a radio page at the tail, deduped and marked as autoplay filler. */
    fun absorbAutoplay(
        items: List<Track>,
        fresh: List<Track>,
        cap: Int = AUTOPLAY_BATCH,
    ): Pair<List<Track>, Int> {
        val out = items.toMutableList()
        val existing = out.mapTo(HashSet()) { it.id }
        var added = 0
        for (track in fresh) {
            if (added >= cap) break
            if (track.isLocal || track.id.isBlank() || !existing.add(track.id)) continue
            out += track.copy(autoplay = true, queued = false, queuedEnd = false, suggested = false)
            added++
        }
        return out to added
    }

    /** Keep only a bounded tail of played rows so an endlessly extending queue stays small. */
    fun trimPlayed(
        items: List<Track>,
        current: Int,
        keep: Int = KEEP_PLAYED,
    ): Pair<List<Track>, Int> {
        val drop = (current - keep).coerceAtLeast(0)
        if (drop <= 0) return items to current
        return items.drop(drop) to (current - drop)
    }

    /** Shuffle the unplayed tail in groups: Play next, playlist rows, then queued/autoplay filler. */
    fun shuffleUpcoming(items: List<Track>, current: Int): List<Track> {
        val head = items.take(current + 1)
        val tail = items.drop(current + 1)
        val (nextAdds, rest) = tail.partition { it.queued }
        val (filler, playlist) = rest.partition { it.autoplay || it.queuedEnd || it.suggested }
        return head + nextAdds + playlist.shuffled() + filler.shuffled()
    }

    /** Radio seed for a YouTube playlist/album; Limusic uses the same RDAMPL shape. */
    fun radioSeedFor(sourceId: String?): String? {
        if (sourceId.isNullOrBlank()) return null
        val id = sourceId.removePrefix("VL")
        return if (id.startsWith("RD")) id else "RDAMPL$id"
    }

    fun nextIndex(len: Int, current: Int, repeatAll: Boolean): Int? = when {
        len == 0 -> null
        current + 1 < len -> current + 1
        repeatAll -> 0
        else -> null
    }

    fun prevIndex(len: Int, current: Int, repeatAll: Boolean): Int? = when {
        len == 0 -> null
        current > 0 -> current - 1
        repeatAll -> len - 1
        else -> null
    }
}
