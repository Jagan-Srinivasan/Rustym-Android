package com.rustym.mobile.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Favourites and recently played, stored on the device in SharedPreferences. */
class Library(context: Context) {
    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)

    fun favorites(): List<Track> = read("favorites")
    fun recent(): List<Track> = read("recent")

    fun replaceFavorites(tracks: List<Track>): List<Track> {
        val unique = tracks.distinctBy { it.id }
        write("favorites", unique)
        return unique
    }

    fun toggleFavorite(t: Track): List<Track> {
        val cur = favorites().toMutableList()
        if (!cur.removeAll { it.id == t.id }) cur.add(0, t)
        write("favorites", cur)
        return cur
    }

    fun addRecent(t: Track): List<Track> {
        val cur = recent().toMutableList()
        cur.removeAll { it.id == t.id }
        cur.add(0, t)
        val out = cur.take(50)
        write("recent", out)
        return out
    }

    fun clearRecent() = write("recent", emptyList())

    // ---- locally imported playlists (from a Spotify or YouTube share link)

    private data class LocalEntry(
        val name: String,
        val tracks: List<Track>,
        val source: String,
        val url: String,
    )

    private fun localEntries(): List<LocalEntry> = runCatching {
        val arr = JSONArray(prefs.getString("local_playlists", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            LocalEntry(
                o.getString("name"),
                readTrackArray(o.getJSONArray("tracks")),
                o.optString("source"),
                o.optString("url"),
            )
        }
    }.getOrDefault(emptyList())

    /** Imported playlists as (name, tracks) pairs, newest first. */
    fun localPlaylists(): List<Pair<String, List<Track>>> =
        localEntries().map { it.name to it.tracks }

    /** Where the playlist came from: "Spotify", "YouTube" or empty. */
    fun localPlaylistSource(name: String): String =
        localEntries().firstOrNull { it.name == name }?.source.orEmpty()

    /** Original share link of the imported playlist, when there is one. */
    fun localPlaylistUrl(name: String): String =
        localEntries().firstOrNull { it.name == name }?.url.orEmpty()

    /** Saves a playlist. A null [source] or [url] keeps the value already stored for that name. */
    fun saveLocalPlaylist(name: String, tracks: List<Track>, source: String? = null, url: String? = null) {
        val entries = localEntries()
        val old = entries.firstOrNull { it.name == name }
        val list = entries.filterNot { it.name == name }.toMutableList()
        list.add(0, LocalEntry(name, tracks, source ?: old?.source.orEmpty(), url ?: old?.url.orEmpty()))
        writeLocalPlaylists(list)
    }

    fun deleteLocalPlaylist(name: String) {
        writeLocalPlaylists(localEntries().filterNot { it.name == name })
    }

    private fun writeLocalPlaylists(list: List<LocalEntry>) {
        val arr = JSONArray()
        list.forEach { entry ->
            val o = JSONObject()
                .put("name", entry.name)
                .put("source", entry.source)
                .put("url", entry.url)
            val tarr = JSONArray()
            entry.tracks.forEach { t ->
                tarr.put(JSONObject()
                    .put("id", t.id).put("title", t.title).put("artist", t.artist)
                    .put("thumb", t.thumb).put("dur", t.durationSec).put("local", t.local))
            }
            o.put("tracks", tarr)
            arr.put(o)
        }
        prefs.edit().putString("local_playlists", arr.toString()).apply()
    }

    private fun readTrackArray(arr: JSONArray): List<Track> = (0 until arr.length()).mapNotNull {
        val o = arr.optJSONObject(it) ?: return@mapNotNull null
        Track(o.getString("id"), o.optString("title"), o.optString("artist"), o.optString("thumb"), o.optLong("dur"), o.optString("local"))
    }

    private fun read(key: String): List<Track> = runCatching {
        val arr = JSONArray(prefs.getString(key, "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Track(o.getString("id"), o.optString("title"), o.optString("artist"), o.optString("thumb"), o.optLong("dur"), o.optString("local"))
        }
    }.getOrDefault(emptyList())

    private fun write(key: String, list: List<Track>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("title", it.title).put("artist", it.artist).put("thumb", it.thumb).put("dur", it.durationSec).put("local", it.local))
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }
}
