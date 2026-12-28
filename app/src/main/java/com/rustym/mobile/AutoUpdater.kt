package com.rustym.mobile

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Update preferences shared by the startup check and Settings.
 *
 * Rustym only checks GitHub for a newer release and shows the release page.
 * It does not download or install APKs itself: the browser and Android's
 * package installer handle the download, Play Protect scan and user consent.
 */
object AutoUpdater {
    private const val PREFS = "rustym_settings"
    private const val KEY = "auto_update_enabled"
    private const val KEY_LAST_CHECK = "last_update_check_ms"
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    /** Preferences + live state; Compose-observable. */
    var enabled by mutableStateOf(true)
        private set

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Auto-check is on by default for new installs; a saved choice still wins.
        enabled = prefs.getBoolean(KEY, true)
    }

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
    }

    /** Remembers that the startup check ran just now. */
    fun recordCheck(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
    }

    /**
     * True when the daily update check is due; records the new time when it returns true.
     * The first call (no stored time yet) records the time and returns false, because the
     * startup check already covers that launch.
     */
    fun claimDailyCheck(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        if (last == 0L || now - last < DAY_MS) {
            if (last == 0L) prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
            return false
        }
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
        return true
    }
}
