package com.rustym.mobile.playback

import android.content.Context
import com.rustym.mobile.data.Track
import org.json.JSONArray
import org.json.JSONObject

/**
 * Saves the last queue, the playing song and its position so the app opens on the
 * last song even after the user closed it or the playback service was stopped.
 */
object SavedPlayback {
    private const val PREFS = "rustym_settings"
    private const val KEY = "last_playback"

    data class Snapshot(
        val tracks: List<Track>,
        val index: Int,
        val positionMs: Long,
        val sourceId: String?,
        val sourceName: String?,
    )

    fun save(
        context: Context,
        tracks: List<Track>,
        index: Int,
        positionMs: Long,
        sourceId: String?,
        sourceName: String?,
    ) {
        if (tracks.isEmpty()) return
        runCatching {
            val arr = JSONArray()
            tracks.forEach { t ->
                arr.put(
                    JSONObject()
                        .put("id", t.id).put("title", t.title).put("artist", t.artist)
                        .put("thumb", t.thumb).put("dur", t.durationSec).put("local", t.local)
                        .put("queued", t.queued).put("queuedEnd", t.queuedEnd)
                        .put("autoplay", t.autoplay).put("suggested", t.suggested),
                )
            }
            val o = JSONObject()
                .put("tracks", arr)
                .put("index", index.coerceIn(0, tracks.lastIndex))
                .put("position", positionMs.coerceAtLeast(0L))
                .put("sourceId", sourceId.orEmpty())
                .put("sourceName", sourceName.orEmpty())
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, o.toString()).apply()
        }
    }

    fun load(context: Context): Snapshot? = runCatching {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, null) ?: return null
        val o = JSONObject(raw)
        val arr = o.optJSONArray("tracks") ?: return null
        val tracks = (0 until arr.length()).mapNotNull { i ->
            val t = arr.optJSONObject(i) ?: return@mapNotNull null
            Track(
                id = t.getString("id"),
                title = t.optString("title"),
                artist = t.optString("artist"),
                thumb = t.optString("thumb"),
                durationSec = t.optLong("dur"),
                local = t.optString("local"),
                queued = t.optBoolean("queued"),
                queuedEnd = t.optBoolean("queuedEnd"),
                autoplay = t.optBoolean("autoplay"),
                suggested = t.optBoolean("suggested"),
            )
        }
        if (tracks.isEmpty()) return null
        Snapshot(
            tracks = tracks,
            index = o.optInt("index", 0).coerceIn(0, tracks.lastIndex),
            positionMs = o.optLong("position", 0L).coerceAtLeast(0L),
            sourceId = o.optString("sourceId").takeIf { it.isNotBlank() },
            sourceName = o.optString("sourceName").takeIf { it.isNotBlank() },
        )
    }.getOrNull()
}
