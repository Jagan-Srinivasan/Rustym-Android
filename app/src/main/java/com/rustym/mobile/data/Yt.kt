package com.rustym.mobile.data

import android.content.Context
import android.content.SharedPreferences
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.brotli.BrotliInterceptor
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.IOException
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

/**
 * YouTube / YouTube Music access. The fast path talks to YouTube's InnerTube JSON API directly,
 * like Limusic does: one small compressed JSON request instead of a full HTML page and script.
 * NewPipeExtractor stays as a fallback when the direct path fails. Every function blocks: call off
 * the main thread.
 */
object Yt {
    const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"

    private val pool = ConnectionPool()

    /** One shared client for the whole app: connection reuse, HTTP/2, gzip and brotli. */
    internal val http: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(pool)
        .addInterceptor(BrotliInterceptor)
        .readTimeout(45, TimeUnit.SECONDS)
        .connectTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * After a network switch (Wi-Fi to mobile) old idle connections lead nowhere, and a request on
     * one waits out its whole timeout. Drop them so the next request opens a fresh connection.
     */
    fun dropIdleConnections() {
        runCatching { pool.evictAll() }
    }

    private class OkDownloader : Downloader() {
        override fun execute(request: Request): Response {
            val body = request.dataToSend()?.toRequestBody()
            val builder = okhttp3.Request.Builder()
                .method(request.httpMethod(), body)
                .url(request.url())
                .addHeader("User-Agent", USER_AGENT)
            request.headers()?.forEach { (name, values) ->
                builder.removeHeader(name)
                values.forEach { builder.addHeader(name, it) }
            }
            return http.newCall(builder.build()).execute().use { resp ->
                if (resp.code == 429) throw ReCaptchaException("YouTube asked for a captcha (HTTP 429)", request.url())
                Response(
                    resp.code,
                    resp.message,
                    resp.headers.toMultimap(),
                    resp.body?.string(),
                    resp.request.url.toString(),
                )
            }
        }
    }

    @Volatile private var ready = false
    @Volatile private var prefs: SharedPreferences? = null
    @Volatile private var cacheLoaded = false

    fun init() {
        if (ready) return
        synchronized(this) {
            if (ready) return
            org.schabi.newpipe.extractor.NewPipe.init(OkDownloader())
            ready = true
        }
    }

    /** Keep the app context so resolved stream URLs survive app restarts. */
    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(STREAM_PREFS, Context.MODE_PRIVATE)
            loadStreamCache()
        }
        init()
    }

    private val idRegex = Regex("[?&]v=([A-Za-z0-9_-]{11})")

    private fun toTrack(item: StreamInfoItem): Track? {
        val id = idRegex.find(item.url)?.groupValues?.get(1) ?: return null
        val thumb = item.thumbnails.maxByOrNull { it.height }?.url.orEmpty()
        return Track(id, item.name.orEmpty(), item.uploaderName.orEmpty().removeSuffix(" - Topic"), thumb, item.duration.coerceAtLeast(0))
    }

    private fun newPipeSearchWith(query: String, filter: String): List<Track> {
        val service = ServiceList.YouTube
        val handler = service.searchQHFactory.fromQuery(query, listOf(filter), "")
        val info = SearchInfo.getInfo(service, handler)
        return info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack)
    }

    /** Songs from YouTube Music; falls back to normal YouTube videos if the music filter finds nothing. */
    fun search(query: String): List<Track> {
        init()
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        // Fast path: InnerTube songs search, ranked by relevance.
        val fast = runCatching { Ytm.searchSongs(q) }.getOrDefault(emptyList())
        if (fast.isNotEmpty()) return fast.distinctBy { it.id }
        val songs = runCatching { newPipeSearchWith(q, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS) }.getOrDefault(emptyList())
        if (songs.isNotEmpty()) return SearchRank.rank(q, songs)
        val videos = newPipeSearchWith(q, YoutubeSearchQueryHandlerFactory.VIDEOS).filter { it.durationSec in 30..900 }
        return SearchRank.rank(q, videos)
    }

    /** Search with an explicit NewPipe filter (songs, playlists, etc.). */
    fun searchWithFilter(query: String, filter: String, limit: Int = 30): List<Track> {
        init()
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        if (filter == YoutubeSearchQueryHandlerFactory.MUSIC_SONGS) {
            val fast = runCatching { Ytm.searchSongs(q, limit) }.getOrDefault(emptyList())
            if (fast.isNotEmpty()) return fast.distinctBy { it.id }.take(limit)
        }
        return newPipeSearchWith(q, filter).distinctBy { it.id }.take(limit)
    }

    /**
     * Tracks YouTube itself offers after [videoId]. Fast path is YouTube Music's radio (`next`),
     * which is one JSON request; NewPipe's watch-page collector stays as fallback.
     */
    @Throws(Exception::class)
    fun related(videoId: String, limit: Int = 20): List<Track> {
        init()
        val fast = runCatching { Ytm.nextRadio("RDAMVM$videoId", videoId) }.getOrDefault(emptyList())
        if (fast.isNotEmpty()) {
            return fast.filter { it.id != videoId && it.durationSec in 20..3600 }
                .distinctBy { it.id }
                .take(limit)
        }
        val extractor = ServiceList.YouTube.getStreamExtractor(WATCH_URL + videoId)
        extractor.fetchPage()
        return extractor.relatedItems?.items.orEmpty()
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull(::toTrack)
            .filter { it.id != videoId && it.durationSec in 20..3600 }
            .distinctBy { it.id }
            .take(limit)
    }

    /** Public playlist cards for a discovery query (e.g. "chill mixes"). */
    @Throws(Exception::class)
    fun playlistHints(query: String, limit: Int = 6): List<PlaylistHint> {
        init()
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val fast = runCatching { Ytm.searchPlaylists(q, limit) }.getOrDefault(emptyList())
        if (fast.isNotEmpty()) return fast
        val service = ServiceList.YouTube
        val handler = service.searchQHFactory.fromQuery(q, listOf(YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS), "")
        val info = SearchInfo.getInfo(service, handler)
        return info.relatedItems.filterIsInstance<PlaylistInfoItem>().mapNotNull { item ->
            val url = item.url.takeIf { it.startsWith("http") } ?: return@mapNotNull null
            val title = item.name.orEmpty().ifBlank { return@mapNotNull null }
            val thumb = item.thumbnails.maxByOrNull { it.height }?.url.orEmpty()
            PlaylistHint(url, title, thumb)
        }.distinctBy { it.url }.take(limit)
    }

    /** Tracks inside a public playlist, accepting either a full URL or a playlist id. */
    @Throws(Exception::class)
    fun playlistTracks(urlOrId: String, limit: Int = 30): List<Track> {
        init()
        val raw = urlOrId.trim()
        if (raw.isEmpty()) return emptyList()
        val fast = runCatching { Ytm.publicPlaylistTracks(raw, limit) }.getOrDefault(emptyList())
        if (fast.isNotEmpty()) return fast
        val url = if (raw.startsWith("http")) raw else "https://www.youtube.com/playlist?list=$raw"
        val info = PlaylistInfo.getInfo(ServiceList.YouTube, url)
        return info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack)
            .distinctBy { it.id }.take(limit)
    }

    // ---- stream URLs ----

    private const val STREAM_PREFS = "rustym_stream_cache"

    private class Cached(val url: String, val exp: Long)

    private val streamCache = ConcurrentHashMap<String, Cached>()
    private val resolving = ConcurrentHashMap<String, FutureTask<String>>()

    private fun loadStreamCache() {
        if (cacheLoaded) return
        synchronized(streamCache) {
            if (cacheLoaded) return
            cacheLoaded = true
            val raw = prefs?.getString("streams", null) ?: return
            runCatching {
                val o = JSONObject(raw)
                val now = System.currentTimeMillis()
                o.keys().forEach { id ->
                    val e = o.optJSONObject(id) ?: return@forEach
                    val url = e.optString("url")
                    val exp = e.optLong("exp", 0L)
                    if (url.isNotEmpty() && exp > now) streamCache[id] = Cached(url, exp)
                }
            }
        }
    }

    private fun saveStreamCache() {
        val p = prefs ?: return
        runCatching {
            val o = JSONObject()
            val now = System.currentTimeMillis()
            streamCache.forEach { (id, c) -> if (c.exp > now) o.put(id, JSONObject().put("url", c.url).put("exp", c.exp)) }
            p.edit().putString("streams", o.toString()).apply()
        }
    }

    private fun putStream(videoId: String, url: String, exp: Long) {
        // Keep the saved table small; clear the stale rows instead of growing forever.
        if (streamCache.size > 300) {
            val now = System.currentTimeMillis()
            streamCache.entries.removeAll { it.value.exp <= now }
            if (streamCache.size > 300) streamCache.clear()
        }
        streamCache[videoId] = Cached(url, exp)
        saveStreamCache()
    }

    /** Forget a cached stream URL so the next lookup gets a fresh link. */
    fun invalidateStream(videoId: String) {
        streamCache.remove(videoId)
        saveStreamCache()
    }

    // ---- InnerTube player (direct stream URLs without cipher or PoToken) ----

    private data class ItClient(
        val name: String,
        val version: String,
        val apiKey: String,
        val userAgent: String,
        val xClientName: Int,
        val osName: String,
        val osVersion: String,
        val deviceMake: String?,
        val deviceModel: String?,
    )

    private val visionOs = ItClient(
        name = "VISIONOS",
        version = "0.1",
        apiKey = "",
        userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
        xClientName = 101,
        osName = "visionOS",
        osVersion = "1.3.21O771",
        deviceMake = "Apple",
        deviceModel = "RealityDevice14,1",
    )

    /** VISIONOS 1.02, asked only when 0.1 refuses (same order as Limusic). */
    private val visionOs102 = visionOs.copy(
        version = "1.02",
        userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
        osVersion = "26.5.23O471",
        deviceModel = "RealityDevice17,1",
    )

    // ---- visitor id ----
    // The player refuses anonymous requests that carry no visitor id with a bot check.
    // Fetch one id once (signed out), save it, and reuse it, like Limusic does.

    private const val VISITOR_KEY = "visitor"
    private val visitorRegex = Regex("^Cg[stuv][A-Za-z0-9_-]{15,}")
    @Volatile private var visitor: String? = null

    private fun collectStrings(n: Any?, out: MutableList<String>) {
        when (n) {
            is String -> out.add(n)
            is JSONArray -> for (i in 0 until n.length()) collectStrings(n.opt(i), out)
            is JSONObject -> n.keys().forEach { collectStrings(n.opt(it), out) }
        }
    }

    private fun visitorId(): String? {
        visitor?.let { return it }
        synchronized(this) {
            visitor?.let { return it }
            val saved = prefs?.getString(VISITOR_KEY, null)
            if (!saved.isNullOrEmpty()) {
                visitor = saved
                return saved
            }
            val fetched = runCatching {
                val req = okhttp3.Request.Builder()
                    .url("https://music.youtube.com/sw.js_data")
                    .header("User-Agent", visionOs.userAgent)
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val text = resp.body?.string().orEmpty()
                    val cut = text.indexOf(")]}'")
                    val src = (if (cut >= 0) text.substring(cut + 4) else text).trim()
                    val out = ArrayList<String>()
                    collectStrings(JSONArray(src), out)
                    out.firstOrNull { visitorRegex.containsMatchIn(it) }
                }
            }.getOrNull()
            if (!fetched.isNullOrEmpty()) {
                visitor = fetched
                prefs?.edit()?.putString(VISITOR_KEY, fetched)?.apply()
            }
            return fetched
        }
    }

    /** Fetch the visitor id in the background so the first song does not wait for it. */
    fun warmUp() {
        runCatching { visitorId() }
    }

    private fun innerTubePlayer(client: ItClient, videoId: String, visitor: String?): JSONObject {
        val gl = Locale.getDefault().country.ifEmpty { "US" }
        val clientJson = JSONObject()
            .put("clientName", client.name)
            .put("clientVersion", client.version)
            .put("userAgent", client.userAgent)
            .put("gl", gl)
            .put("hl", "en")
            .put("osName", client.osName)
            .put("osVersion", client.osVersion)
        client.deviceMake?.let { clientJson.put("deviceMake", it) }
        client.deviceModel?.let { clientJson.put("deviceModel", it) }
        if (!visitor.isNullOrEmpty()) clientJson.put("visitorData", visitor)
        val body = JSONObject()
            .put("context", JSONObject().put("client", clientJson))
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
        val rb = okhttp3.Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/player?prettyPrint=false")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", client.userAgent)
            .header("Content-Type", "application/json")
            .header("X-Goog-Api-Format-Version", "1")
            .header("X-YouTube-Client-Name", "${client.xClientName}")
            .header("X-YouTube-Client-Version", client.version)
            .header("X-Origin", "https://music.youtube.com")
            .header("Origin", "https://music.youtube.com")
        if (!visitor.isNullOrEmpty()) rb.header("X-Goog-Visitor-Id", visitor)
        return http.newCall(rb.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("YouTube Music player replied HTTP ${resp.code}")
            val text = resp.body?.string().orEmpty()
            try { JSONObject(text) } catch (e: Exception) { throw IOException("YouTube Music sent an unreadable reply") }
        }
    }

    /** The best audio-only format in [streamingData], preferring AAC/M4A then highest bitrate. */
    private fun pickAudioFormat(sd: JSONObject): JSONObject? {
        val all = ArrayList<JSONObject>()
        for (key in listOf("adaptiveFormats", "formats")) {
            val arr = sd.optJSONArray(key) ?: continue
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { all += it }
        }
        val withUrl = all.filter { it.optString("url").isNotEmpty() }
        val audioOnly = withUrl.filter { it.optString("mimeType").startsWith("audio/") }
        val pool = if (audioOnly.isNotEmpty()) audioOnly else withUrl
        return pool.maxWithOrNull(
            compareBy<JSONObject>(
                { it.optString("mimeType").startsWith("audio/mp4") },
                { it.optLong("bitrate") },
            ),
        )
    }

    private fun audioFromPlayer(resp: JSONObject): Pair<String, Long>? {
        val sd = resp.optJSONObject("streamingData") ?: return null
        val best = pickAudioFormat(sd) ?: return null
        val url = best.optString("url").takeIf { it.isNotEmpty() } ?: return null
        val ttlSec = sd.optLong("expiresInSeconds", 0L).takeIf { it > 0L } ?: (6L * 3600L)
        // Refresh a little before YouTube's own expiry.
        val exp = System.currentTimeMillis() + (ttlSec - 60L).coerceAtLeast(60L) * 1000L
        return url to exp
    }

    /** Direct InnerTube resolve: VISIONOS gives ready-to-play URLs with no cipher and no PoToken. */
    private fun innerTubeAudio(videoId: String): Pair<String, Long>? {
        val vd = visitorId()
        for (client in listOf(visionOs, visionOs102)) {
            val resp = runCatching { innerTubePlayer(client, videoId, vd) }.getOrNull() ?: continue
            val status = resp.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
            if (status != "OK") continue
            audioFromPlayer(resp)?.let { return it }
        }
        return null
    }

    /** NewPipe stream lookup kept as fallback for the rare case InnerTube refuses every client. */
    private fun newPipeAudio(videoId: String): String {
        val info = StreamInfo.getInfo(WATCH_URL + videoId)
        val usable = info.audioStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
        val best = usable.maxWithOrNull(compareBy<AudioStream>({ it.format == MediaFormat.M4A }, { it.averageBitrate }))
            ?: throw IOException("No playable audio stream for this track")
        return best.content
    }

    private fun resolveFresh(videoId: String): String {
        val direct = innerTubeAudio(videoId)
        if (direct != null) {
            putStream(videoId, direct.first, direct.second)
            return direct.first
        }
        val url = try {
            newPipeAudio(videoId)
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException("Could not load stream info: ${e.message}", e)
        }
        putStream(videoId, url, System.currentTimeMillis() + 3L * 60L * 60L * 1000L)
        return url
    }

    private fun awaitStream(task: FutureTask<String>): String = try {
        task.get()
    } catch (e: ExecutionException) {
        throw (e.cause as? IOException) ?: IOException(e.cause?.message ?: "Could not load stream info", e.cause)
    } catch (e: InterruptedException) {
        Thread.currentThread().interrupt()
        throw IOException("Interrupted while loading stream", e)
    }

    /**
     * Direct audio URL for a video id. The URL is cached (in memory and on disk) until YouTube's
     * own expiry, and two callers asking for the same song at once share one network request.
     */
    @Throws(IOException::class)
    fun audioUrl(videoId: String): String {
        init()
        loadStreamCache()
        val now = System.currentTimeMillis()
        streamCache[videoId]?.let { if (now < it.exp) return it.url }
        val task = FutureTask<String>(Callable { resolveFresh(videoId) })
        val running = resolving.putIfAbsent(videoId, task)
        if (running == null) {
            try {
                task.run()
                return awaitStream(task)
            } finally {
                resolving.remove(videoId, task)
            }
        }
        return awaitStream(running)
    }
}
