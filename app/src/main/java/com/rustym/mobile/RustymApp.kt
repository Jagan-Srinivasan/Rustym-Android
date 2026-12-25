package com.rustym.mobile

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import com.rustym.mobile.data.Auth
import com.rustym.mobile.data.Yt
import com.rustym.mobile.playback.AudioFx
import com.rustym.mobile.ui.ThemeStore
import kotlin.concurrent.thread

class RustymApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        CrashReporter.install(this)
        Auth.init(this)
        ThemeStore.init(this)
        // Load saved sound-effects state early so Settings shows it before playback starts.
        AudioFx.init(this)
        // After a network switch, drop old idle connections so requests do not hang on them.
        runCatching {
            getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) { Yt.dropIdleConnections() }
                    override fun onLost(network: Network) { Yt.dropIdleConnections() }
                },
            )
        }
        thread(name = "yt-init") { Yt.init(applicationContext); Yt.warmUp() }
    }

    companion object {
        /** Set once at process start; used by helpers that need a Context but have no caller one. */
        @Volatile var instance: RustymApp? = null
            private set
    }
}
