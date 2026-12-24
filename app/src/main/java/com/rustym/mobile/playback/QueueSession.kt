package com.rustym.mobile.playback

/**
 * The source of the current queue (playlist / album / radio id), shared between the UI
 * and the playback service. The service needs it to keep autoplay going after the app
 * is closed, because the screen's ViewModel is gone at that point.
 */
object QueueSession {
    @Volatile var sourceId: String? = null
    @Volatile var sourceName: String? = null
}
