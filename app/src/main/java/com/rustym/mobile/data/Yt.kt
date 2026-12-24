package com.rustym.mobile.data

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** Talks to YouTube / YouTube Music through NewPipeExtractor. Every function blocks: call off the main thread. */
object Yt {
    const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"

    private val http = OkHttpClient.Builder()
        .readTimeout(45, TimeUnit.SECONDS)
        .connectTimeout(20, TimeUnit.SECONDS)
        .build()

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

    fun init() {
        if (ready) return
        synchronized(this) {
            if (ready) return
            org.schabi.newpipe.extractor.NewPipe.init(OkDownloader())
            ready = true
        }
    }

    private val idRegex = Regex("[?&]v=([A-Za-z0-9_-]{11})")

    private fun toTrack(item: StreamInfoItem): Track? {
        val id = idRegex.find(item.url)?.groupValues?.get(1) ?: return null
        val thumb = item.thumbnails.maxByOrNull { it.height }?.url.orEmpty()
        return Track(id, item.name.orEmpty(), item.uploaderName.orEmpty().removeSuffix(" - Topic"), thumb, item.duration.coerceAtLeast(0))
    }

    private fun searchWith(query: String, filter: String): List<Track> {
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
        val songs = runCatching { searchWith(q, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS) }.getOrDefault(emptyList())
        if (songs.isNotEmpty()) return songs
        return searchWith(q, YoutubeSearchQueryHandlerFactory.VIDEOS).filter { it.durationSec in 30..900 }
    }

    /** Search with an explicit NewPipe filter (songs, playlists, etc.). */
    fun searchWithFilter(query: String, filter: String, limit: Int = 30): List<Track> {
        init()
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return searchWith(q, filter).distinctBy { it.id }.take(limit)
    }

    /**
     * Tracks YouTube itself offers after [videoId]. This is the signed-out equivalent of
     * Limusic's radio seed, and is what keeps autoplay moving when no account is present.
     */
    @Throws(Exception::class)
    fun related(videoId: String, limit: Int = 20): List<Track> {
        init()
        // StreamInfo.getInfo() also resolves audio/video streams and ciphers, which is far too
        // expensive for recommendations. The extractor's related-items collector stops at the
        // watch page and still gives us the same suggested songs.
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
        val url = if (raw.startsWith("http")) raw else "https://www.youtube.com/playlist?list=$raw"
        val info = PlaylistInfo.getInfo(ServiceList.YouTube, url)
        return info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack)
            .distinctBy { it.id }.take(limit)
    }

    // ---- stream URLs ----

    private class Cached(val url: String, val at: Long)

    private val streamCache = ConcurrentHashMap<String, Cached>()
    private const val TTL_MS = 3 * 60 * 60 * 1000L // YouTube links live ~6 h; refresh earlier

    /** Forget a cached stream URL so the next lookup gets a fresh link. */
    fun invalidateStream(videoId: String) {
        streamCache.remove(videoId)
    }

    /** Direct audio URL for a video id (prefers AAC/M4A, highest bitrate). */
    @Throws(IOException::class)
    fun audioUrl(videoId: String): String {
        init()
        val now = System.currentTimeMillis()
        streamCache[videoId]?.let { if (now - it.at < TTL_MS) return it.url }
        val info = try {
            StreamInfo.getInfo(WATCH_URL + videoId)
        } catch (e: Exception) {
            throw IOException("Could not load stream info: ${e.message}", e)
        }
        val usable = info.audioStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
        val best = usable.maxWithOrNull(compareBy<AudioStream>({ it.format == MediaFormat.M4A }, { it.averageBitrate }))
            ?: throw IOException("No playable audio stream for this track")
        streamCache[videoId] = Cached(best.content, now)
        return best.content
    }
}
