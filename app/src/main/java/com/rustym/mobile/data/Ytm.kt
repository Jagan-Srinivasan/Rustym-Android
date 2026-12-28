package com.rustym.mobile.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import java.util.concurrent.TimeUnit

data class Account(val name: String, val photo: String)
data class PlaylistCard(val browseId: String, val title: String, val sub: String, val thumb: String)

/**
 * Signed-in YouTube Music (InnerTube) client. Requests are signed exactly like the music.youtube.com
 * web app signs them: the session cookies plus a SAPISIDHASH header. Blocking - call from a background thread.
 */
object Ytm {
    private const val ORIGIN = "https://music.youtube.com"

    // Exact values Limusic's WEB_REMIX client sends (YouTubeClient.WEB_REMIX).
    private const val LIMUSIC_CLIENT_VERSION = "1.20260304.03.00"
    private const val LIMUSIC_USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36"

    // Shared with Yt: one connection pool (HTTP/2, gzip, brotli) for all YouTube calls.
    private val http get() = Yt.http

    private fun clientVersion(): String {
        val d = LocalDate.now(ZoneOffset.UTC).minusDays(1)
        return "1.%04d%02d%02d.01.00".format(d.year, d.monthValue, d.dayOfMonth)
    }

    private fun region(): String = Locale.getDefault().country.ifEmpty { "US" }

    private fun sha1(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun authorization(vals: Map<String, String>, ts: Long): String {
        val parts = ArrayList<String>()
        for ((scheme, key) in listOf(
            "SAPISIDHASH" to "SAPISID",
            "SAPISID1PHASH" to "__Secure-1PAPISID",
            "SAPISID3PHASH" to "__Secure-3PAPISID",
        )) {
            var v = vals[key]
            if (v == null && scheme == "SAPISIDHASH") v = vals["__Secure-3PAPISID"]
            if (v != null) parts += "$scheme ${ts}_${sha1("$ts $v $ORIGIN")}"
        }
        return parts.joinToString(" ")
    }

    // ------------------------------------------------------------ transport

    @Throws(IOException::class)
    fun call(
        endpoint: String,
        extra: JSONObject = JSONObject(),
        query: String = "",
        authRequired: Boolean = false,
        limusic: Boolean = false,
        signIn: Boolean = true,
    ): JSONObject {
        val vals = Auth.cookies()
        val logged = Auth.loggedIn && signIn
        if (authRequired && !Auth.loggedIn) throw IOException("Not signed in - please sign in again")
        val ver = if (limusic) LIMUSIC_CLIENT_VERSION else clientVersion()
        // Limusic defaults: gl = "US", hl = "en" (DataStore location "US", language "en-US").
        val gl = if (limusic) "US" else region()
        val client =
            JSONObject()
                .put("clientName", "WEB_REMIX")
                .put("clientVersion", ver)
                .put("hl", "en")
                .put("gl", gl)
        if (limusic) client.put("userAgent", LIMUSIC_USER_AGENT)
        val body = JSONObject().put("context", JSONObject().put("client", client))
        extra.keys().forEach { body.put(it, extra.get(it)) }

        val rb = Request.Builder()
            .url("$ORIGIN/youtubei/v1/$endpoint?prettyPrint=false$query")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", if (limusic) LIMUSIC_USER_AGENT else Yt.USER_AGENT)
            .header("Accept", "*/*")
            .header("Origin", ORIGIN)
            .header("X-Origin", ORIGIN)
            .header("Referer", "$ORIGIN/")
            .header("X-Youtube-Client-Name", if (limusic) "1" else "67")
            .header("X-Youtube-Client-Version", ver)
        // Limusic's ytClient sends this header on every request.
        if (limusic) rb.header("X-Goog-Api-Format-Version", "1")
        if (logged) {
            val cookie = vals.entries.joinToString("; ") { "${it.key}=${it.value}" } +
                if (vals.containsKey("SOCS")) "" else "; SOCS=CAI"
            rb.header("Cookie", cookie)
                .header("Authorization", authorization(vals, System.currentTimeMillis() / 1000))
                .header("X-Goog-AuthUser", "0")
        } else {
            rb.header("Cookie", "SOCS=CAI")
        }

        return http.newCall(rb.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                if ((resp.code == 401 || resp.code == 403) && logged) {
                    throw IOException("YouTube rejected the saved session (HTTP ${resp.code}) - please sign in again")
                }
                throw IOException("YouTube Music replied HTTP ${resp.code}")
            }
            if (logged) mergeSetCookies(resp.headers("Set-Cookie"))
            val text = resp.body?.string().orEmpty()
            try { JSONObject(text) } catch (e: Exception) { throw IOException("YouTube Music sent an unreadable reply") }
        }
    }

    /** YouTube rotates *PSIDTS / *PSIDCC cookies through Set-Cookie; keep the stored session fresh. */
    private fun mergeSetCookies(headers: List<String>) {
        if (headers.isEmpty()) return
        val cur = LinkedHashMap(Auth.cookies())
        var changed = false
        for (h in headers) {
            val parts = h.split(";")
            val kv = parts[0].trim()
            val i = kv.indexOf('=')
            if (i <= 0) continue
            val name = kv.substring(0, i)
            val value = kv.substring(i + 1)
            val expired = value.isEmpty() || parts.any { it.trim().equals("Max-Age=0", ignoreCase = true) }
            if (expired) {
                if (cur.remove(name) != null) changed = true
            } else if (cur[name] != value) {
                cur[name] = value
                changed = true
            }
        }
        if (changed) Auth.save(cur)
    }

    // ------------------------------------------------------------ JSON helpers

    private fun walk(n: Any?, out: MutableList<JSONObject>) {
        when (n) {
            is JSONObject -> { out.add(n); n.keys().forEach { walk(n.opt(it), out) } }
            is JSONArray -> for (i in 0 until n.length()) walk(n.opt(i), out)
        }
    }

    private fun findAll(n: Any?, key: String): List<Any> {
        val all = ArrayList<JSONObject>()
        walk(n, all)
        return all.mapNotNull { o -> o.opt(key)?.takeIf { it != JSONObject.NULL } }
    }

    private fun ptr(n: Any?, vararg path: Any): Any? {
        var cur = n
        for (p in path) {
            cur = when {
                p is String && cur is JSONObject -> cur.opt(p)
                p is Int && cur is JSONArray -> cur.opt(p)
                else -> return null
            }
            if (cur == null || cur == JSONObject.NULL) return null
        }
        return cur
    }

    private fun runsText(node: Any?): String {
        val o = node as? JSONObject ?: return ""
        val runs = o.optJSONArray("runs")
        if (runs != null) return (0 until runs.length()).joinToString("") { runs.optJSONObject(it)?.optString("text").orEmpty() }
        return o.optString("simpleText")
    }

    private fun thumbOf(n: Any?): String {
        for (t in findAll(n, "thumbnails")) {
            val a = t as? JSONArray ?: continue
            if (a.length() > 0) a.optJSONObject(a.length() - 1)?.optString("url")?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        return ""
    }

    private fun parseDur(t: String): Long? {
        val s = t.trim()
        if (!s.contains(':')) return null
        var sec = 0L
        for (p in s.split(':')) sec = sec * 60 + (p.trim().toLongOrNull() ?: return null)
        return sec
    }

    private val labels = setOf("Song", "Video", "Single", "Album", "EP", "Playlist", "Artist", "Podcast", "Episode")

    private fun artistFromPlain(plain: String): String {
        for (seg in plain.split(" • ")) {
            val s = seg.trim()
            if (s.isEmpty() || s in labels || parseDur(s) != null) continue
            if (s.endsWith(" plays") || s.endsWith(" views") || s.endsWith("subscribers")) continue
            return s
        }
        return ""
    }

    private fun colRuns(r: JSONObject, i: Int): List<JSONObject> {
        val a = ptr(r, "flexColumns", i, "musicResponsiveListItemFlexColumnRenderer", "text", "runs") as? JSONArray ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    }

    private fun navBrowse(r: JSONObject): String? = ptr(r, "navigationEndpoint", "browseEndpoint", "browseId") as? String

    private fun firstStr(n: Any?, key: String): String? {
        val all = ArrayList<JSONObject>()
        walk(n, all)
        for (o in all) o.optString(key).takeIf { it.isNotEmpty() }?.let { return it }
        return null
    }

    private fun trackFromRow(r: JSONObject): Track? {
        if (r.opt("musicItemRendererDisplayPolicy")?.toString()?.contains("GREY_OUT") == true) return null
        if (navBrowse(r) != null) return null // album / artist / playlist row
        val vid = (ptr(r, "playlistItemData", "videoId") as? String) ?: firstStr(r, "videoId") ?: return null
        val title = colRuns(r, 0).joinToString("") { it.optString("text") }
        if (title.isEmpty()) return null

        val artists = ArrayList<String>()
        var dur: Long? = null
        val plain = StringBuilder()
        for (run in colRuns(r, 1)) {
            val text = run.optString("text")
            plain.append(text)
            val bid = ptr(run, "navigationEndpoint", "browseEndpoint", "browseId") as? String ?: ""
            if (bid.startsWith("UC")) artists += text else parseDur(text)?.let { dur = it }
        }
        val artist = if (artists.isEmpty()) artistFromPlain(plain.toString()) else artists.joinToString(", ")
        if (dur == null) {
            dur = parseDur(runsText(ptr(r, "fixedColumns", 0, "musicResponsiveListItemFixedColumnRenderer", "text")))
        }
        // Album pages list songs without a thumbnail; build the standard YouTube image URL
        // from the video id so every row still shows cover art.
        val thumb = thumbOf(r).ifEmpty { ytThumb(vid) }
        return Track(vid, title, artist, thumb, dur ?: 0L)
    }

    private fun ytThumb(videoId: String): String =
        if (videoId.length == 11) "https://i.ytimg.com/vi/$videoId/mqdefault.jpg" else ""

    private fun tracksIn(n: Any?): List<Track> =
        findAll(n, "musicResponsiveListItemRenderer").mapNotNull { (it as? JSONObject)?.let(::trackFromRow) }

    /** Parse one responsive row into a browsable search card, preserving YouTube Music's type. */
    private fun cardFromRow(r: JSONObject, forceKind: String? = null): SearchCard? {
        if (r.opt("musicItemRendererDisplayPolicy")?.toString()?.contains("GREY_OUT") == true) return null
        val title = colRuns(r, 0).joinToString("") { it.optString("text") }.trim()
            .ifEmpty { runsText(r.optJSONObject("title")) }
        if (title.isEmpty()) return null
        val bid = navBrowse(r)
        val pageType = (ptr(r, "navigationEndpoint", "browseEndpoint", "browseEndpointContextMusicConfig", "pageType") as? String)
            ?: if (bid == null) firstStr(r, "pageType").orEmpty() else ""
        val vid = (ptr(r, "playlistItemData", "videoId") as? String) ?: firstStr(r, "videoId")
        val kind = forceKind ?: when {
            bid != null && bid.startsWith("UC") -> "Artist"
            pageType.contains("ALBUM") || pageType.contains("AUDIOBOOK") -> "Album"
            bid != null && (bid.startsWith("VL") || bid.startsWith("MPRE")) -> "Playlist"
            vid != null -> "Song"
            bid != null -> "Playlist"
            else -> return null
        }
        return when (kind) {
            "Song", "Video" -> {
                val t = trackFromRow(r) ?: return null
                SearchCard(kind, t.id, t.title, t.artist, t.thumb)
            }
            else -> {
                val id = bid ?: return null
                val subtitle = colRuns(r, 1).joinToString("") { it.optString("text") }.trim()
                    .ifEmpty { runsText(r.optJSONObject("subtitle")) }
                SearchCard(kind, id, title, subtitle, thumbOf(r))
            }
        }
    }

    private fun nextToken(resp: Any?): String? {
        val all = ArrayList<JSONObject>()
        walk(resp, all)
        for (d in all) {
            (ptr(d, "nextContinuationData", "continuation") as? String)?.let { return it }
            (ptr(d, "continuationCommand", "token") as? String)?.let { return it }
        }
        return null
    }

    private fun continuation(tok: String): JSONObject {
        val q = URLEncoder.encode(tok, "UTF-8")
        return call("browse", query = "&ctoken=$q&continuation=$q&type=next")
    }

    private fun checkSignedIn(resp: JSONObject) {
        val params = ptr(resp, "responseContext", "serviceTrackingParams") as? JSONArray ?: return
        for (i in 0 until params.length()) {
            val kv = params.optJSONObject(i)?.optJSONArray("params") ?: continue
            for (j in 0 until kv.length()) {
                val e = kv.optJSONObject(j) ?: continue
                if (e.optString("key") == "logged_in" && e.optString("value") != "1") {
                    throw IOException("YouTube says this session is signed out - please sign in again")
                }
            }
        }
    }

    /**
     * Search YouTube Music and return its playable songs in the exact order YouTube Music
     * returns them (same Songs-tab filter, no local re-ranking or filtering).
     */
    @Throws(IOException::class)
    fun search(query: String): List<Track> = searchSongs(query)

    // Limusic YouTube.SearchFilter values, byte for byte.
    private const val SONG_FILTER_PARAMS = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"
    private const val PLAYLIST_FILTER_PARAMS = "EgeKAQQoADgBagwQDhAKEAMQBRAJEAQ%3D"
    private const val VIDEO_FILTER_PARAMS = "EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D"
    private const val ALBUM_FILTER_PARAMS = "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"
    private const val ARTIST_FILTER_PARAMS = "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"
    private const val COMMUNITY_PLAYLIST_FILTER_PARAMS = "EgeKAQQoAEABagoQAxAEEAoQCRAF"
    private const val PODCAST_FILTER_PARAMS = "EgWKAQJQAWoIEBAQERADEBU%3D"

    /** Limusic YouTube.search: one filtered page, sent with Limusic's WEB_REMIX request exactly. */
    private fun searchResponse(query: String, params: String?): JSONObject {
        val extra = JSONObject().put("query", query)
        if (params != null) extra.put("params", params)
        // Search always runs signed out (same request as before sign-in), even when the app is signed in.
        return call("search", extra, limusic = true, signIn = false)
    }

    private fun LmSongItem.toTrack() = Track(
        id = id,
        title = title,
        artist = artists.joinToString(", ") { it.name },
        thumb = thumbnail,
        durationSec = durationSec ?: 0L,
    )

    private fun albumSubtitle(artists: List<LmArtist>, year: Int?): String =
        listOf(artists.joinToString(", ") { it.name }, year?.toString().orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" • ")

    private fun LmAlbumItem.toCard() = SearchCard("Album", browseId, title, albumSubtitle(artists, year), thumbnail)
    private fun LmArtistItem.toCard() = SearchCard("Artist", id, title, "", thumbnail)
    private fun LmPlaylistItem.toCard() = SearchCard("Playlist", id, title, author.name, thumbnail)
    private fun LmPodcastItem.toCard() = SearchCard("Podcast", id, title, author.name, thumbnail)

    /** Limusic parseSearchSong: every row must be a SongItem; server order, no local ranking. */
    private fun filteredSongs(query: String, params: String): List<LmSongItem> {
        val resp = searchResponse(query, params)
        return SearchJson.filteredItems(resp).map { item ->
            item as? LmSongItem ?: throw IOException("Search returned a non-song row")
        }
    }

    /** Limusic parseSearchVideo: every row must be a SongItem; server order. */
    private fun filteredVideos(query: String, params: String): List<Track> {
        val resp = searchResponse(query, params)
        return SearchJson.filteredItems(resp).map { item ->
            (item as? LmSongItem ?: throw IOException("Search returned a non-video row")).toTrack()
        }
    }

    /** Songs-only search through InnerTube: same filter and order as Limusic. */
    @Throws(IOException::class)
    fun searchSongs(query: String, limit: Int = Int.MAX_VALUE): List<Track> {
        if (query.isEmpty()) return emptyList()
        val tracks = filteredSongs(query, SONG_FILTER_PARAMS).map { it.toTrack() }
        return if (limit == Int.MAX_VALUE) tracks else tracks.take(limit)
    }

    /** Videos-only search through InnerTube: same filter and order as Limusic. */
    @Throws(IOException::class)
    fun searchVideos(query: String, limit: Int = Int.MAX_VALUE): List<Track> {
        if (query.isEmpty()) return emptyList()
        val tracks = filteredVideos(query, VIDEO_FILTER_PARAMS)
        return if (limit == Int.MAX_VALUE) tracks else tracks.take(limit)
    }

    /** Public playlist cards from an InnerTube playlist search, without NewPipe's page parse. */
    fun searchPlaylists(query: String, limit: Int = 6): List<PlaylistHint> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val resp = call("search", JSONObject().put("query", q).put("params", PLAYLIST_FILTER_PARAMS), signIn = false)
        val out = ArrayList<PlaylistHint>()
        fun addCard(r: JSONObject) {
            val b = navBrowse(r) ?: return
            if (!b.startsWith("VL")) return
            val title = colRuns(r, 0).joinToString("") { it.optString("text") }
                .ifEmpty { runsText(r.optJSONObject("title")) }
            if (title.isEmpty()) return
            val url = "https://www.youtube.com/playlist?list=${b.removePrefix("VL")}"
            if (out.none { it.url == url }) out += PlaylistHint(url, title, thumbOf(r))
        }
        for (key in listOf("musicResponsiveListItemRenderer", "musicTwoRowItemRenderer")) {
            for (any in findAll(resp, key)) (any as? JSONObject)?.let(::addCard)
        }
        return out.take(limit)
    }

    /** The playlist id from a YouTube URL (youtube.com / music.youtube.com) or a bare id. */
    fun playlistIdOf(input: String): String? {
        val raw = input.trim()
        if (raw.isEmpty()) return null
        if (raw.startsWith("http")) {
            return Regex("[?&]list=([A-Za-z0-9_-]+)").find(raw)?.groupValues?.get(1)
                ?.takeIf { it.isNotEmpty() }
        }
        return raw.removePrefix("VL").takeIf { it.matches(Regex("[A-Za-z0-9_-]{10,}")) }
    }

    /** Result of reading a public playlist for import. */
    data class PlaylistImport(val title: String, val url: String, val tracks: List<Track>)

    /** Title, link and tracks of a public YouTube playlist. */
    fun publicPlaylistForImport(urlOrId: String, limit: Int = 300): PlaylistImport {
        val id = playlistIdOf(urlOrId) ?: return PlaylistImport("", "", emptyList())
        val resp = call("browse", JSONObject().put("browseId", "VL$id"))
        var tracks = tracksIn(resp)
        var cur = resp
        for (page in 0 until 10) {
            if (tracks.size >= limit) break
            val tok = nextToken(cur) ?: break
            val more = continuation(tok)
            val t = tracksIn(more)
            if (t.isEmpty()) break
            tracks = tracks + t
            cur = more
        }
        var title = ""
        for (key in listOf("musicDetailHeaderRenderer", "musicResponsiveHeaderRenderer", "musicEditablePlaylistDetailHeaderRenderer", "musicTwoRowItemRenderer")) {
            val h = findAll(resp, key).firstOrNull() as? JSONObject ?: continue
            val t = runsText(h.optJSONObject("title"))
            if (t.isNotBlank()) { title = t; break }
        }
        return PlaylistImport(
            title = title.ifBlank { "YouTube playlist" },
            url = "https://www.youtube.com/playlist?list=$id",
            tracks = tracks.distinctBy { it.id }.take(limit),
        )
    }

    /** Tracks of a public playlist through InnerTube browse, accepting a URL or a playlist id. */
    fun publicPlaylistTracks(urlOrId: String, limit: Int = 30): List<Track> =
        publicPlaylistForImport(urlOrId, limit).tracks

    /** Deletes a playlist owned by the signed-in account, or removes a saved one from the library. */
    @Throws(IOException::class)
    fun deletePlaylist(playlistId: String) {
        val id = playlistId.removePrefix("VL")
        val res = runCatching {
            call("playlist/delete", JSONObject().put("playlistId", id), authRequired = true)
        }.getOrNull()
        val status = res?.optString("status").orEmpty()
        if (res != null && (status.isEmpty() || status == "STATUS_SUCCEEDED")) return
        // A playlist saved from someone else cannot be deleted: remove it from the library instead.
        val r = call(
            "like/removelike",
            JSONObject().put("target", JSONObject().put("playlistId", id)),
            authRequired = true,
        )
        val s = r.optString("status").orEmpty()
        if (s.isNotEmpty() && s != "STATUS_SUCCEEDED") {
            throw IOException("YouTube Music refused to remove the playlist ($s)")
        }
    }

    /** Live search suggestions from YouTube Music (music/get_search_suggestions). */
    fun searchSuggestions(input: String): List<String> {
        if (input.isBlank()) return emptyList()
        val json = call("music/get_search_suggestions", JSONObject().put("input", input.trim()), signIn = false)
        val out = ArrayList<String>()
        val contents = json.optJSONArray("contents") ?: return out
        for (i in 0 until contents.length()) {
            val section = contents.optJSONObject(i)?.optJSONObject("searchSuggestionsSectionRenderer") ?: continue
            val items = section.optJSONArray("contents") ?: continue
            for (j in 0 until items.length()) {
                val s = items.optJSONObject(j)?.optJSONObject("searchSuggestionRenderer") ?: continue
                // Prefer the clean query from the navigation endpoint; fall back to the display runs.
                val fromEndpoint = s.optJSONObject("navigationEndpoint")?.optJSONObject("searchEndpoint")?.optString("query")?.trim()?.takeIf { it.isNotEmpty() }
                val text = fromEndpoint
                    ?: s.optJSONObject("suggestion")?.optJSONArray("runs")
                        ?.let { runs -> (0 until runs.length()).joinToString("") { k -> runs.optJSONObject(k)?.optString("text").orEmpty() } }
                        ?.trim()
                if (!text.isNullOrBlank() && !out.contains(text)) out.add(text)
            }
        }
        return out
    }

    // ------------------------------------------------------------ Limusic-exact search

    /** Limusic getSearchDataAll/getSearchDataSong? No: unfiltered "All" tab, exact parse. */
    @Throws(IOException::class)
    fun searchAll(query: String): SearchAll {
        if (query.isEmpty()) return SearchAll()
        val resp = searchResponse(query, null)
        val page = SearchJson.toSearchAllPage(resp)
        val top =
            when (val t = page.top) {
                is LmSongItem -> SearchCard("Song", t.id, t.title, "", t.thumbnail)
                is LmAlbumItem -> SearchCard("Album", t.browseId, t.title, "", t.thumbnail)
                is LmArtistItem -> SearchCard("Artist", t.id, t.title, "", t.thumbnail)
                else -> null
            }
        return SearchAll(
            top = top,
            topSubtitle = page.topSubtitle.orEmpty(),
            topSongs = page.topSongs.map { it.toTrack() },
            albums = page.items.filterIsInstance<LmAlbumItem>().map { it.toCard() },
            artists = page.items.filterIsInstance<LmArtistItem>().map { it.toCard() },
            playlists = page.items.filterIsInstance<LmPlaylistItem>().map { it.toCard() },
        )
    }

    /** Limusic YouTube.search + parseSearchAlbum/Artist/Playlist/Podcast; order unchanged. */
    @Throws(IOException::class)
    fun searchCards(query: String, params: String, kind: String, limit: Int = Int.MAX_VALUE): List<SearchCard> {
        if (query.isEmpty()) return emptyList()
        val resp = searchResponse(query, params)
        val cards: List<SearchCard> =
            if (kind == "Podcast") {
                SearchJson.filteredPodcasts(resp).map { it.toCard() }
            } else {
                val items = SearchJson.filteredItems(resp)
                when (kind) {
                    "Album" -> items.map { (it as? LmAlbumItem ?: throw IOException("Search returned a non-album row")).toCard() }
                    "Artist" -> items.map { (it as? LmArtistItem ?: throw IOException("Search returned a non-artist row")).toCard() }
                    "Playlist" -> items.map { (it as? LmPlaylistItem ?: throw IOException("Search returned a non-playlist row")).toCard() }
                    "Video" -> items.map {
                        val t = it as? LmSongItem ?: throw IOException("Search returned a non-video row")
                        SearchCard("Video", t.id, t.title, t.artists.joinToString(", ") { a -> a.name }, t.thumbnail)
                    }
                    else -> emptyList()
                }
            }
        return if (limit == Int.MAX_VALUE) cards else cards.take(limit)
    }

    /** Filtered results for one Search screen tab, preserving YouTube Music's order. */
    @Throws(IOException::class)
    fun searchCategory(query: String, category: String, limit: Int = Int.MAX_VALUE): List<SearchCard> = when (category) {
        "Songs" -> searchSongs(query, limit).map { SearchCard("Song", it.id, it.title, it.artist, it.thumb) }
        "Videos" -> searchCards(query, VIDEO_FILTER_PARAMS, "Video", limit)
        "Albums" -> searchCards(query, ALBUM_FILTER_PARAMS, "Album", limit)
        "Artists" -> searchCards(query, ARTIST_FILTER_PARAMS, "Artist", limit)
        "Playlists" -> searchCards(query, COMMUNITY_PLAYLIST_FILTER_PARAMS, "Playlist", limit)
        "Podcasts" -> searchCards(query, PODCAST_FILTER_PARAMS, "Podcast", limit)
        else -> emptyList()
    }

    /** Live suggestions, exactly Limusic's two sections: text queries, then YouTube items. */
    @Throws(IOException::class)
    fun searchSuggestionsRich(input: String): SearchSuggestions {
        if (input.isEmpty()) return SearchSuggestions()
        // Limusic getSearchSuggestions uses ytClient(WEB_REMIX) with setLogin=false.
        val json = call("music/get_search_suggestions", JSONObject().put("input", input), limusic = true, signIn = false)
        val queries = SearchJson.suggestionQueries(json)
        val items =
            SearchJson.suggestionItems(json).mapNotNull { (kind, item) ->
                when (item) {
                    is LmSongItem -> SearchCard(kind, item.id, item.title, item.artists.joinToString(", ") { a -> a.name }, item.thumbnail)
                    is LmArtistItem -> item.toCard()
                    is LmAlbumItem -> item.toCard()
                    else -> null
                }
            }
        return SearchSuggestions(queries, items)
    }

    /** YouTube Music's real moods & genres categories for the Search explore grid. */
    @Throws(IOException::class)
    fun moodCategories(): List<SearchCard> {
        val resp = call("browse", JSONObject().put("browseId", "FEmusic_moods_and_genres"), signIn = false)
        val out = ArrayList<SearchCard>()
        val seen = HashSet<String>()
        for (any in findAll(resp, "musicNavigationButtonRenderer")) {
            val r = any as? JSONObject ?: continue
            val title = runsText(r.optJSONObject("buttonText")).ifEmpty { runsText(r.optJSONObject("title")) }
            val params = ptr(r, "clickCommand", "browseEndpoint", "params") as? String ?: continue
            if (title.isEmpty() || !seen.add(title)) continue
            out += SearchCard("Mood", params, title, "", thumbOf(r))
        }
        if (out.isEmpty()) {
            for (any in findAll(resp, "musicTwoRowItemRenderer")) {
                val r = any as? JSONObject ?: continue
                val title = runsText(r.optJSONObject("title"))
                val params = ptr(r, "navigationEndpoint", "browseEndpoint", "params") as? String ?: continue
                if (title.isEmpty() || !seen.add(title)) continue
                out += SearchCard("Mood", params, title, "", thumbOf(r))
            }
        }
        return out
    }

    // ------------------------------------------------------------ public API

    /** Who is signed in. Also proves the cookies are accepted. */
    @Throws(IOException::class)
    fun accountInfo(): Account {
        val resp = call("account/account_menu", authRequired = true)
        checkSignedIn(resp)
        val h = findAll(resp, "activeAccountHeaderRenderer").firstOrNull() as? JSONObject
            ?: throw IOException("Could not read the account - sign-in may be incomplete")
        val name = runsText(h.optJSONObject("accountName")).ifEmpty { "Signed in" }
        return Account(name, thumbOf(h))
    }

    private fun fetchTracks(browseId: String, limit: Int, authRequired: Boolean = true): List<Track> {
        val resp = call("browse", JSONObject().put("browseId", browseId), authRequired = authRequired)
        var tracks = tracksIn(resp)
        if (tracks.isEmpty() && Auth.loggedIn) checkSignedIn(resp)
        var cur = resp
        for (page in 0 until 12) {
            if (tracks.size >= limit) break
            val tok = nextToken(cur) ?: break
            val more = continuation(tok)
            val t = tracksIn(more)
            if (t.isEmpty()) break
            tracks = tracks + t
            cur = more
        }
        return tracks.distinctBy { it.id }
    }

    @Throws(IOException::class)
    fun liked(): List<Track> = fetchTracks("VLLM", 2000)

    @Throws(IOException::class)
    fun playlistTracks(browseId: String): List<Track> {
        // Search playlist cards carry Limusic's bare id ("VL" stripped); browse needs it back.
        val id =
            if (browseId.startsWith("VL") || browseId.startsWith("MPRE") || browseId.startsWith("MPSP")) browseId
            else "VL$browseId"
        // Public albums and playlists can be opened without signing in.
        return fetchTracks(id, 2000, authRequired = false)
    }

    @Throws(IOException::class)
    fun libraryPlaylists(): List<PlaylistCard> {
        val resp = call("browse", JSONObject().put("browseId", "FEmusic_liked_playlists"), authRequired = true)
        fun cards(n: Any?): List<PlaylistCard> = findAll(n, "musicTwoRowItemRenderer").mapNotNull { any ->
            val r = any as? JSONObject ?: return@mapNotNull null
            val b = navBrowse(r) ?: return@mapNotNull null
            if (!b.startsWith("VL") || b == "VLLM" || b == "VLSE") return@mapNotNull null
            val title = runsText(r.optJSONObject("title"))
            if (title.isEmpty()) return@mapNotNull null
            PlaylistCard(b, title, runsText(r.optJSONObject("subtitle")), thumbOf(r))
        }
        var out = cards(resp)
        if (out.isEmpty()) checkSignedIn(resp)
        var cur = resp
        for (page in 0 until 5) {
            val tok = nextToken(cur) ?: break
            val more = continuation(tok)
            val known = out.map { it.browseId }.toSet()
            val fresh = cards(more).filter { it.browseId !in known }
            if (fresh.isEmpty()) break
            out = out + fresh
            cur = more
        }
        return out
    }

    /** Like / unlike a song on the signed-in account (keeps YouTube Music's "Liked songs" in sync). */
    @Throws(IOException::class)
    fun setLike(videoId: String, like: Boolean) {
        call(if (like) "like/like" else "like/removelike", JSONObject().put("target", JSONObject().put("videoId", videoId)), authRequired = true)
    }

    /** YouTube Music home page as shelves of playable songs (signed in). */
    @Throws(IOException::class)
    fun home(): List<Shelf> {
        if (!Auth.loggedIn) throw IOException("Sign in required")
        val resp = call("browse", JSONObject().put("browseId", "FEmusic_home"), authRequired = true)
        val shelves = ArrayList<Shelf>()
        shelves += carouselShelves(resp)
        var cur = resp
        var tok = nextToken(cur)
        var page = 0
        // One extra page is enough for the home shelves; more pages only delay the first paint.
        while (page < 1 && tok != null) {
            val more = continuation(tok)
            shelves += carouselShelves(more)
            tok = nextToken(more)
            page++
        }
        if (shelves.isEmpty()) throw IOException("YouTube Music returned an empty home page.")
        return shelves
    }

    /** Radio / automix suggestions after [videoId]. */
    @Throws(IOException::class)
    fun nextRadio(seed: String, videoId: String): List<Track> {
        val body = JSONObject()
            .put("videoId", videoId)
            .put("playlistId", seed)
            .put("isAudioOnly", true)
            .put("tunerSettingValue", "AUTOMIX_SETTING_NORMAL")
            .put("watchEndpointMusicSupportedConfigs", JSONObject().put("watchEndpointMusicConfig", JSONObject().put("hasPersistentPlaylistPanel", true).put("musicVideoType", "MUSIC_VIDEO_TYPE_ATV")))
        return panelTracks(call("next", body))
    }

    /**
     * Playlist/album radio. Limusic's `radioSeedFor` uses `RDAMPL<id>`; Rustym asks the same `next`
     * endpoint with only the playlist id, because there is no single video seed yet.
     */
    @Throws(IOException::class)
    fun playlistRadio(playlistId: String, limit: Int = 40): List<Track> {
        val id = playlistId.removePrefix("VL").removePrefix("RDAMPL")
        if (id.isBlank()) return emptyList()
        val body = JSONObject()
            .put("playlistId", "RDAMPL$id")
            .put("isAudioOnly", true)
            .put("tunerSettingValue", "AUTOMIX_SETTING_NORMAL")
            .put("watchEndpointMusicSupportedConfigs", JSONObject().put("watchEndpointMusicConfig", JSONObject().put("hasPersistentPlaylistPanel", true).put("musicVideoType", "MUSIC_VIDEO_TYPE_ATV")))
        return panelTracks(call("next", body)).take(limit)
    }

    private fun panelTracks(resp: JSONObject): List<Track> {
        val out = ArrayList<Track>()
        for (p in findAll(resp, "playlistPanelVideoRenderer")) {
            val r = p as? JSONObject ?: continue
            if (r.has("unplayableText")) continue
            val id = r.optString("videoId")
            if (id.isEmpty()) continue
            val title = runsText(r.optJSONObject("title"))
            if (title.isEmpty()) continue
            val byline = r.optJSONObject("longBylineText")
            val runs = byline?.optJSONArray("runs")
            val plain = StringBuilder()
            if (runs != null) for (i in 0 until runs.length()) plain.append(runs.optJSONObject(i)?.optString("text").orEmpty())
            val artist = artistFromPlain(plain.toString())
            val dur = parseDur(runsText(r.optJSONObject("lengthText"))) ?: 0L
            out += Track(id, title, artist, thumbOf(r).ifEmpty { ytThumb(id) }, dur)
        }
        return out.distinctBy { it.id }
    }

    private fun carouselShelves(resp: JSONObject): List<Shelf> {
        val out = ArrayList<Shelf>()
        for (key in listOf("musicCarouselShelfRenderer", "musicImmersiveCarouselShelfRenderer")) {
            for (s in findAll(resp, key)) {
                val r = s as? JSONObject ?: continue
                val title = runsText(r.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")?.optJSONObject("title"))
                    .ifEmpty { "More" }
                val tracks = ArrayList<Track>()
                val contents = r.optJSONArray("contents") ?: continue
                for (i in 0 until contents.length()) {
                    val item = contents.optJSONObject(i) ?: continue
                    val two = item.optJSONObject("musicTwoRowItemRenderer")
                    if (two != null) {
                            val vid = ptr(two, "navigationEndpoint", "watchEndpoint", "videoId") as? String
                        if (vid != null) {
                            val tt = runsText(two.optJSONObject("title"))
                            if (tt.isNotEmpty()) {
                                val sub = runsText(two.optJSONObject("subtitle"))
                                tracks += Track(vid, tt, artistFromPlain(sub), thumbOf(two).ifEmpty { ytThumb(vid) }, 0L)
                            }
                        }
                    }
                    val responsive = item.optJSONObject("musicResponsiveListItemRenderer")
                    if (responsive != null) {
                        trackFromRow(responsive)?.let { tracks += it }
                    }
                }
                val deduped = tracks.distinctBy { it.id }
                if (deduped.isNotEmpty()) out += Shelf(title, deduped)
            }
        }
        return out
    }
}
