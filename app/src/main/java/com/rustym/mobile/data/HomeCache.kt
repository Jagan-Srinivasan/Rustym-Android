package com.rustym.mobile.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Saves the last loaded Home page to disk so the next app open shows content at once,
 * while the fresh load runs in the background. Keys include sign-in state and mood.
 */
object HomeCache {
    private const val PREFS = "rustym_home_cache"

    data class Snapshot(
        val picks: List<Track>,
        val shelves: List<Shelf>,
        val trending: List<Track>,
    )

    private fun key(signedIn: Boolean, mood: String) = "home_${if (signedIn) "in" else "out"}_$mood"

    fun load(context: Context, signedIn: Boolean, mood: String): Snapshot? = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(signedIn, mood), null) ?: return null
        val o = JSONObject(raw)
        val picks = tracks(o.optJSONArray("picks"))
        if (picks.isEmpty()) return null
        Snapshot(
            picks = picks,
            shelves = shelves(o.optJSONArray("shelves")),
            trending = tracks(o.optJSONArray("trending")),
        )
    }.getOrNull()

    fun save(
        context: Context,
        signedIn: Boolean,
        mood: String,
        picks: List<Track>,
        shelves: List<Shelf>,
        trending: List<Track>,
    ) {
        if (picks.isEmpty()) return
        runCatching {
            val o = JSONObject()
                .put("picks", tracksJson(picks))
                .put("shelves", shelvesJson(shelves))
                .put("trending", tracksJson(trending))
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(key(signedIn, mood), o.toString()).apply()
        }
    }

    private fun trackJson(t: Track) = JSONObject()
        .put("id", t.id).put("title", t.title).put("artist", t.artist)
        .put("thumb", t.thumb).put("dur", t.durationSec)

    private fun tracksJson(list: List<Track>) = JSONArray().also { arr ->
        list.forEach { arr.put(trackJson(it)) }
    }

    private fun shelvesJson(list: List<Shelf>) = JSONArray().also { arr ->
        list.forEach { shelf ->
            arr.put(JSONObject().put("title", shelf.title).put("tracks", tracksJson(shelf.tracks)))
        }
    }

    private fun tracks(arr: JSONArray?): List<Track> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val t = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = t.optString("id")
            if (id.isEmpty()) return@mapNotNull null
            Track(
                id = id,
                title = t.optString("title"),
                artist = t.optString("artist"),
                thumb = t.optString("thumb"),
                durationSec = t.optLong("dur"),
            )
        }
    }

    private fun shelves(arr: JSONArray?): List<Shelf> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val tracks = tracks(o.optJSONArray("tracks"))
            if (tracks.isEmpty()) return@mapNotNull null
            Shelf(o.optString("title"), tracks)
        }
    }
}
