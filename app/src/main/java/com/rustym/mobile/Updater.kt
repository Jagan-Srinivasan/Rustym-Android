package com.rustym.mobile

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * GitHub release lookup shared by the startup update check, the What's-new dialog
 * and the Settings "Check for updates" card. No auth: the repo is public.
 *
 * Responses are cached on disk and revalidated with the ETag header (If-None-Match).
 * GitHub does not count a 304 "not modified" answer against the hourly rate limit,
 * and the cache also gives an offline fallback when the network is down.
 */
object Updater {
    private const val API = "https://api.github.com/repos/Jagan-Srinivasan/Rustym-Android/releases"
    private const val PREFS = "rustym_updater_cache"
    private const val KEY_BODY = "body"
    private const val KEY_ETAG = "etag"

    data class Release(
        val tag: String,
        val url: String,
        val notes: String,
        val apkUrl: String = "",
        /** APK size in bytes from the release asset (0 when unknown). */
        val apkSize: Long = 0L,
        /** Lower-case SHA-256 hex digest from the release asset (empty when GitHub has none). */
        val apkSha256: String = "",
    )

    /** The newest releases, newest first. Empty list on any network/parse failure. */
    suspend fun releases(count: Int = 8): List<Release> = withContext(Dispatchers.IO) {
        val app = RustymApp.instance
        val prefs = app?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cachedBody = prefs?.getString(KEY_BODY, null)?.takeIf { it.isNotBlank() }
        runCatching {
            val c = (java.net.URL("$API?per_page=$count").openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                // Only ask for "not modified" when we already have a usable cached list.
                if (cachedBody != null) {
                    prefs?.getString(KEY_ETAG, null)?.takeIf { it.isNotBlank() }?.let {
                        setRequestProperty("If-None-Match", it)
                    }
                }
            }
            val code = c.responseCode
            val fresh = if (code in 200..299) c.inputStream.bufferedReader().use { it.readText() } else ""
            val etag = c.getHeaderField("ETag")
            c.disconnect()
            val body = when {
                code == 304 && cachedBody != null -> cachedBody
                fresh.isNotBlank() -> {
                    if (prefs != null) {
                        prefs.edit().putString(KEY_BODY, fresh).apply()
                        prefs.edit().apply {
                            if (etag.isNullOrBlank()) remove(KEY_ETAG) else putString(KEY_ETAG, etag)
                        }.apply()
                    }
                    fresh
                }
                // Network error / rate limit: use the cached list when there is one.
                cachedBody != null -> cachedBody
                else -> ""
            }
            parse(body)
        }.getOrElse {
            runCatching { parse(cachedBody.orEmpty()) }.getOrDefault(emptyList())
        }
    }

    private fun parse(body: String): List<Release> {
        if (body.isBlank()) return emptyList()
        val arr = JSONArray(body)
        return (0 until arr.length()).map { i ->
            val r = arr.getJSONObject(i)
            val assets = r.optJSONArray("assets")
            var apk = ""
            var apkSize = 0L
            var apkSha256 = ""
            if (assets != null) {
                for (a in 0 until assets.length()) {
                    val asset = assets.getJSONObject(a)
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apk = asset.optString("browser_download_url")
                        apkSize = asset.optLong("size", 0L)
                        // GitHub returns "digest": "sha256:<hex>" for release assets.
                        apkSha256 = asset.optString("digest").removePrefix("sha256:").lowercase()
                        break
                    }
                }
            }
            Release(
                tag = r.optString("tag_name"),
                url = r.optString("html_url"),
                notes = r.optString("body"),
                apkUrl = apk,
                apkSize = apkSize,
                apkSha256 = apkSha256,
            )
        }
    }

    /** True when [remoteTag] (e.g. "v1.1.0") is strictly newer than [currentVersion]. */
    fun isNewer(remoteTag: String, currentVersion: String): Boolean {
        fun parts(s: String) = s.removePrefix("v").removePrefix("V")
            .split('.').map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val r = parts(remoteTag)
        val c = parts(currentVersion)
        for (i in 0 until 3) {
            val rv = r.getOrNull(i) ?: 0
            val cv = c.getOrNull(i) ?: 0
            if (rv != cv) return rv > cv
        }
        return false
    }

    /** The release whose tag matches the installed version ("v1.0.2" / "1.0.2"). */
    fun forVersion(list: List<Release>, versionName: String): Release? =
        list.firstOrNull {
            it.tag.removePrefix("v").removePrefix("V").equals(versionName, ignoreCase = true)
        }
}
