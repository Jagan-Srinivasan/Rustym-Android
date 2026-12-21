package com.rustym.mobile.data

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/** One playable song. [id] is the 11-character YouTube video id. */
data class Shelf(
    val title: String,
    val tracks: List<Track>,
)

/** A public YouTube playlist found by search; [url] is safe to pass to NewPipeExtractor. */
data class PlaylistHint(
    val url: String,
    val title: String,
    val thumb: String,
)

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val thumb: String,
    val durationSec: Long,
    /** content:// or file:// URI for a song stored on the phone; empty for YouTube songs. */
    val local: String = "",
    /** Queue marks adapted from Limusic: Play next, Add to queue, autoplay filler, radio suggestion. */
    val queued: Boolean = false,
    val queuedEnd: Boolean = false,
    val autoplay: Boolean = false,
    val suggested: Boolean = false,
) {
    val isLocal: Boolean get() = local.isNotEmpty()
}

const val WATCH_URL = "https://www.youtube.com/watch?v="

/**
 * Rewrite large YouTube thumbnails to the size actually drawn. Coil caches by URL, so asking for a
 * 1,200px image in a 52dp row wastes bandwidth and delays the rest of the list.
 */
fun String.thumbnailFor(px: Int): String {
    if (isBlank()) return this
    return when {
        contains("i.ytimg.com/vi/") -> {
            val variant = if (px >= 480) "hqdefault" else "mqdefault"
            replace(Regex("/(maxres|sd|hq|mq|hq1|hq2|hq3)default\\.jpg"), "/$variant.jpg")
        }
        contains("googleusercontent.com") || contains("ggpht.com") -> {
            val sized = replace(Regex("=w\\d+-h\\d+"), "=w$px-h$px")
            if (sized != this) sized else sized.replace(Regex("=s\\d+"), "=s$px")
        }
        else -> this
    }
}

/**
 * The URI is only a placeholder ("watch?v=ID"): PlaybackService swaps it for the real, short-lived
 * audio stream URL at the moment ExoPlayer needs it, so queued songs never hold an expired link.
 */
fun Track.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id)
        .setUri(if (local.isNotEmpty()) local else WATCH_URL + id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setArtworkUri(if (thumb.isNotEmpty()) Uri.parse(thumb) else null)
                .setExtras(Bundle().apply {
                    putLong("dur", durationSec)
                    putString("local", local)
                    putBoolean("queued", queued)
                    putBoolean("queuedEnd", queuedEnd)
                    putBoolean("autoplay", autoplay)
                    putBoolean("suggested", suggested)
                })
                .build()
        )
        .build()

fun MediaItem.toTrack(): Track =
    Track(
        id = mediaId,
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        thumb = mediaMetadata.artworkUri?.toString().orEmpty(),
        durationSec = mediaMetadata.extras?.getLong("dur") ?: 0L,
        local = mediaMetadata.extras?.getString("local").orEmpty(),
        queued = mediaMetadata.extras?.getBoolean("queued") == true,
        queuedEnd = mediaMetadata.extras?.getBoolean("queuedEnd") == true,
        autoplay = mediaMetadata.extras?.getBoolean("autoplay") == true,
        suggested = mediaMetadata.extras?.getBoolean("suggested") == true,
    )
