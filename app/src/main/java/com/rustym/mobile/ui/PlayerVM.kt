package com.rustym.mobile.ui

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.rustym.mobile.data.Account
import com.rustym.mobile.data.Auth
import com.rustym.mobile.data.HomeCache
import com.rustym.mobile.data.Library
import com.rustym.mobile.data.PlaylistCard
import com.rustym.mobile.data.Shelf
import com.rustym.mobile.data.Yt
import com.rustym.mobile.data.Ytm
import com.rustym.mobile.data.Recommendations
import com.rustym.mobile.data.QueueRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import com.rustym.mobile.data.Track
import com.rustym.mobile.data.SpotifyImport
import com.rustym.mobile.data.toMediaItem
import com.rustym.mobile.data.toTrack
import com.rustym.mobile.data.thumbnailFor
import com.rustym.mobile.playback.PlaybackService
import com.rustym.mobile.playback.AudioCache
import com.rustym.mobile.playback.QueueSession
import com.rustym.mobile.playback.SavedPlayback
import androidx.palette.graphics.Palette as AndroidPalette
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import java.net.URL
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl
import org.json.JSONObject
import org.json.JSONArray
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Home mood chips and their search queries. Home content is loaded once per ViewModel/app open. */
val HomeMoods = linkedMapOf(
    "All" to "top hits this week",
    "Relax" to "relaxing soft songs",
    "Sleep" to "sleep music calm",
    "Energize" to "workout energy hits",
    "Romance" to "romantic love songs",
)

private val MoodQueryPools: Map<String, List<String>> = mapOf(
    "All" to listOf(
        "top hits this week", "new music mix", "trending songs now", "viral hits music",
        "best new songs", "popular songs right now", "global hits playlist", "fresh pop hits",
    ),
    "Relax" to listOf(
        "relaxing soft songs", "chill acoustic songs", "lofi chill mix", "calm evening music",
        "peaceful indie songs", "easy listening music", "soft pop chill", "relaxing vibe songs",
    ),
    "Sleep" to listOf(
        "sleep music calm", "ambient sleep sounds", "soft piano sleep", "night calm music",
        "deep sleep relaxing music", "dreamy ambient music", "calm instrumental sleep", "soothing night songs",
    ),
    "Energize" to listOf(
        "workout energy hits", "pump up songs", "high energy pop", "gym motivation music",
        "upbeat hits", "dance workout music", "hype songs", "energetic pop hits",
    ),
    "Romance" to listOf(
        "romantic love songs", "love ballads", "romantic hits", "soft love songs",
        "romantic acoustic", "best love songs", "r&b love songs", "romantic pop songs",
    ),
)

private val TrendingQueryPool = listOf(
    "Trending hits", "New music this week", "Top charts songs", "Viral songs now",
    "Hot new releases", "Trending music mix",
)

private fun pickMoodQueries(mood: String, count: Int): List<String> {
    val pool = MoodQueryPools[mood] ?: listOf(HomeMoods[mood] ?: "top hits this week")
    return pool.shuffled().take(count.coerceAtLeast(1))
}

private fun pickTrendingQuery(): String = TrendingQueryPool.random()

/** Connects the UI to PlaybackService and exposes the player state to Compose. */
class PlayerVM(app: Application) : AndroidViewModel(app) {
    private val library = Library(app)
    private val libraryPrefs = app.getSharedPreferences("library", android.content.Context.MODE_PRIVATE)
    private val libraryListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            // The playback service writes favourites, recent and stats, also while the app is closed.
            "favorites" -> favorites = library.favorites()
            "recent" -> recent = library.recent()
        }
    }
    private var controller: MediaController? = null
    private var cleared = false
    // Actions queued while the MediaController is still connecting; all run in order.
    private val pending = ArrayList<() -> Unit>()

    var current by mutableStateOf<Track?>(null); private set
    var isPlaying by mutableStateOf(false); private set
    var isLoading by mutableStateOf(false); private set
    var shuffle by mutableStateOf(false); private set
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF); private set
    var queue by mutableStateOf<List<Track>>(emptyList()); private set
    var queueIndex by mutableIntStateOf(0); private set
    var favorites by mutableStateOf(library.favorites()); private set
    var recent by mutableStateOf(library.recent()); private set
    var message by mutableStateOf<String?>(null)
    var playbackSpeed by mutableStateOf(1f); private set
    var sleepTimerMinutes by mutableIntStateOf(0); private set
    var lyricsText by mutableStateOf(""); private set
    var lyricsLoading by mutableStateOf(false); private set
    var lyricsNotFound by mutableStateOf(false); private set
    var lyricsSource by mutableStateOf(""); private set
    private var lyricsJob: Job? = null
    private val lyricsHttp = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()
    private val noLyricsMarker = "__RUSTYM_NO_SYNCED_LYRICS__"
    var crossfadeSeconds by mutableIntStateOf(0); private set
    private var crossfadeJob: Job? = null
    private var fadeBaseVolume: Float? = null
    private var sleepJob: Job? = null
    private val settings = app.getSharedPreferences("rustym_settings", android.content.Context.MODE_PRIVATE)
    private val lyricsPrefs = app.getSharedPreferences("rustym_lyrics", android.content.Context.MODE_PRIVATE)
    private val statsPrefs = app.getSharedPreferences("rustym_stats", android.content.Context.MODE_PRIVATE)
    private val statsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            "play_counts" -> loadStatsFromPrefs()
            "listening_ms" -> totalListeningMs = statsPrefs.getLong("listening_ms", 0L)
        }
    }

    /** Lyrics on/off: when off, nothing is fetched or shown on the Now Playing screen. */
    var lyricsEnabled by mutableStateOf(settings.getBoolean("lyrics_enabled", true)); private set
    fun updateLyricsEnabled(enabled: Boolean) {
        lyricsEnabled = enabled
        settings.edit().putBoolean("lyrics_enabled", enabled).apply()
        if (!enabled) {
            lyricsJob?.cancel()
            lyricsText = ""
            lyricsSource = ""
            lyricsLoading = false
            lyricsNotFound = false
            runCatching { com.rustym.mobile.playback.PlayerWidget.updateLyric(getApplication(), "", "") }
        } else {
            current?.let { loadLyrics(it) }
        }
    }
    private val playCounts = mutableMapOf<String, Int>()
    private val statsTracks = mutableMapOf<String, Track>()
    var totalListeningMs by mutableStateOf(statsPrefs.getLong("listening_ms", 0L)); private set
    var topPlayed by mutableStateOf<List<Pair<Track, Int>>>(emptyList()); private set
    var trackedSongCount by mutableIntStateOf(0); private set

    /** Autoplay keeps extending the queue from YouTube's radio when it runs low. */
    var autoplay by mutableStateOf(settings.getBoolean("autoplay", true)); private set
    var radioSource by mutableStateOf<String?>(null); private set

    /** When on, swiping Rustym away (or leaving the app) stops the music instead of playing on. */
    var stopOnExit by mutableStateOf(settings.getBoolean("stop_on_exit", false)); private set

    // ---- Google account / YouTube Music library ----
    var account by mutableStateOf<Account?>(null); private set
    var liked by mutableStateOf<List<Track>?>(null); private set
    var playlists by mutableStateOf<List<PlaylistCard>?>(null); private set
    var openedPlaylist by mutableStateOf<PlaylistCard?>(null); private set
    var openedTracks by mutableStateOf<List<Track>?>(null); private set
    var ytLoading by mutableStateOf(false); private set
    var ytError by mutableStateOf<String?>(null); private set

    // ---- Home ----
    // Kept in the ViewModel so switching tabs never reloads the home page. A new ViewModel (app
    // reopened/process restarted) loads once; pull-to-refresh is the only explicit reload.
    var homeMood by mutableStateOf("All"); private set
    var homePicks by mutableStateOf<List<Track>?>(null); private set
    var homeShelves by mutableStateOf<List<Shelf>?>(null); private set
    var homeTrending by mutableStateOf<List<Track>?>(null); private set
    var homeFailed by mutableStateOf(false); private set
    var homeRefreshing by mutableStateOf(false); private set
    private var homeLoadStarted = false
    private var homeJob: Job? = null
    private var trendingJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            refresh(rebuildQueue = events.contains(Player.EVENT_TIMELINE_CHANGED))
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // Recent, stats, autoplay and listening time are handled by PlaybackService,
            // so they keep working after the app is swiped away. Only the cover colour is UI work.
            mediaItem?.let { loadArtworkAccent(it.toTrack().thumb) }
        }

        override fun onPlayerError(error: PlaybackException) {
            // Online songs are retried by PlaybackService before they are skipped.
            message = if (current?.isLocal == true) "Couldn't play that track - skipping"
                else "Slow connection - retrying…"
        }
    }

    init {
        libraryPrefs.registerOnSharedPreferenceChangeListener(libraryListener)
        statsPrefs.registerOnSharedPreferenceChangeListener(statsListener)
        // The session loads off-thread; this may fire during startup or a moment later.
        Auth.onReady {
            if (Auth.loggedIn) {
                account = Account("Signed in", "")
                // Favourites are already loaded from disk. Show the cached YouTube likes immediately
                // instead of blanking the list while a 2,000-song library is fetched again.
                liked = favorites.filterNot { it.isLocal }.takeIf { it.isNotEmpty() }
                viewModelScope.launch {
                    runCatching { withContext(Dispatchers.IO) { Ytm.accountInfo() } }
                        .onSuccess {
                            account = it
                            loadLiked(force = true)
                        }
                        .onFailure { if (it.message.orEmpty().contains("sign in again")) signOut() }
                }
            }
            // Show the last saved Home page at once, then refresh it in the background.
            val cached = HomeCache.load(getApplication(), Auth.loggedIn, homeMood)
            if (cached != null && homePicks == null) {
                homePicks = cached.picks
                homeShelves = cached.shelves
                if (homeTrending.isNullOrEmpty()) homeTrending = cached.trending.takeIf { it.isNotEmpty() }
            }
            // Wait for the session to be known so the first load uses the right source, then load
            // home exactly once for this app open.
            loadHome()
        }
        playbackSpeed = settings.getFloat("playback_speed", 1f).coerceIn(0.75f, 2f)
        crossfadeSeconds = settings.getInt("crossfade_seconds", 0)
        // Restore the sleep timer state; the playback service owns the real timer.
        sleepTimerMinutes = settings.getInt("sleep_minutes", 0)
        if (sleepTimerMinutes > 0) {
            val left = settings.getLong("sleep_until_ms", 0L) - System.currentTimeMillis()
            if (left > 0) {
                sleepJob = viewModelScope.launch {
                    delay(left)
                    sleepTimerMinutes = 0
                    settings.edit().remove("sleep_minutes").apply()
                }
            } else {
                sleepTimerMinutes = 0
                settings.edit().remove("sleep_minutes").remove("sleep_until_ms").apply()
            }
        }
        loadStatsFromPrefs()
        connectController()
    }

    /** Connects (or reconnects) the MediaController to the playback service. */
    private fun connectController() {
        if (cleared) return
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    // Releasing the controller in onCleared also lands here; ignore that.
                    if (cleared || this@PlayerVM.controller !== controller) return
                    this@PlayerVM.controller = null
                    message = "Playback service restarted - reconnecting"
                    // Give a stopped service a moment to come back before connecting again.
                    viewModelScope.launch {
                        delay(500)
                        connectController()
                    }
                }
            })
            .buildAsync()
        future.addListener({
            val c = runCatching { future.get() }.getOrNull()
            if (c == null) {
                // Connection failed (service not ready yet): tell the user and try again.
                if (!cleared && controller == null) {
                    message = "Playback service not ready - reconnecting"
                    viewModelScope.launch {
                        delay(1000)
                        if (!cleared && controller == null) connectController()
                    }
                }
                return@addListener
            }
            if (cleared) { c.release(); return@addListener }
            controller = c
            c.addListener(listener)
            c.setPlaybackSpeed(playbackSpeed)
            restoreSavedPlayback(c)
            refresh(rebuildQueue = true)
            val queued = pending.toList()
            pending.clear()
            queued.forEach { it() }
        }, ContextCompat.getMainExecutor(ctx))
    }

    private var restoreChecked = false

    /**
     * When the service has no queue (app was closed or stopped), load the last saved queue so
     * the last played song shows in the mini player. It stays paused until the user presses play.
     */
    private fun restoreSavedPlayback(c: MediaController) {
        if (restoreChecked) return
        restoreChecked = true
        if (c.mediaItemCount > 0) return
        val saved = SavedPlayback.load(getApplication()) ?: return
        QueueSession.sourceId = saved.sourceId
        QueueSession.sourceName = saved.sourceName
        radioSource = saved.sourceName
        c.setMediaItems(saved.tracks.map { it.toMediaItem() }, saved.index, saved.positionMs)
        // No prepare() or play() here: the stream is resolved only when the user presses play.
    }

    private fun refresh(rebuildQueue: Boolean) {
        val c = controller ?: return
        // Keep the pause icon while the next song loads during a swipe or skip.
        isPlaying = c.isPlaying || (c.playWhenReady && c.playbackState == Player.STATE_BUFFERING)
        isLoading = c.playbackState == Player.STATE_BUFFERING
        shuffle = c.shuffleModeEnabled
        repeatMode = c.repeatMode
        val oldTrackId = current?.id
        current = c.currentMediaItem?.toTrack()
        current?.let {
            if (it.id != oldTrackId) {
                loadArtworkAccent(it.thumb)
                loadLyrics(it)
            }
        }
        queueIndex = c.currentMediaItemIndex
        if (rebuildQueue) queue = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toTrack() }
    }

    /** Read play counts and listening time from storage (updated by the playback service). */
    private fun loadStatsFromPrefs() {
        runCatching {
            playCounts.clear()
            statsTracks.clear()
            val saved = JSONArray(statsPrefs.getString("play_counts", "[]"))
            for (i in 0 until saved.length()) {
                val item = saved.getJSONObject(i)
                val id = item.getString("id")
                playCounts[id] = item.optInt("count")
                if (item.has("title")) {
                    statsTracks[id] = Track(id, item.optString("title"), item.optString("artist"), item.optString("thumb"), item.optLong("dur"), item.optString("local"))
                }
            }
            val known = (recent + queue + listOfNotNull(current)).associateBy { it.id }
            statsTracks.putAll(known)
            refreshTopPlayed()
        }
        totalListeningMs = statsPrefs.getLong("listening_ms", 0L)
    }

    private fun refreshTopPlayed() {
        trackedSongCount = playCounts.size
        val known = (statsTracks.values + recent + queue + listOfNotNull(current)).associateBy { it.id }
        topPlayed = playCounts.entries.sortedByDescending { it.value }.take(10).mapNotNull { (id, count) ->
            known[id]?.let { it to count }
        }
    }

    fun updateAutoplay(enabled: Boolean) {
        autoplay = enabled
        settings.edit().putBoolean("autoplay", enabled).apply()
        message = if (enabled) "Autoplay on" else "Autoplay off - the queue will stop when it ends"
    }

    fun updateStopOnExit(enabled: Boolean) {
        stopOnExit = enabled
        settings.edit().putBoolean("stop_on_exit", enabled).apply()
        message = if (enabled) "Music stops when you close Rustym"
        else "Music keeps playing when you close Rustym"
    }

    /** Start a radio from any track, like Limusic's "start radio" action. */
    fun startRadio(track: Track) {
        if (track.isLocal || track.id.isBlank()) {
            message = "Radio is available for YouTube songs"
            return
        }
        viewModelScope.launch {
            val radio = withContext(Dispatchers.IO) { Recommendations.radio(track, 20) }
            if (radio.isEmpty()) {
                message = "Couldn't find a radio for this song"
                return@launch
            }
            // play() owns the queue source fields, so pass both through it instead of setting them
            // separately (which would be reset by the new queue).
            play(
                listOf(track) + radio,
                0,
                sourceId = "RDAMVM${track.id}",
                sourceName = "${track.title} Radio",
            )
            message = "Started ${track.title} radio"
        }
    }

    /** Apply the artwork colour of the last played song at cold start. */
    fun applyLastPlayedArtworkColor(url: String?) {
        if (!url.isNullOrBlank()) loadArtworkAccent(url)
    }

    // Colour of each cover URL, kept in memory so replaying a song does not download its cover again.
    private val artworkColors = HashMap<String, Int>()
    private var accentRequestUrl: String? = null

    private fun loadArtworkAccent(url: String) {
        if (url.isBlank()) return
        artworkColors[url]?.let { ThemeStore.applyArtworkAccent(Color(it)); return }
        accentRequestUrl = url
        val fetchUrl = url.thumbnailFor(240)
        viewModelScope.launch {
            val color = withContext(Dispatchers.IO) {
                runCatching {
                    val connection = URL(fetchUrl).openConnection().apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                    }
                    connection.getInputStream().use { input ->
                        val bitmap = BitmapFactory.decodeStream(input) ?: return@runCatching null
                        val palette = AndroidPalette.from(bitmap).generate()
                        val candidates = listOfNotNull(
                            palette.vibrantSwatch,
                            palette.lightVibrantSwatch,
                            palette.mutedSwatch,
                            palette.lightMutedSwatch,
                            palette.dominantSwatch,
                        )
                        // Prefer a bright swatch, but still theme dark/grey/brown covers by letting
                        // ThemeStore lift the darkest available swatch to a readable contrast.
                        val chosen = candidates.firstOrNull { swatch ->
                            androidx.core.graphics.ColorUtils.calculateLuminance(swatch.rgb) >= 0.25
                        } ?: candidates.maxByOrNull { swatch ->
                            androidx.core.graphics.ColorUtils.calculateLuminance(swatch.rgb)
                        }
                        chosen?.rgb
                    }
                }.getOrNull()
            }
            if (color != null && accentRequestUrl == url) {
                if (artworkColors.size > 64) artworkColors.clear()
                artworkColors[url] = color
                ThemeStore.applyArtworkAccent(Color(color))
            }
        }
    }

    // ---- commands ----

    /** Replace the queue with [tracks] and start at [index]. */
    fun play(
        tracks: List<Track>,
        index: Int,
        sourceId: String? = null,
        sourceName: String? = null,
    ) {
        // The service needs the queue source for autoplay after the app is closed.
        QueueSession.sourceId = sourceId
        QueueSession.sourceName = sourceName
        radioSource = sourceName
        // No background downloads here: PlaybackService prefetches the next song only
        // after the current one is playing, so slow links are not split with prefetching.
        val go = {
            controller?.run {
                setMediaItems(tracks.map { it.toMediaItem() }, index, 0L)
                prepare()
                play()
            }
            Unit
        }
        if (controller == null) pending.add(go) else go()
    }

    fun playOne(t: Track) = play(listOf(t), 0)

    fun prefetchTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            tracks.distinctBy { it.id }.map { t -> async { AudioCache.prefetch(t) } }.awaitAll()
        }
    }

    /** Add to queue behind the playing playlist but ahead of autoplay filler (Limusic's enqueueAt). */
    fun addToQueue(t: Track) = insertManual(t, next = false)

    /** Play next goes immediately after the current song, behind earlier Play next adds. */
    fun playNext(t: Track) = insertManual(t, next = true)

    private fun insertManual(t: Track, next: Boolean) {
        val c = controller
        if (c == null) { pending.add { insertManual(t, next) }; return }
        val current = c.currentMediaItemIndex
        val base = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toTrack() }
        val duplicates = QueueRules.duplicateInsertIndices(base, current, t.id)
        duplicates.forEach(c::removeMediaItem)
        val remaining = base.filterIndexed { i, _ -> i !in duplicates }
        val at = if (next) {
            QueueRules.playNextIndex(remaining, current)
        } else {
            QueueRules.enqueueAt(remaining, current)
        }
        c.addMediaItems(at, listOf(t.copy(
            queued = next,
            queuedEnd = !next,
            autoplay = false,
            suggested = false,
        ).toMediaItem()))
        queue = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toTrack() }
        queueIndex = c.currentMediaItemIndex
        message = if (next) "Playing next: ${t.title}" else "Added to queue"
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        val base = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toTrack() }
        val (newQueue, newIndex) = QueueRules.removeAt(base, c.currentMediaItemIndex, index) ?: return
        c.removeMediaItem(index)
        queue = newQueue
        queueIndex = newIndex
        message = "Removed from queue"
    }

    fun moveQueueItem(from: Int, to: Int) {
        val c = controller ?: return
        val base = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toTrack() }
        val newQueue = QueueRules.move(base, c.currentMediaItemIndex, from, to) ?: return
        c.moveMediaItem(from, to)
        queue = newQueue
        queueIndex = c.currentMediaItemIndex
    }

    fun clearUpNext() {
        val c = controller ?: return
        for (i in c.mediaItemCount - 1 downTo c.currentMediaItemIndex + 1) c.removeMediaItem(i)
        queue = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toTrack() }
        queueIndex = c.currentMediaItemIndex
        message = "Cleared up next"
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

        /** Route audio to a specific output device (null = follow the system). */
    fun routeAudioTo(device: android.media.AudioDeviceInfo?) {
        val c = controller ?: return
        val args = android.os.Bundle()
        args.putInt("id", device?.id ?: -1)
        args.putInt("type", device?.type ?: -1)
        runCatching {
            c.sendCustomCommand(
                androidx.media3.session.SessionCommand(
                    "com.rustym.mobile.action.ROUTE_TO_DEVICE",
                    android.os.Bundle.EMPTY,
                ),
                args,
            )
        }
    }

    /** Put the volume back to the level before a fade, if a fade was running. */
    private fun restoreFadeVolume(c: MediaController) {
        crossfadeJob?.cancel()
        crossfadeJob = null
        fadeBaseVolume?.let { c.volume = it; playerVolume = it }
        fadeBaseVolume = null
    }

    fun next() {
        val c = controller ?: return
        if (crossfadeSeconds <= 0 || !c.isPlaying || !c.hasNextMediaItem()) {
            restoreFadeVolume(c)
            c.seekToNextMediaItem()
            return
        }
        // A new fade cancels the old one and keeps the original level as its base.
        val base = fadeBaseVolume ?: if (playerVolume >= 0f) playerVolume else c.volume
        crossfadeJob?.cancel()
        fadeBaseVolume = base
        crossfadeJob = viewModelScope.launch {
            val steps = 8
            repeat(steps) { i ->
                c.volume = base * (1f - (i + 1f) / steps)
                delay((crossfadeSeconds * 1000L / (steps * 2)).coerceAtLeast(20L))
            }
            c.seekToNextMediaItem()
            repeat(steps) { i ->
                c.volume = base * ((i + 1f) / steps)
                delay((crossfadeSeconds * 1000L / (steps * 2)).coerceAtLeast(20L))
            }
            c.volume = base
            playerVolume = base
            fadeBaseVolume = null
            crossfadeJob = null
        }
    }

    fun updatePlaybackSpeed(speed: Float) {
        playbackSpeed = speed.coerceIn(0.75f, 2f)
        settings.edit().putFloat("playback_speed", playbackSpeed).apply()
        controller?.setPlaybackSpeed(playbackSpeed)
    }

    /** Update the slider value while dragging; saved by [saveCrossfade] when the drag ends. */
    fun setCrossfade(seconds: Int) {
        crossfadeSeconds = seconds.coerceIn(0, 8)
    }

    fun saveCrossfade() {
        settings.edit().putInt("crossfade_seconds", crossfadeSeconds).apply()
    }

    private fun sendSleepTimer(minutes: Int) {
        val c = controller
        if (c == null) {
            pending.add { sendSleepTimer(minutes) }
            return
        }
        val args = android.os.Bundle().apply { putInt("minutes", minutes) }
        runCatching {
            c.sendCustomCommand(
                androidx.media3.session.SessionCommand(
                    "com.rustym.mobile.action.SLEEP_TIMER",
                    android.os.Bundle.EMPTY,
                ),
                args,
            )
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        val mins = minutes.coerceAtLeast(0)
        sleepTimerMinutes = mins
        settings.edit().putInt("sleep_minutes", mins).apply()
        // The service does the actual pause so the timer keeps working when the app is closed.
        sendSleepTimer(mins)
        if (mins > 0) {
            // Keeps the Settings chips in sync while the app is open.
            sleepJob = viewModelScope.launch {
                delay(mins * 60_000L)
                sleepTimerMinutes = 0
                settings.edit().remove("sleep_minutes").apply()
            }
        }
    }

    /** Which screen Rustym opens on: 0 Home, 1 Search, 2 Device, 3 Library. */
    var startTab by mutableIntStateOf(settings.getInt("start_tab", 0)); private set
    fun chooseStartTab(index: Int) {
        startTab = index.coerceIn(0, 3)
        settings.edit().putInt("start_tab", startTab).apply()
    }

    /** Wipe every cached lyric; the current track is refetched so the screen stays populated. */
    fun clearLyricsCache() {
        lyricsJob?.cancel()
        lyricsPrefs.edit().clear().apply()
        lyricsLoading = false
        lyricsSource = ""
        // Keep the lyrics on screen in memory, but do not fetch or write them again right away.
        lyricsNotFound = lyricsText.isBlank()
        current?.let { runCatching { com.rustym.mobile.playback.PlayerWidget.updateLyric(getApplication(), "", "") } }
    }

    /** How many lyrics are cached on this device and roughly how much space they use. */
    fun lyricsStats(): Pair<Int, Long> {
        // "No lyrics" markers are not saved lyrics, so leave them out of the count and size.
        val cached = lyricsPrefs.all.filterValues { value ->
            (value as? String)?.let { text -> text.isNotBlank() && text != noLyricsMarker } ?: false
        }
        val bytes = cached.entries.sumOf { (it.key.toByteArray().size + ((it.value as? String)?.toByteArray()?.size ?: 0)).toLong() }
        return cached.size to bytes
    }

    /** Erase per-song play counts and total listening time. */
    fun resetPlayStats() {
        playCounts.clear()
        statsTracks.clear()
        topPlayed = emptyList()
        trackedSongCount = 0
        totalListeningMs = 0L
        statsPrefs.edit().clear().apply()
    }

    fun saveLyrics(text: String) {
        val blank = text.isBlank()
        lyricsText = if (blank) "" else text
        lyricsNotFound = blank
        current?.let {
            // An empty edit is saved as a "no lyrics" marker so the app does not fetch it again.
            lyricsPrefs.edit().putString(it.id, if (blank) noLyricsMarker else text).apply()
        }
    }

    /** Lyrics are normalized to LRC where possible so every source shares one renderer. */
    private fun loadLyrics(track: Track) {
        lyricsJob?.cancel()
        if (!lyricsEnabled) return
        val cached = lyricsPrefs.getString(track.id, null)
        lyricsText = cached?.takeUnless { it == noLyricsMarker }?.orEmpty() ?: ""
        lyricsNotFound = cached == noLyricsMarker
        lyricsSource = if (lyricsText.isNotBlank()) "Saved lyrics" else ""
        lyricsLoading = false
        if (!cached.isNullOrBlank()) return
        if (track.title.isBlank() || track.isLocal) { lyricsNotFound = true; return }

        lyricsLoading = true
        val requestedTrackId = track.id
        lyricsJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                // True while every provider could be reached (no network / server error).
                // The "no lyrics" marker is stored only then, so a temporary outage does
                // not stop future lyric loads for this song.
                var completed = true
                var best: Pair<String, String>? = null
                fun accept(source: String, text: String?, format: String = "lrc") {
                    val value = text?.trim().orEmpty()
                    if (value.isBlank()) return
                    val normalized = when (format.lowercase()) {
                        "ttml", "xml" -> ttmlToLrc(value)
                        "plain" -> value
                        else -> value
                    }
                    if (normalized.isNotBlank() && (best == null || scoreLyrics(normalized) > scoreLyrics(best!!.first))) {
                        best = normalized to source
                    }
                }
                fun request(url: HttpUrl): JSONObject? = try {
                    val req = Request.Builder().url(url).header("User-Agent", "Rustym Android/2.1 (lyrics)").get().build()
                    lyricsHttp.newCall(req).execute().use { response ->
                        if (response.isSuccessful) JSONObject(response.body?.string().orEmpty())
                        else {
                            if (response.code != 404) completed = false
                            null
                        }
                    }
                } catch (e: Exception) {
                    completed = false
                    null
                }

                // 1. Unison community catalogue: exact YouTube video ID, no key required.
                request(HttpUrl.Builder().scheme("https").host("unison.betterlyrics.org").addPathSegment("lyrics")
                    .addQueryParameter("v", track.id).build())?.let { json ->
                    if (json.optBoolean("success")) {
                        val data = json.optJSONObject("data")
                        accept("Unison", data?.optString("lyrics"), data?.optString("format", "lrc") ?: "lrc")
                    }
                }
                // 2. Better Lyrics / Kugou: public LRC endpoint, broad line-synced coverage.
                request(HttpUrl.Builder().scheme("https").host("api.betterlyrics.org").addPathSegments("kugou/getLyrics")
                    .addQueryParameter("s", track.title).addQueryParameter("a", track.artist)
                    .addQueryParameter("d", track.durationSec.toString()).build())?.let { json ->
                    accept("Better Lyrics · KuGou", json.optString("lyrics"))
                }
                // 3. LRCLIB: exact metadata match, synced preferred over plain.
                request(HttpUrl.Builder().scheme("https").host("lrclib.net").addPathSegments("api/get")
                    .addQueryParameter("track_name", track.title).addQueryParameter("artist_name", track.artist)
                    .apply { track.durationSec.takeIf { it in 1L..3600L }?.let { addQueryParameter("duration", it.toString()) } }.build())?.let { json ->
                    accept("LRCLIB", json.optString("syncedLyrics"))
                    accept("LRCLIB", json.optString("plainLyrics"), "plain")
                }
                // 4. NetEase Cloud Music: strong Asian catalogue, decent Western coverage.
                val neteaseSearch = request(HttpUrl.Builder().scheme("https").host("music.163.com").addPathSegments("api/search/get/web")
                    .addQueryParameter("s", "${track.title} ${track.artist}".trim()).addQueryParameter("type", "1").addQueryParameter("limit", "8").build())
                val neteaseSongs = neteaseSearch?.optJSONObject("result")?.optJSONArray("songs")
                if (neteaseSongs != null && neteaseSongs.length() > 0) {
                    var song: JSONObject? = null
                    var bestScore = Long.MIN_VALUE
                    for (i in 0 until neteaseSongs.length()) {
                        val c = neteaseSongs.optJSONObject(i) ?: continue
                        var score = 0L
                        val name = c.optString("name")
                        if (name.contains(track.title, ignoreCase = true) || track.title.contains(name, ignoreCase = true)) score += 1_000_000L
                        val d = c.optLong("duration", 0L) / 1000L
                        if (track.durationSec in 1L..3600L && d in 1L..3600L) score += 1000L - kotlin.math.abs(d - track.durationSec).coerceAtMost(999L)
                        val artists = c.optJSONArray("artists")
                        if (artists != null) {
                            for (j in 0 until artists.length()) {
                                val an = artists.optJSONObject(j)?.optString("name").orEmpty()
                                if (an.isNotBlank() && track.artist.contains(an, ignoreCase = true)) score += 400_000L
                            }
                        }
                        if (score > bestScore) { bestScore = score; song = c }
                    }
                    song?.optLong("id", 0L)?.takeIf { it > 0L }?.let { nid ->
                        request(HttpUrl.Builder().scheme("https").host("music.163.com").addPathSegments("api/song/lyric")
                            .addQueryParameter("id", nid.toString()).addQueryParameter("lv", "-1").addQueryParameter("tv", "-1").build())
                            ?.let { json -> accept("NetEase", json.optJSONObject("lrc")?.optString("lyric")) }
                    }
                }
                // 5. KuGou (direct krcs endpoint): the service behind Better Lyrics, queried ourselves.
                val kugouSearch = request(HttpUrl.Builder().scheme("https").host("krcs.kugou.com").addPathSegment("search")
                    .addQueryParameter("keyword", "${track.artist} ${track.title}".trim())
                    .apply { track.durationSec.takeIf { it in 1L..3600L }?.let { addQueryParameter("duration", (it * 1000L).toString()) } }
                    .addQueryParameter("man", "yes").build())
                val kugouList = kugouSearch?.optJSONObject("data")?.optJSONArray("lists")
                if (kugouList != null && kugouList.length() > 0) {
                    var hit: JSONObject? = null
                    var bestScore = Long.MIN_VALUE
                    for (i in 0 until kugouList.length()) {
                        val c = kugouList.optJSONObject(i) ?: continue
                        var score = 0L
                        val name = c.optString("songname", c.optString("song"))
                        if (name.contains(track.title, ignoreCase = true) || track.title.contains(name, ignoreCase = true)) score += 1_000_000L
                        val d = c.optLong("duration", 0L) / 1000L
                        if (track.durationSec in 1L..3600L && d in 1L..3600L) score += 1000L - kotlin.math.abs(d - track.durationSec).coerceAtMost(999L)
                        val singer = c.optString("singername", c.optString("singer"))
                        if (singer.isNotBlank() && track.artist.contains(singer.substringBefore("/"), ignoreCase = true)) score += 400_000L
                        if (score > bestScore) { bestScore = score; hit = c }
                    }
                    hit?.let { h ->
                        val hash = h.optString("hash").takeIf { it.isNotBlank() } ?: return@let
                        request(HttpUrl.Builder().scheme("https").host("krcs.kugou.com").addPathSegment("download")
                            .addQueryParameter("man", "yes").addQueryParameter("fmt", "lrc").addQueryParameter("hash", hash)
                            .addQueryParameter("album_id", h.optString("album_id")).addQueryParameter("crc", h.optString("crc")).build())
                            ?.let { json -> accept("KuGou", json.optJSONObject("content")?.optString("content")) }
                    }
                }
                // 6. lyrics.ovh is plain text only; last-resort fallback.
                if (track.artist.isNotBlank()) {
                    request(HttpUrl.Builder().scheme("https").host("api.lyrics.ovh").addPathSegments("v1")
                        .addPathSegment(track.artist).addPathSegment(track.title).build())?.let { json ->
                        accept("Lyrics.ovh", json.optString("lyrics"), "plain")
                    }
                }
                Triple(best?.first, best?.second.orEmpty(), completed)
            }
            if (current?.id != requestedTrackId) return@launch
            lyricsLoading = false
            val best = result.first
            if (best.isNullOrBlank()) {
                lyricsText = ""; lyricsSource = ""; lyricsNotFound = true
                if (result.third) lyricsPrefs.edit().putString(requestedTrackId, noLyricsMarker).apply()
            } else {
                lyricsText = best; lyricsSource = result.second; lyricsNotFound = false
                lyricsPrefs.edit().putString(requestedTrackId, best).apply()
                runCatching {
                    com.rustym.mobile.playback.PlayerWidget.updateLyric(
                        getApplication(),
                        currentWidgetLyric(runCatching { controller?.currentPosition ?: 0L }.getOrDefault(0L)),
                        lyricsSource,
                    )
                }
            }
        }
    }

    private fun scoreLyrics(text: String): Int {
        val synced = Regex("\\[\\d{1,2}:\\d{2}(?:[.:]\\d{1,3})?]").containsMatchIn(text)
        return (if (synced) 1_000_000 else 0) + text.length.coerceAtMost(100_000)
    }

    private fun ttmlToLrc(xml: String): String {
        val p = Regex("(?is)<p\\b([^>]*)>(.*?)</p>")
        val begin = Regex("(?i)begin\\s*=\\s*[\\\"']([^\\\"']+)")
        val tag = Regex("<[^>]+>")
        return p.findAll(xml).mapNotNull { match ->
            val time = begin.find(match.groupValues[1])?.groupValues?.get(1) ?: return@mapNotNull null
            val millis = ttmlTimeMs(time) ?: return@mapNotNull null
            val text = match.groupValues[2].replace(Regex("(?i)<br\\s*/?>"), " ").replace(tag, "")
                .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").trim()
            if (text.isBlank()) null else "[${millis / 60000}:${((millis % 60000) / 1000).toString().padStart(2, '0')}.${(millis % 1000).toString().padStart(3, '0')}] $text"
        }.joinToString("\n")
    }

    private fun ttmlTimeMs(value: String): Long? = runCatching {
        val parts = value.split(":")
        when (parts.size) {
            3 -> ((parts[0].toDouble() * 3600 + parts[1].toDouble() * 60 + parts[2].toDouble()) * 1000).toLong()
            2 -> ((parts[0].toDouble() * 60 + parts[1].toDouble()) * 1000).toLong()
            else -> null
        }
    }.getOrNull()

    fun syncedLyricLines(): List<Pair<Long, String>> {
        val offset = Regex("(?im)^\\[offset:([+-]?\\d+)]").find(lyricsText)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val timestamp = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
        return lyricsText.lineSequence().flatMap { line ->
            val matches = timestamp.findAll(line).toList()
            if (matches.isEmpty()) return@flatMap emptySequence()
            val lyric = timestamp.replace(line, "").trim()
            if (lyric.isBlank()) return@flatMap emptySequence()
            matches.asSequence().map { match ->
                val fraction = match.groupValues[3].padEnd(3, '0').ifEmpty { "0" }.toLong()
                val ms = (match.groupValues[1].toLong() * 60 + match.groupValues[2].toLong()) * 1000 + fraction + offset
                ms.coerceAtLeast(0L) to lyric
            }
        }.sortedBy { it.first }.toList()
    }

    fun activeLyricIndex(positionMs: Long): Int {
        val lines = syncedLyricLines()
        val index = lines.indexOfLast { it.first <= positionMs }
        if (index < 0) return -1
        val next = lines.getOrNull(index + 1)?.first
        // A long instrumental break (including an outro) should not keep the previous lyric on screen.
        val longGap = if (next != null) next - lines[index].first >= 6500L
            else current?.durationSec?.let { it * 1000L - lines[index].first >= 6500L } == true
        if (longGap && positionMs - lines[index].first >= 4200L) return -1
        return index
    }

    fun syncedLyricLine(positionMs: Long): String? = syncedLyricLines().getOrNull(activeLyricIndex(positionMs))?.second

    private fun currentWidgetLyric(positionMs: Long): String {
        if (!lyricsEnabled) return ""
        val synced = syncedLyricLine(positionMs)
        if (!synced.isNullOrBlank()) return synced
        return plainLyrics().lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    }

    fun syncWidgetLyric(positionMs: Long) {
        val track = current ?: return
        val lyric = currentWidgetLyric(positionMs)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                com.rustym.mobile.playback.PlayerWidget.updateLyric(getApplication(), lyric, lyricsSource)
            }
        }
    }
    fun hasSyncedLyrics(): Boolean = syncedLyricLines().isNotEmpty()
    fun plainLyrics(): String = lyricsText.lines().mapNotNull { line ->
        if (line.trim().startsWith("[")) Regex("^\\[[^\\]]+]\\s*").replace(line, "").takeIf { it.isNotBlank() }
        else line.takeIf { it.isNotBlank() }
    }.joinToString("\n")

    // ---- volume via vertical swipe on the album art ----

    /** -1f = never captured yet (the crossfade routine also writes controller volume). */
    var playerVolume by mutableStateOf(-1f); private set

    /** Nudge the player volume by [delta] (0..1 span) and return the new volume. */
    fun nudgeVolume(delta: Float): Float {
        val c = controller ?: return 0f
        // A manual change during a fade stops the fade and becomes the new base level.
        if (fadeBaseVolume != null) restoreFadeVolume(c)
        playerVolume = (c.volume + delta).coerceIn(0f, 1f)
        c.volume = playerVolume
        return playerVolume
    }

    fun previous() {
        val c = controller ?: return
        // A running crossfade would seek to the next song mid-fade; cancel it first.
        if (fadeBaseVolume != null) restoreFadeVolume(c)
        if (c.currentPosition > 3000 || !c.hasPreviousMediaItem()) c.seekTo(0) else c.seekToPreviousMediaItem()
    }

    fun seekTo(ms: Long) { controller?.seekTo(ms) }

    fun skipTo(index: Int) { controller?.seekTo(index, 0L) }

    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun toggleFavorite(t: Track) {
        val nowLiked = !isFavorite(t.id)
        if (t.isLocal) {
            favorites = library.toggleFavorite(t)
            return
        }
        if (account == null) {
            message = "Sign in to YouTube Music to like songs"
            return
        }
        // Online-song likes are written to YouTube Music only. The local list is a cache
        // of YouTube's Liked Music plus device-local favourites, never a second like store.
        // The heart fills instantly (optimistic update); YouTube is synced in the background
        // and the local cache is restored from storage if the network write fails.
        favorites = if (nowLiked) favorites + t else favorites.filterNot { it.id == t.id }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    Ytm.setLike(t.id, nowLiked)
                    Ytm.liked()
                }
            }.onSuccess { remoteLiked ->
                liked = remoteLiked
                favorites = library.replaceFavorites(remoteLiked + favorites.filter { it.isLocal })
                if (nowLiked) prefetchTracks(listOf(t))
            }.onFailure {
                favorites = library.favorites()
                message = "Couldn't update YouTube Music likes: ${it.message ?: "network error"}"
            }
        }
    }
    fun isFavorite(id: String) = favorites.any { it.id == id } || liked?.any { it.id == id } == true
    fun clearRecent() { library.clearRecent(); recent = emptyList() }

    fun positionMs(): Long = controller?.currentPosition ?: 0L
    fun durationMs(): Long {
        val d = controller?.duration ?: C.TIME_UNSET
        return if (d == C.TIME_UNSET || d <= 0) (current?.durationSec ?: 0L) * 1000 else d
    }

    // ---- account ----

    fun onSignedIn(a: Account) {
        account = a
        liked = favorites.filterNot { it.isLocal }.takeIf { it.isNotEmpty() }
        playlists = null; openedPlaylist = null; openedTracks = null; ytError = null
        message = "Signed in as ${a.name}"
        loadLiked(force = true)
        // Reload Home so the signed-in YouTube Music shelves replace the signed-out picks.
        refreshHome()
    }

    fun signOut() {
        Auth.clear()
        runCatching { CookieManager.getInstance().removeAllCookies(null) }
        account = null
        liked = null; playlists = null; openedPlaylist = null; openedTracks = null; ytError = null
        // Remove the cached YouTube Music likes; keep the songs stored on this phone.
        favorites = library.replaceFavorites(favorites.filter { it.isLocal })
    }

    // ---- Home ----

    /** Changing mood is an explicit content change, so it refreshes the already-loaded page. */
    fun selectHomeMood(mood: String) {
        if (homeMood == mood) return
        homeMood = mood
        refreshHome()
    }

    /** Pull-to-refresh entry point. This is the only automatic-state reload besides app start. */
    fun refreshHome() {
        loadHome(force = true)
    }

    private fun loadHome(force: Boolean = false) {
        if (force) homeJob?.cancel() else if (homeLoadStarted) return
        homeLoadStarted = true
        val mood = homeMood
        val signedIn = Auth.loggedIn
        val seeds = (recent + topPlayed.map { it.first }).distinctBy { it.id }.take(4)
        val refreshTrending = homeTrending.isNullOrEmpty() || force
        val previousPicks = homePicks
        if (refreshTrending) {
            // Trending loads on its own, in parallel with the picks, so the card is not loaded last.
            trendingJob?.cancel()
            trendingJob = viewModelScope.launch {
                val trend = withContext(Dispatchers.IO) {
                    runCatching {
                        Yt.search(pickTrendingQuery()).distinctBy { it.id }.shuffled().take(20)
                    }.getOrNull()
                }
                if (!trend.isNullOrEmpty()) {
                    homeTrending = trend
                    homePicks?.let { picks ->
                        HomeCache.save(getApplication(), signedIn, mood, picks, homeShelves.orEmpty(), trend)
                    }
                }
            }
        }
        homeJob = viewModelScope.launch {
            homeRefreshing = force
            homeFailed = false
            if (force) {
                Recommendations.clearCache()
            }
            val primary = withContext(Dispatchers.IO) {
                runCatching {
                    if (signedIn) {
                        // Mood chips work when signed in too: search that mood on YouTube Music,
                        // at the same time as the home feed so neither waits for the other.
                        val moodQuery = if (mood == "All") null else pickMoodQueries(mood, 1).firstOrNull()
                        coroutineScope {
                        val homeDeferred = async { Ytm.home() }
                        val moodDeferred = moodQuery?.let { q ->
                            async {
                                runCatching { Ytm.search(q) }.getOrDefault(emptyList())
                                    .distinctBy { it.id }.shuffled().take(24)
                            }
                        }
                        val res = homeDeferred.await().filter { it.tracks.isNotEmpty() }
                        val moodTracks = moodDeferred?.await().orEmpty()
                        if (moodTracks.isNotEmpty()) {
                            val quickIds = moodTracks.map { it.id }.toSet()
                            Pair(
                                moodTracks,
                                Recommendations.dedupeShelves(res.shuffled(), excludeIds = quickIds, maxShelves = 5, perShelf = 12),
                            )
                        } else {
                            val quick = res.firstOrNull { it.title.contains("Quick", ignoreCase = true) } ?: res.firstOrNull()
                            val quickTracks = quick?.tracks.orEmpty().shuffled().take(20)
                            val quickIds = quickTracks.map { it.id }.toSet()
                            val rest = res.filterNot { it === quick }.shuffled()
                            Pair(
                                quickTracks,
                                Recommendations.dedupeShelves(rest, excludeIds = quickIds, maxShelves = 5, perShelf = 12),
                            )
                        }
                        }
                    } else {
                        val queries = pickMoodQueries(mood, 3)
                        val results = coroutineScope {
                            queries.map { q ->
                                async { runCatching { Yt.search(q) }.getOrDefault(emptyList()) }
                            }.awaitAll()
                        }
                        val picks = results.flatten().distinctBy { it.id }.shuffled().take(24)
                        val pickIds = picks.map { it.id }.toSet()
                        val overflow = results.drop(1).flatten().distinctBy { it.id }
                            .filterNot { it.id in pickIds }
                            .shuffled().take(12)
                        val shelves = if (overflow.isNotEmpty()) listOf(Shelf("Fresh for you", overflow)) else emptyList()
                        Pair(picks, shelves)
                    }
                }.getOrNull()
            }
            ensureActive()
            if (primary == null) {
                if (previousPicks.isNullOrEmpty()) {
                    homePicks = emptyList()
                    homeFailed = true
                } else {
                    message = "Couldn't refresh recommendations. Check your connection."
                }
                homeRefreshing = false
                return@launch
            }
            homePicks = primary.first
            homeShelves = primary.second
            homeRefreshing = false
            HomeCache.save(getApplication(), signedIn, mood, primary.first, primary.second, homeTrending.orEmpty())

            // Discovery stays part of the same single load, so leaving and reopening the Home
            // tab cannot start it again. All its network work runs at the same time.
            val extra = withContext(Dispatchers.IO) {
                val moodQueries = pickMoodQueries(mood, 3)
                val discovered = runCatching {
                    coroutineScope {
                        val because = async {
                            runCatching { Recommendations.becauseShelves(seeds.shuffled(), maxShelves = 2, perShelf = 8) }
                                .getOrDefault(emptyList())
                        }
                        val mixes = async {
                            moodQueries.take(2).map { q ->
                                async {
                                    runCatching {
                                        Recommendations.playlistShelves("$q playlist mixes", maxPlaylists = 1, perPlaylist = 10).firstOrNull()
                                    }.getOrNull()
                                }
                            }.awaitAll().filterNotNull()
                        }
                        val fresh = async {
                            runCatching {
                                val q = moodQueries.lastOrNull() ?: (HomeMoods[mood] ?: "new music")
                                val t = Yt.search(q).distinctBy { it.id }.shuffled().take(12)
                                if (t.isEmpty()) null else Shelf(if (mood == "All") "Discover something new" else "$mood picks for you", t)
                            }.getOrNull()
                        }
                        val artistShelf = async {
                            runCatching {
                                val seed = seeds.shuffled().firstOrNull { !it.isLocal && it.artist.isNotBlank() }
                                if (seed == null) null else {
                                    val t = Yt.search("${seed.artist} mix songs").filterNot { it.id == seed.id }
                                        .distinctBy { it.id }.shuffled().take(10)
                                    if (t.isEmpty()) null else Shelf("More like ${seed.artist}", t)
                                }
                            }.getOrNull()
                        }
                        listOfNotNull(fresh.await(), artistShelf.await()) + because.await() + mixes.await()
                    }
                }.getOrDefault(emptyList())
                discovered
            }
            ensureActive()
            val quickIds = homePicks.orEmpty().map { it.id }.toSet()
            val merged = Recommendations.dedupeShelves(
                homeShelves.orEmpty() + extra,
                excludeIds = quickIds,
                maxShelves = 8,
                perShelf = 12,
            )
            homeShelves = merged
            homePicks?.let { picks ->
                HomeCache.save(getApplication(), signedIn, mood, picks, merged, homeTrending.orEmpty())
            }
        }
    }

    private var ytActive = 0

    private fun <T> loadYt(block: () -> T, onOk: (T) -> Unit) {
        ytActive++
        ytLoading = true
        ytError = null
        viewModelScope.launch {
            try {
                runCatching { withContext(Dispatchers.IO) { block() } }
                    .onSuccess(onOk)
                    .onFailure {
                        ytError = it.message ?: "Couldn't load your library"
                        if (ytError.orEmpty().contains("sign in again")) signOut()
                    }
            } finally {
                ytActive = (ytActive - 1).coerceAtLeast(0)
                ytLoading = ytActive > 0
            }
        }
    }

    fun loadLiked(force: Boolean = false) {
        if (account == null || (liked != null && !force)) return
        loadYt({
            var remote = Ytm.liked()
            // One-time migration: older Rustym versions stored online hearts only on-device.
            // Push those cached likes into this signed-in YouTube Music account once.
            val migrationKey = "legacy_likes_migrated_" + (account?.name ?: "account").lowercase().replace(Regex("[^a-z0-9]+"), "_")
            if (!settings.getBoolean(migrationKey, false)) {
                val missing = favorites.filterNot { it.isLocal }.filter { old -> remote.none { it.id == old.id } }
                missing.forEach { Ytm.setLike(it.id, true) }
                settings.edit().putBoolean(migrationKey, true).apply()
                if (missing.isNotEmpty()) remote = Ytm.liked()
            }
            remote
        }) { remote ->
            liked = remote
            favorites = library.replaceFavorites(remote + favorites.filter { it.isLocal })
            // Do not prefetch the whole library here: downloading audio for thousands of liked
            // songs saturates the network and delays every thumbnail in the list. Playback already
            // prefetches the active queue window.
        }
    }

    fun loadPlaylists(force: Boolean = false) {
        if (account == null || (playlists != null && !force)) return
        loadYt({ Ytm.libraryPlaylists() }) { playlists = it }
    }

    fun openPlaylist(p: PlaylistCard) {
        openedPlaylist = p
        openedTracks = null
        loadYt({ Ytm.playlistTracks(p.browseId) }) { openedTracks = it }
    }

    fun closePlaylist() { openedPlaylist = null; openedTracks = null; ytError = null }

    // ---- Spotify playlist import (local, no sign-in needed) ----

    // Loaded from storage at construction, so imported playlists show on Home from the first frame.
    var localPlaylists by mutableStateOf(library.localPlaylists())
        private set
    var localOpenedName by mutableStateOf<String?>(null)
        private set
    var localOpenedTracks by mutableStateOf<List<Track>>(emptyList())
        private set
    var importProgress by mutableStateOf<String?>(null)
        private set

    fun loadLocalPlaylists() {
        localPlaylists = library.localPlaylists()
    }

    fun openLocalPlaylist(name: String) {
        localOpenedName = name
        localOpenedTracks = localPlaylists.firstOrNull { it.first == name }?.second.orEmpty()
    }

    fun closeLocalPlaylist() { localOpenedName = null; localOpenedTracks = emptyList() }

    fun deleteLocalPlaylist(name: String) {
        library.deleteLocalPlaylist(name)
        if (localOpenedName == name) closeLocalPlaylist()
        loadLocalPlaylists()
    }

    /** "Spotify", "YouTube" or empty for a playlist made on this device. */
    fun localPlaylistSource(name: String): String = library.localPlaylistSource(name)

    /** Original share link of an imported playlist, if it has one. */
    fun localPlaylistUrl(name: String): String = library.localPlaylistUrl(name)

    /** Removes a YouTube Music playlist from the account (or from the library if it is not owned). */
    fun deleteYoutubePlaylist(c: PlaylistCard) {
        loadYt({ Ytm.deletePlaylist(c.browseId); true }) {
            playlists = playlists.orEmpty().filterNot { it.browseId == c.browseId }
            if (openedPlaylist?.browseId == c.browseId) closePlaylist()
            message = "Removed \"${c.title}\""
        }
    }

    /** Reads a public YouTube playlist link and saves it as a local playlist. */
    fun importYoutubePlaylist(link: String) {
        if (importProgress != null) return
        viewModelScope.launch {
            try {
                importProgress = "Resolving playlist…"
                Ytm.playlistIdOf(link)
                    ?: throw IllegalArgumentException("That doesn't look like a YouTube playlist link.")
                val info = withContext(Dispatchers.IO) { Ytm.publicPlaylistForImport(link, 300) }
                if (info.tracks.isEmpty()) throw IllegalStateException("That playlist has no playable songs.")
                val existingNames = library.localPlaylists().map { it.first }.toSet()
                var name = info.title.ifBlank { "YouTube playlist" }
                if (name in existingNames) {
                    var n = 2
                    while ("$name ($n)" in existingNames) n++
                    name = "$name ($n)"
                }
                importProgress = null
                library.saveLocalPlaylist(name, info.tracks, source = "YouTube", url = info.url)
                loadLocalPlaylists()
                message = "Imported ${info.tracks.size} songs from '$name'"
            } catch (e: IllegalArgumentException) {
                importProgress = null
                message = e.message
            } catch (e: Exception) {
                importProgress = null
                message = "Import failed - ${e.message ?: "YouTube could not be reached"}"
            }
        }
    }

    /** Adds one track to a locally saved playlist, creating it on the fly if needed. */
    fun addToLocalPlaylist(name: String, t: Track) {
        val existing = localPlaylists.firstOrNull { it.first == name }?.second ?: emptyList()
        if (existing.any { it.id == t.id }) { message = "Already in \"$name\""; return }
        library.saveLocalPlaylist(name, existing + listOf(t))
        loadLocalPlaylists()
        message = "Added to \"$name\""
    }

    /**
     * Fetch the Spotify playlist's public track list and match every song on
     * YouTube Music (4 concurrent lookups), then save it as a local playlist.
     */
    fun importSpotifyPlaylist(link: String) {
        if (importProgress != null) return
        viewModelScope.launch {
            try {
                importProgress = "Resolving playlist…"
                val id = SpotifyImport.extractPlaylistId(link)
                    ?: throw IllegalArgumentException("That doesn't look like a Spotify playlist link.")
                val sp = SpotifyImport.fetch(id)
                if (sp.tracks.isEmpty()) throw IllegalStateException("That playlist has no tracks.")

                val wanted = sp.tracks.take(100)
                val total = wanted.size
                val done = java.util.concurrent.atomic.AtomicInteger(0)
                val permits = Semaphore(4)
                val matched: List<Track?> = coroutineScope {
                    wanted.map { t ->
                        async(Dispatchers.IO) {
                            permits.withPermit {
                                val found = runCatching {
                                    val candidates = Yt.search("${t.title} ${t.artists}").distinctBy { it.id }.take(8)
                                    val wantedTitle = t.title.trim().lowercase()
                                    val wantedArtists = t.artists.lowercase().split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                    val wantedSec = t.durationMs / 1000
                                    fun score(c: Track): Int {
                                        var s = 0
                                        val title = c.title.lowercase()
                                        if (title == wantedTitle) s += 100
                                        else if (title.contains(wantedTitle) || wantedTitle.contains(title)) s += 60
                                        else {
                                            val words = wantedTitle.split(" ").filter { it.length > 2 }
                                            s += words.count { title.contains(it) } * 15
                                        }
                                        val artist = c.artist.lowercase()
                                        if (artist.isNotBlank() && wantedArtists.any { a -> artist.contains(a) || a.contains(artist) }) s += 50
                                        if (wantedSec in 10L..3600L && c.durationSec in 10L..3600L) {
                                            val diff = kotlin.math.abs(c.durationSec - wantedSec)
                                            s += when {
                                                diff <= 3 -> 60
                                                diff <= 10 -> 30
                                                diff > 45 -> -40
                                                else -> 0
                                            }
                                        }
                                        return s
                                    }
                                    // Only accept a close match, so a same-name cover is not picked.
                                    val best = candidates.maxByOrNull { score(it) }
                                    if (best != null && score(best) >= 40) best else null
                                }.getOrNull()
                                importProgress = "Matching ${done.incrementAndGet()}/$total - ${t.title.take(28)}…"
                                found
                            }
                        }
                    }.awaitAll()
                }
                val tracks: List<Track> = matched.filterNotNull()
                importProgress = null
                if (tracks.isEmpty()) {
                    message = "Couldn't match any songs from that playlist - try another."
                } else {
                    // Never overwrite an existing playlist with the same name.
                    val existingNames = library.localPlaylists().map { it.first }.toSet()
                    var name = sp.name
                    if (name in existingNames) {
                        var n = 2
                        while ("$name ($n)" in existingNames) n++
                        name = "$name ($n)"
                    }
                    library.saveLocalPlaylist(
                        name, tracks,
                        source = "Spotify",
                        url = "https://open.spotify.com/playlist/$id",
                    )
                    loadLocalPlaylists()
                    message = "Imported ${tracks.size} of ${sp.tracks.size} songs from '$name'"
                }
            } catch (e: IllegalArgumentException) {
                importProgress = null
                message = e.message
            } catch (e: Exception) {
                importProgress = null
                message = "Import failed - ${e.message ?: "Spotify could not be reached"}"
            }
        }
    }

    override fun onCleared() {
        cleared = true
        crossfadeJob?.cancel()
        libraryPrefs.unregisterOnSharedPreferenceChangeListener(libraryListener)
        statsPrefs.unregisterOnSharedPreferenceChangeListener(statsListener)
        controller?.removeListener(listener)
        sleepJob?.cancel()
        // If a crossfade was cut short, put the volume back so background playback is not quiet.
        fadeBaseVolume?.let { base -> controller?.volume = base }
        fadeBaseVolume = null
        controller?.release()
        controller = null
    }
}
