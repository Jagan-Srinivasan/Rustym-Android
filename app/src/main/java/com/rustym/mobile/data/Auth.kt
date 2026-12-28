package com.rustym.mobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The signed-in Google/YouTube session: the cookies the YouTube Music website would hold.
 * Stored encrypted with a key in the Android Keystore; never leaves the device except in requests to YouTube.
 *
 * Keystore / encrypted-prefs work can take several seconds on some devices (and much longer on
 * the very first launch after install), so the session is loaded on a background thread -
 * doing it on the main thread froze the app at startup. Use [onReady] to observe the load.
 */
object Auth {
    private lateinit var app: Context
    @Volatile private var map: Map<String, String> = emptyMap()
    @Volatile private var cachedPrefs: SharedPreferences? = null
    @Volatile private var storageTried = false
    @Volatile private var ready = false
    private val readyListeners = CopyOnWriteArrayList<() -> Unit>()

    fun init(ctx: Context) {
        app = ctx.applicationContext
        kotlin.concurrent.thread(name = "auth-load") {
            val loaded = parse(prefs()?.getString("cookies", "").orEmpty())
            // Mark ready and take the listeners in one lock, so no callback can be missed.
            val listeners = synchronized(this@Auth) {
                map = loaded
                ready = true
                readyListeners.toList().also { readyListeners.clear() }
            }
            listeners.forEach { runCatching { it() } }
        }
    }

    /** Runs [block] once the session is loaded; immediately if it already is. */
    fun onReady(block: () -> Unit) {
        val runNow = synchronized(this) {
            if (ready) {
                true
            } else {
                readyListeners.add(block)
                false
            }
        }
        if (runNow) block()
    }

    /** Encrypted storage, or null when the device Keystore is broken. */
    private fun prefs(): SharedPreferences? {
        cachedPrefs?.let { return it }
        if (storageTried) return null
        synchronized(this) {
            cachedPrefs?.let { return it }
            if (storageTried) return null
            storageTried = true
            return try {
                val key = MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
                EncryptedSharedPreferences.create(
                    app, "auth", key,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                ).also { cachedPrefs = it }
            } catch (e: Exception) {
                // Never write login cookies unencrypted: keep this session in memory only.
                null
            }
        }
    }

    fun parse(header: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (part in header.split(";")) {
            val kv = part.trim()
            val i = kv.indexOf('=')
            if (i > 0) out[kv.substring(0, i)] = kv.substring(i + 1)
        }
        return out
    }

    fun cookies(): Map<String, String> = map

    val loggedIn: Boolean
        get() = map.containsKey("SAPISID") || map.containsKey("__Secure-3PAPISID")

    fun hasLoginCookie(c: Map<String, String>) = c.containsKey("SAPISID") || c.containsKey("__Secure-3PAPISID")

    fun save(cookies: Map<String, String>) {
        map = LinkedHashMap(cookies)
        prefs()?.edit()?.putString("cookies", cookies.entries.joinToString("; ") { "${it.key}=${it.value}" })?.apply()
    }

    fun clear() {
        map = emptyMap()
        prefs()?.edit()?.remove("cookies")?.apply()
    }
}
