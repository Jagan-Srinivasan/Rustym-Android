package com.rustym.mobile.playback

import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.cache.CacheWriter
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import android.content.Intent
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.CommandButton
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.rustym.mobile.R
import com.rustym.mobile.data.Auth
import com.rustym.mobile.data.Library
import com.rustym.mobile.data.QueueRules
import com.rustym.mobile.data.Recommendations
import com.rustym.mobile.data.Ytm
import com.rustym.mobile.data.toMediaItem
import com.rustym.mobile.data.toTrack
import com.rustym.mobile.data.Track
import com.rustym.mobile.data.WATCH_URL
import org.json.JSONArray
import org.json.JSONObject
import androidx.media3.session.MediaSessionService
import com.rustym.mobile.data.Yt
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shared disk cache used by playback and background prefetch. Cache keys are stable video IDs,
 * not expiring YouTube stream URLs. The LRU cap prevents the cache from filling the device. */
object AudioCache {
    @Volatile private var cache: Cache? = null
    @Volatile private var upstream: androidx.media3.datasource.DataSource.Factory? = null
    private val active = ConcurrentHashMap.newKeySet<String>()
    // One background song download at a time, so playback always keeps the bandwidth it needs.
    private val downloadPermits = Semaphore(1)

    fun initialize(context: android.content.Context, upstreamFactory: androidx.media3.datasource.DataSource.Factory) {
        if (cache != null) return
        synchronized(this) {
            if (cache == null) {
                val dir = File(context.filesDir, "rustym_audio_cache").apply { mkdirs() }
                cache = SimpleCache(dir, LeastRecentlyUsedCacheEvictor(2L * 1024L * 1024L * 1024L),
                    androidx.media3.database.StandaloneDatabaseProvider(context))
                upstream = upstreamFactory
            }
        }
    }

    fun dataSourceFactory(): CacheDataSource.Factory {
        val c = checkNotNull(cache) { "Audio cache is not initialized" }
        val u = checkNotNull(upstream)
        return CacheDataSource.Factory().setCache(c).setUpstreamDataSourceFactory(u)
            .setCacheKeyFactory { spec -> spec.key ?: spec.uri.getQueryParameter("v") ?: spec.uri.toString() }
    }

    /** True when at least one byte of [key] is on disk. (Media3 isCached needs the full length.) */
    private fun hasCachedData(c: Cache, key: String): Boolean =
        runCatching { c.getCachedLength(key, 0L, C.LENGTH_UNSET.toLong()) > 0L }.getOrDefault(false)

    fun prefetch(track: Track) {
        val c = cache ?: return
        if (track.isLocal || hasCachedData(c, track.id) || !active.add(track.id)) return
        var acquired = false
        try {
            downloadPermits.acquire()
            acquired = true
            val source = dataSourceFactory().createDataSource()
            val spec = DataSpec.Builder().setUri(WATCH_URL + track.id).setKey(track.id).build()
            CacheWriter(source, spec, null, null).cache()
        } catch (_: Exception) {
            // A failed prefetch is non-fatal; normal playback can retry it.
        } finally {
            if (acquired) downloadPermits.release()
            active.remove(track.id)
        }
    }

    fun isCached(track: Track): Boolean = !track.isLocal && (cache?.let { hasCachedData(it, track.id) } == true)

    /** Number of songs downloaded into the offline cache, for the storage page. */
    fun cachedSongs(): Int {
        val c = cache ?: return 0
        return runCatching {
            var n = 0
            for (key in c.keys) {
                if (hasCachedData(c, key)) n++
            }
            n
        }.getOrDefault(0)
    }

    /** Total bytes held by the offline cache. */
    fun cachedBytes(): Long = runCatching { cache?.cacheSpace ?: 0L }.getOrDefault(0L)

    /** Drop every downloaded song (LRU cache stays open, just emptied). */
    fun clear(keepKey: String? = null) {
        val c = cache ?: return
        for (key in c.keys) {
            // Never remove the song that is playing right now.
            if (key == keepKey) continue
            runCatching { c.removeResource(key) }
        }
    }
}

/**
 * Foreground service that owns the player. Because it is a MediaSessionService, Android gives us
 * the notification, lock-screen controls, Bluetooth / headset buttons and Android Auto for free,
 * and music keeps playing when the app is closed.
 */
class PlaybackService : MediaSessionService() {
    companion object {
    private const val ACTION_TOGGLE_LIKE = "com.rustym.mobile.action.TOGGLE_LIKE"
    private const val ACTION_ROUTE_TO_DEVICE = "com.rustym.mobile.action.ROUTE_TO_DEVICE"
    private const val ACTION_SLEEP_TIMER = "com.rustym.mobile.action.SLEEP_TIMER"
    private const val ACTION_SET_VOLUME = "com.rustym.mobile.action.SET_VOLUME"
    private const val ACTION_TOGGLE_SHUFFLE = "com.rustym.mobile.action.TOGGLE_SHUFFLE"
    private const val ACTION_CYCLE_REPEAT = "com.rustym.mobile.action.CYCLE_REPEAT"
    private const val MAX_ERROR_RETRIES = 4
}
    private var session: MediaSession? = null
    private lateinit var library: Library
    private val mainHandler = Handler(Looper.getMainLooper())
    private var errorRetries = 0
    private var retryRunnable: Runnable? = null
    @Volatile private var autoplayBusy = false
    @Volatile private var autoplayRound: String? = null
    // Counts listening time every 15 s in the service, so it also counts with the app closed.
    private val listeningTick = object : Runnable {
        override fun run() {
            val p = session?.player
            if (p != null && p.isPlaying) {
                val prefs = getSharedPreferences("rustym_stats", MODE_PRIVATE)
                prefs.edit().putLong("listening_ms", prefs.getLong("listening_ms", 0L) + 15_000L).apply()
            }
            mainHandler.postDelayed(this, 15_000L)
        }
    }
    private val sleepRunnable = Runnable {
        session?.player?.let { if (it.isPlaying) it.pause() }
        getSharedPreferences("rustym_settings", MODE_PRIVATE).edit()
            .remove("sleep_until_ms").remove("sleep_minutes").apply()
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val favoritesListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "favorites") refreshControls()
    }

    // ---- Crossfade (fade out the end of a song, fade in the start of the next) ----
    private var crossfadeEnabled = false
    private var crossfadeMs = 5_000L
    private var skipSilenceEnabled = false
    private var baseVolume = 1f
    private var ramping = false
    private var rampStart = 0L
    private var rampDur = 1L
    private var rampFrom = 1f
    private var rampTo = 0f
    private var fadeOutItemIndex = -1
    private val settingsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "crossfade_enabled" || key == "crossfade_seconds" || key == "skip_silence") loadPlaybackPrefs()
    }
    private val rampRunnable = object : Runnable {
        override fun run() {
            val p = session?.player ?: return
            val t = ((SystemClock.uptimeMillis() - rampStart).toFloat() / rampDur).coerceIn(0f, 1f)
            runCatching { p.volume = (baseVolume * (rampFrom + (rampTo - rampFrom) * t)).coerceIn(0f, 1f) }
            if (t < 1f) mainHandler.postDelayed(this, 40L) else ramping = false
        }
    }
    // Watches the song position and starts the fade-out when the song is about to end.
    private val crossfadeTick = object : Runnable {
        override fun run() {
            val p = session?.player
            if (p != null && crossfadeEnabled && p.isPlaying && !ramping && p.playbackState == Player.STATE_READY) {
                val dur = p.duration
                if (dur != C.TIME_UNSET && dur > 0 && p.hasNextMediaItem()) {
                    val idx = p.currentMediaItemIndex
                    val remaining = dur - p.currentPosition
                    val outMs = (crossfadeMs / 2).coerceAtLeast(250L)
                    if (remaining in 1..outMs && fadeOutItemIndex != idx) {
                        fadeOutItemIndex = idx
                        startRamp(p, 1f, 0f, remaining)
                    }
                }
            }
            mainHandler.postDelayed(this, 50L)
        }
    }

    private fun startRamp(p: Player, from: Float, to: Float, ms: Long) {
        mainHandler.removeCallbacks(rampRunnable)
        rampFrom = from
        rampTo = to
        rampStart = SystemClock.uptimeMillis()
        rampDur = ms.coerceAtLeast(80L)
        ramping = true
        runCatching { p.volume = (baseVolume * from).coerceIn(0f, 1f) }
        mainHandler.post(rampRunnable)
    }

    private fun stopRamp(p: Player, restoreVolume: Boolean) {
        mainHandler.removeCallbacks(rampRunnable)
        ramping = false
        if (restoreVolume) runCatching { p.volume = baseVolume }
    }

    private fun applySkipSilence(p: Player, on: Boolean) {
        runCatching { (p as? ExoPlayer)?.setSkipSilenceEnabled(on) }
    }

    private fun loadPlaybackPrefs() {
        val prefs = getSharedPreferences("rustym_settings", MODE_PRIVATE)
        crossfadeEnabled = prefs.getBoolean("crossfade_enabled", false)
        crossfadeMs = prefs.getInt("crossfade_seconds", 5).coerceIn(1, 10) * 1000L
        skipSilenceEnabled = prefs.getBoolean("skip_silence", false)
        val p = session?.player ?: return
        applySkipSilence(p, skipSilenceEnabled)
        if (!crossfadeEnabled) {
            fadeOutItemIndex = -1
            stopRamp(p, restoreVolume = true)
        }
    }

    private fun refreshControls() {
        val currentId = session?.player?.currentMediaItem?.mediaId
        val liked = currentId != null && library.favorites().any { it.id == currentId }
        val shuffleOn = session?.player?.shuffleModeEnabled == true
        val repeatMode = session?.player?.repeatMode ?: Player.REPEAT_MODE_OFF
        val repeatIcon = when (repeatMode) {
            Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_one
            else -> R.drawable.ic_repeat
        }
        val repeatName = when (repeatMode) {
            Player.REPEAT_MODE_ONE -> "Repeat one"
            Player.REPEAT_MODE_ALL -> "Repeat all"
            else -> "Repeat off"
        }
        val buttons = listOf(
            CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                .setIconResId(if (liked) R.drawable.ic_like_filled else R.drawable.ic_like_outline)
                .setDisplayName(if (liked) "Unlike" else "Like")
                .setSessionCommand(SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY))
                .build(),
            CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                .setIconResId(R.drawable.ic_shuffle)
                .setDisplayName(if (shuffleOn) "Shuffle on" else "Shuffle off")
                .setSessionCommand(SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY))
                .build(),
            CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                .setIconResId(repeatIcon)
                .setDisplayName(repeatName)
                .setSessionCommand(SessionCommand(ACTION_CYCLE_REPEAT, Bundle.EMPTY))
                .build(),
        )
        session?.setCustomLayout(buttons)
    }

    override fun onCreate() {
        super.onCreate()

        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(Yt.USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(45_000)

        // Items carry a "youtube.com/watch?v=ID" placeholder; resolve it to a real stream URL just in time.
        val resolver = object : ResolvingDataSource.Resolver {
            override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
                val uri = dataSpec.uri
                val host = uri.host.orEmpty()
                if (host.endsWith("youtube.com") && uri.path == "/watch") {
                    val id = uri.getQueryParameter("v") ?: throw IOException("Bad track link")
                    return dataSpec.withUri(Uri.parse(Yt.audioUrl(id)))
                }
                return dataSpec
            }
        }
        val resolvedUpstream = DefaultDataSource.Factory(this, ResolvingDataSource.Factory(http, resolver))
        AudioCache.initialize(this, resolvedUpstream)
        val dataSources = AudioCache.dataSourceFactory()

        // Standard Media3 audio pipeline with the 8D rotation processor in the sink chain.
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink? {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(EightDAudioProcessor()))
                    .build()
            }
        }
        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSources))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pause when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_NETWORK)  // keep CPU + Wi-Fi awake while streaming with the screen off
            .setLoadControl(
                DefaultLoadControl.Builder()
                    // Big forward buffer (up to 2 min) absorbs slow or unstable connections;
                    // small start thresholds let a song begin after the first second of audio.
                    .setBufferDurationsMs(30_000, 120_000, 1_000, 2_000)
                    .setBackBuffer(30_000, true)
                    .build()
            )
            .build()

        // A track that cannot be played (removed, region-locked, expired link) must not stop the queue.
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                errorRetries = 0
                retryRunnable?.let { mainHandler.removeCallbacks(it) }
                retryRunnable = null
                mediaItem?.let { item ->
                    runCatching { item.toTrack() }.getOrNull()?.let { track ->
                        // History and play stats are saved here so they also work with the app closed.
                        runCatching { library.addRecent(track) }
                        recordTrackInStats(track)
                    }
                }
                refreshControls()
                maybeExtendQueue(player)
                updateWidget(player)
                // Crossfade in the next song when this one ended on its own.
                fadeOutItemIndex = -1
                if (crossfadeEnabled && mediaItem != null &&
                    (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)) {
                    startRamp(player, 0f, 1f, (crossfadeMs / 2).coerceAtLeast(250L))
                } else {
                    stopRamp(player, restoreVolume = true)
                }
            }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                refreshControls()
                updateWidget(player)
            }
            override fun onRepeatModeChanged(repeatMode: Int) {
                refreshControls()
                updateWidget(player)
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    errorRetries = 0
                    prefetchNext(player)
                } else if (!player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
                    // Paused or the queue ended mid-fade: put the volume back to the user level.
                    fadeOutItemIndex = -1
                    stopRamp(player, restoreVolume = true)
                }
                updateWidget(player)
            }
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    // The user moved inside the song: forget the fade so it can run again near the end.
                    fadeOutItemIndex = -1
                    stopRamp(player, restoreVolume = true)
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                // Keep autoplay going at a true end of the queue, also with the app closed.
                if (playbackState == Player.STATE_ENDED) maybeExtendQueue(player, force = true)
            }
            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                prefetchNext(player)
            }
            override fun onPlayerError(error: PlaybackException) {
                val item = player.currentMediaItem
                val track = runCatching { item?.toTrack() }.getOrNull()
                val canRetry = track != null && !track.isLocal &&
                    isTransient(error) && errorRetries < MAX_ERROR_RETRIES
                if (canRetry && item != null) {
                    errorRetries++
                    val mediaId = item.mediaId
                    // Drop the cached stream URL so the retry resolves a fresh link.
                    Yt.invalidateStream(mediaId)
                    val waitMs = 1_000L * (1L shl (errorRetries - 1)) // 1, 2, 4, 8 s
                    retryRunnable?.let { mainHandler.removeCallbacks(it) }
                    val retry = Runnable {
                        retryRunnable = null
                        // Ignore the retry if the user moved to another song meanwhile.
                        if (player.currentMediaItem?.mediaId != mediaId) return@Runnable
                        player.prepare()
                        player.play()
                    }
                    retryRunnable = retry
                    mainHandler.postDelayed(retry, waitMs)
                } else if (player.hasNextMediaItem()) {
                    // A dead or unavailable track must not stop the queue.
                    errorRetries = 0
                    retryRunnable?.let { mainHandler.removeCallbacks(it) }
                    retryRunnable = null
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
            }
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioFx.attach(audioSessionId)
            }
        })
        AudioFx.init(this)
        AudioFx.attach(player.audioSessionId)

        val likeCommand = SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY)
        library = Library(this)
        getSharedPreferences("library", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(favoritesListener)
        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                    .buildUpon().add(likeCommand)
                    .add(SessionCommand(ACTION_ROUTE_TO_DEVICE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_VOLUME, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_CYCLE_REPEAT, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SLEEP_TIMER, Bundle.EMPTY)).build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(commands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                if (customCommand.customAction == ACTION_TOGGLE_LIKE) {
                    session.player.currentMediaItem?.let { item ->
                        val track = item.toTrack()
                        val currentlyLiked = library.favorites().any { it.id == track.id }
                        if (track.isLocal) {
                            library.toggleFavorite(track)
                        } else if (Auth.loggedIn) {
                            serviceScope.launch {
                                runCatching {
                                    com.rustym.mobile.data.Ytm.setLike(track.id, !currentlyLiked)
                                    val remote = com.rustym.mobile.data.Ytm.liked()
                                    library.replaceFavorites(remote + library.favorites().filter { it.isLocal })
                                }
                            }
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                if (customCommand.customAction == ACTION_SLEEP_TIMER) {
                    setSleepTimer(args.getInt("minutes", 0))
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                if (customCommand.customAction == ACTION_TOGGLE_SHUFFLE) {
                    val p = session?.player
                    if (p != null) {
                        p.shuffleModeEnabled = !p.shuffleModeEnabled
                        refreshControls()
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                if (customCommand.customAction == ACTION_CYCLE_REPEAT) {
                    val p = session?.player
                    if (p != null) {
                        p.repeatMode = when (p.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        refreshControls()
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                if (customCommand.customAction == ACTION_SET_VOLUME) {
                    val level = args.getFloat("volume", 1f).coerceIn(0f, 1f)
                    baseVolume = level
                    fadeOutItemIndex = -1
                    stopRamp(session.player, restoreVolume = false)
                    runCatching { session.player.volume = level }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                if (customCommand.customAction == ACTION_ROUTE_TO_DEVICE) {
                    // The audio sink lives on ExoPlayer, so routing requests come through the session.
                    val id = args.getInt("id", -1)
                    val type = args.getInt("type", -1)
                    runCatching {
                        val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
                        val device = if (id == -1) null else
                            am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS)
                                .firstOrNull { it.id == id && it.type == type }
                        (session.player as? ExoPlayer)?.setPreferredAudioDevice(device)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
            }
        }
        session = MediaSession.Builder(this, player)
            .setCallback(callback)
            .setSessionActivity(
                android.app.PendingIntent.getActivity(
                    this, 0,
                    android.content.Intent(this, com.rustym.mobile.MainActivity::class.java),
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
            )
            .build()
        refreshControls()
        updateWidget(player)
        mainHandler.postDelayed(listeningTick, 15_000L)
        getSharedPreferences("rustym_settings", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(settingsListener)
        loadPlaybackPrefs()
        mainHandler.postDelayed(crossfadeTick, 100L)

        // Resume a sleep timer that was started before the service was recreated.
        val prefs = getSharedPreferences("rustym_settings", MODE_PRIVATE)
        val sleepUntil = prefs.getLong("sleep_until_ms", 0L)
        if (sleepUntil > System.currentTimeMillis()) {
            mainHandler.postDelayed(sleepRunnable, sleepUntil - System.currentTimeMillis())
        } else if (sleepUntil != 0L) {
            prefs.edit().remove("sleep_until_ms").remove("sleep_minutes").apply()
        }
    }

    /** Paint the home-screen widget with the current song / play state. */
    private fun updateWidget(player: Player) {
        // ExoPlayer may only be touched on the thread it was created on (main); read state here,
        // then hand the values to the IO scope which decodes the artwork.
        val track = runCatching { player.currentMediaItem?.toTrack() }.getOrNull()
        val playing = runCatching { player.isPlaying }.getOrDefault(false)
        serviceScope.launch {
            PlayerWidget.update(this@PlaybackService, track, playing)
        }
    }

    /** Save one played song into the play-count statistics file. */
    private fun recordTrackInStats(track: Track) {
        runCatching {
            val prefs = getSharedPreferences("rustym_stats", MODE_PRIVATE)
            val saved = JSONArray(prefs.getString("play_counts", "[]"))
            val counts = LinkedHashMap<String, Int>()
            val tracks = HashMap<String, Track>()
            for (i in 0 until saved.length()) {
                val item = saved.getJSONObject(i)
                val id = item.getString("id")
                counts[id] = item.optInt("count")
                if (item.has("title")) {
                    tracks[id] = Track(id, item.optString("title"), item.optString("artist"), item.optString("thumb"), item.optLong("dur"), item.optString("local"))
                }
            }
            tracks[track.id] = track
            counts[track.id] = (counts[track.id] ?: 0) + 1
            val out = JSONArray()
            counts.forEach { (id, count) ->
                val t = tracks[id]
                out.put(JSONObject().put("id", id).put("count", count)
                    .put("title", t?.title.orEmpty()).put("artist", t?.artist.orEmpty())
                    .put("thumb", t?.thumb.orEmpty()).put("dur", t?.durationSec ?: 0L)
                    .put("local", t?.local.orEmpty()))
            }
            prefs.edit().putString("play_counts", out.toString()).apply()
        }
    }

    /**
     * Keeps the queue going from YouTube radio. This runs in the service so autoplay
     * works even after the app is swiped away. Player calls stay on the main thread.
     */
    private fun maybeExtendQueue(player: Player, force: Boolean = false) {
        val track = runCatching { player.currentMediaItem?.toTrack() }.getOrNull() ?: return
        if (track.isLocal || track.id.isBlank()) return
        val autoplayOn = getSharedPreferences("rustym_settings", MODE_PRIVATE).getBoolean("autoplay", true)
        if (!autoplayOn || autoplayBusy) return
        if (!force && player.mediaItemCount - player.currentMediaItemIndex > Recommendations.AUTOPLAY_LOOKAHEAD) return
        val round = "${track.id}:${player.mediaItemCount}:${if (force) "end" else "near"}"
        if (!force && autoplayRound == round) return
        autoplayRound = round
        autoplayBusy = true
        serviceScope.launch {
            try {
                val existingIds = withContext(Dispatchers.Main) {
                    (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }.toSet()
                }
                val sourceId = QueueSession.sourceId
                val fresh = withContext(Dispatchers.IO) {
                    val playlistSeed = sourceId?.let { QueueRules.radioSeedFor(it) }?.takeIf { it.startsWith("RDAMPL") }
                    if (playlistSeed != null && sourceId != null) {
                        runCatching { Ytm.playlistRadio(sourceId) }.getOrDefault(emptyList())
                            .ifEmpty { Recommendations.forQueue(track, existingIds, QueueRules.AUTOPLAY_BATCH) }
                    } else {
                        Recommendations.forQueue(track, existingIds, QueueRules.AUTOPLAY_BATCH)
                    }
                }
                withContext(Dispatchers.Main) {
                    // The user may have started another queue while the radio was loading.
                    if (player.currentMediaItem?.mediaId != track.id) return@withContext
                    val base = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toTrack() }
                    val (keptBase, _) = QueueRules.trimPlayed(base, player.currentMediaItemIndex)
                    val dropped = base.size - keptBase.size
                    if (dropped > 0) player.removeMediaItems(0, dropped)
                    val (merged, added) = QueueRules.absorbAutoplay(keptBase, fresh)
                    if (added > 0) {
                        val additions = merged.takeLast(added).map { it.copy(autoplay = true).toMediaItem() }
                        player.addMediaItems(additions)
                        if (player.playbackState == Player.STATE_ENDED) {
                            player.prepare()
                            player.play()
                        }
                    }
                }
            } finally {
                autoplayBusy = false
            }
        }
    }

    /** True for errors that a later retry can fix (timeouts, dropped links, server errors). */
    private fun isTransient(error: PlaybackException): Boolean {
        var cause: Throwable? = error
        while (cause != null) {
            if (cause.message.orEmpty().contains("No playable audio stream", ignoreCase = true)) return false
            cause = cause.cause
        }
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> true
            else -> false
        }
    }

    /** Widget transport buttons arrive here as start-service intents. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val p = session?.player
        when (intent?.action) {
            PlayerWidget.ACTION_PLAY_PAUSE -> {
                if (p != null) {
                    if (p.isPlaying) p.pause() else p.play()
                    updateWidget(p)
                }
            }
            PlayerWidget.ACTION_NEXT -> {
                if (p != null && p.hasNextMediaItem()) {
                    p.seekToNextMediaItem()
                    if (!p.isPlaying) p.play()
                    updateWidget(p)
                }
            }
            PlayerWidget.ACTION_PREV -> {
                if (p != null) {
                    p.seekToPreviousMediaItem()
                    if (!p.isPlaying) p.play()
                    updateWidget(p)
                }
            }
            PlayerWidget.ACTION_REFRESH -> p?.let { updateWidget(it) }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun prefetchNext(player: Player) {
        // Only warm the next song, and only while music is playing, so background
        // downloads never take bandwidth from the song that is starting or rebuffering.
        if (!player.isPlaying) return
        val start = player.currentMediaItemIndex.coerceAtLeast(0) + 1
        val tracks = (start until minOf(player.mediaItemCount, start + 2)).mapNotNull {
            runCatching { player.getMediaItemAt(it).toTrack() }.getOrNull()
        }
        tracks.forEach { track ->
            if (!track.isLocal && track.id.isNotBlank()) {
                // Resolve the stream URL first so the next song starts without waiting for YouTube.
                serviceScope.launch { runCatching { Yt.audioUrl(track.id) } }
            }
            serviceScope.launch { AudioCache.prefetch(track) }
        }
    }

    /** The sleep timer lives in the service, so it keeps working after the app is closed. */
    private fun setSleepTimer(minutes: Int) {
        val prefs = getSharedPreferences("rustym_settings", MODE_PRIVATE)
        mainHandler.removeCallbacks(sleepRunnable)
        if (minutes <= 0) {
            prefs.edit().remove("sleep_until_ms").remove("sleep_minutes").apply()
        } else {
            val until = System.currentTimeMillis() + minutes * 60_000L
            prefs.edit().putLong("sleep_until_ms", until).putInt("sleep_minutes", minutes).apply()
            mainHandler.postDelayed(sleepRunnable, until - System.currentTimeMillis())
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        AudioFx.release()
        serviceScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        getSharedPreferences("library", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(favoritesListener)
        getSharedPreferences("rustym_settings", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(settingsListener)
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
