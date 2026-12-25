package com.rustym.mobile.playback

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import com.rustym.mobile.MainActivity
import com.rustym.mobile.R
import com.rustym.mobile.data.Track
import kotlin.math.max

/**
 * Home-screen widgets: compact player + lyrics widget.
 * State is painted by [PlayerWidget.update], which PlaybackService/VM calls when playback or
 * lyrics change. Button taps go straight to PlaybackService actions.
 */
object PlayerWidget {
    const val ACTION_PLAY_PAUSE = "com.rustym.mobile.widget.PLAY_PAUSE"
    const val ACTION_NEXT = "com.rustym.mobile.widget.NEXT"
    const val ACTION_PREV = "com.rustym.mobile.widget.PREV"
    const val ACTION_LIKE = "com.rustym.mobile.widget.LIKE"
    const val ACTION_REFRESH = "com.rustym.mobile.widget.REFRESH"

    // Artwork is decoded on a background scope; keep the last bitmap to avoid re-decoding.
    private var lastUrl: String? = null
    private var lastArt: Bitmap? = null
    // Last painted state, so widgets can repaint without starting the service.
    @Volatile private var lastTrack: Track? = null
    @Volatile private var lastPlaying: Boolean = false
    @Volatile private var lastLiked: Boolean = false
    @Volatile private var lastLyric: String = ""
    @Volatile private var lastLyricSource: String = ""

    fun update(
        context: Context,
        track: Track?,
        isPlaying: Boolean,
        liked: Boolean = lastLiked,
        lyric: String = lastLyric,
        lyricSource: String = lastLyricSource,
    ) {
        lastTrack = track
        lastPlaying = isPlaying
        lastLiked = liked
        lastLyric = lyric
        lastLyricSource = lyricSource
        paint(context, track, isPlaying, liked, lyric, lyricSource)
    }

    /** Repaint with the last known state. Safe to call from a widget broadcast. */
    fun repaint(context: Context) = paint(context, lastTrack, lastPlaying, lastLiked, lastLyric, lastLyricSource)

    /** Update only the lyric line (used by the now-playing UI while the app is open). */
    fun updateLyric(context: Context, lyric: String, source: String = lastLyricSource) {
        lastLyric = lyric
        lastLyricSource = source
        paint(context, lastTrack, lastPlaying, lastLiked, lastLyric, lastLyricSource)
    }

    private fun paint(
        context: Context,
        track: Track?,
        isPlaying: Boolean,
        liked: Boolean,
        lyric: String,
        lyricSource: String,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val art = resolveArt(track)
        paintPlayerWidget(context, manager, track, isPlaying, liked, art)
        paintLyricsWidget(context, manager, track, isPlaying, liked, lyric, lyricSource, art)
    }

    private fun resolveArt(track: Track?): Bitmap? {
        if (track == null) {
            lastUrl = null
            lastArt = null
            return null
        }
        val cached = if (track.thumb == lastUrl) lastArt else decodeArt(track.thumb)
        if (track.thumb != lastUrl) {
            lastUrl = track.thumb
            lastArt = cached
        }
        return cached
    }

    private fun paintPlayerWidget(
        context: Context,
        manager: AppWidgetManager,
        track: Track?,
        isPlaying: Boolean,
        liked: Boolean,
        art: Bitmap?,
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, PlayerWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = RemoteViews(context.packageName, R.layout.player_widget)
        bindCommon(context, views, track, isPlaying, liked, art)
        manager.updateAppWidget(ids, views)
    }

    private fun paintLyricsWidget(
        context: Context,
        manager: AppWidgetManager,
        track: Track?,
        isPlaying: Boolean,
        liked: Boolean,
        lyric: String,
        lyricSource: String,
        art: Bitmap?,
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, LyricsWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = RemoteViews(context.packageName, R.layout.lyrics_widget)
        bindCommon(context, views, track, isPlaying, liked, art)
        val line = when {
            track == null -> context.getString(R.string.widget_lyrics_idle)
            lyric.isNotBlank() -> lyric
            else -> context.getString(R.string.widget_lyrics_missing)
        }
        views.setTextViewText(R.id.wLyric, line)
        views.setTextViewText(
            R.id.wLyricSource,
            if (track != null && lyricSource.isNotBlank()) lyricSource else context.getString(R.string.widget_lyrics_label),
        )
        manager.updateAppWidget(ids, views)
    }

    private fun bindCommon(
        context: Context,
        views: RemoteViews,
        track: Track?,
        isPlaying: Boolean,
        liked: Boolean,
        art: Bitmap?,
    ) {
        if (track == null) {
            views.setTextViewText(R.id.wTitle, context.getString(R.string.app_name))
            views.setTextViewText(R.id.wArtist, context.getString(R.string.widget_idle))
            views.setImageViewResource(R.id.wArt, R.mipmap.ic_launcher)
            views.setImageViewResource(R.id.wPlayPause, R.drawable.ic_w_play)
        } else {
            views.setTextViewText(R.id.wTitle, track.title)
            views.setTextViewText(R.id.wArtist, track.artist)
            views.setImageViewResource(R.id.wPlayPause, if (isPlaying) R.drawable.ic_w_pause else R.drawable.ic_w_play)
            if (art != null) views.setImageViewBitmap(R.id.wArt, art)
            else views.setImageViewResource(R.id.wArt, R.mipmap.ic_launcher)
        }
        views.setImageViewResource(R.id.wLike, if (liked) R.drawable.ic_w_like_filled else R.drawable.ic_w_like)

        // Tapping the artwork / title opens the app.
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.wArt, open)
        views.setOnClickPendingIntent(R.id.wTitleBox, open)

        // Transport buttons talk to the PlaybackService directly.
        mapOf(
            R.id.wPrev to ACTION_PREV,
            R.id.wPlayPause to ACTION_PLAY_PAUSE,
            R.id.wNext to ACTION_NEXT,
            R.id.wLike to ACTION_LIKE,
        ).forEach { (id, action) ->
            val pi = PendingIntent.getService(
                context, id,
                Intent(context, PlaybackService::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(id, pi)
        }
    }

    private fun decodeArt(url: String): Bitmap? = runCatching {
        if (url.isBlank()) return null
        val hi = Regex("=w\\d+-h\\d+")
        val c = (java.net.URL(url.replace(hi, "=w320-h320")).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
        }
        try { c.inputStream.use { BitmapFactory.decodeStream(it) } } finally { c.disconnect() }
    }.getOrNull()
}

/** Receiver the system calls when the player widget is placed or refreshed. */
class PlayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        runCatching { PlayerWidget.repaint(context) }
    }
}

/** Receiver the system calls when the lyrics widget is placed or refreshed. */
class LyricsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        runCatching { PlayerWidget.repaint(context) }
    }
}
