package com.rustym.mobile

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Hands-free updates: check GitHub, download the release APK and stage its
 * install through PackageInstaller. The system then shows the one-tap install
 * confirmation ("Install" / "Update"), which is Android's requirement for
 * sideloaded packages. The user grants "Install unknown apps" for Rustym once.
 */
object AutoUpdater {
    private const val PREFS = "rustym_settings"
    private const val KEY = "auto_update_enabled"
    private const val ACTION_INSTALL_STATUS = "com.rustym.mobile.action.INSTALL_STATUS"

    /** Preferences + live status; both are Compose-observable. */
    var enabled by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var status by mutableStateOf<String?>(null)
        private set
    var progress by mutableStateOf<Int?>(null)
        private set

    fun init(context: Context) {
        // On by default: new installs check, download and install updates in the background.
        enabled = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)
    }

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
        if (!value) { status = null; progress = null }
    }

    /**
     * The full background flow: check for a newer release, download its APK and
     * stage the install. Returns a short user-facing result message.
     */
    suspend fun run(context: Context): String {
        if (busy) return "An update is already in progress…"
        busy = true
        progress = null
        try {
            val versionName = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            status = "Checking for updates…"
            val latest = Updater.releases(1).firstOrNull()
            when {
                latest == null -> return "Couldn't reach GitHub - check your connection.".also { status = it }
                !Updater.isNewer(latest.tag, versionName) ->
                    return "No new release - you're on the latest version ($versionName).".also { status = it }
                latest.apkUrl.isBlank() ->
                    return "New version ${latest.tag} is out, but it has no APK attached yet.".also { status = it }
            }

            if (!context.packageManager.canRequestPackageInstalls()) {
                return "Allow \"Install unknown apps\" for Rustym in Android settings, then try again.".also { status = it }
            }

            status = "Downloading Rustym ${latest.tag.removePrefix("v")}…"
            val apk = downloadApk(context, latest.apkUrl) { pct ->
                progress = pct
                if (pct != null) status = "Downloading… $pct%"
            } ?: return "Download failed - check your connection.".also { status = it }
            progress = null

            status = "Ready to install - confirm in the dialog…"
            val staged = withContext(Dispatchers.IO) { runCatching { stageInstall(context, apk) } }
            if (staged.isFailure) {
                apk.delete()
                val why = staged.exceptionOrNull()?.message.orEmpty()
                return "Couldn't start the install${if (why.isNotBlank()) " - $why" else ""}.".also { status = it }
            }
            return "Rustym ${latest.tag.removePrefix("v")} is ready - tap Install in the dialog."
        } finally {
            progress = null
            busy = false
        }
    }

    /** Streams the release APK into the app cache, reporting percent progress. */
    private suspend fun downloadApk(context: Context, url: String, onProgress: (Int?) -> Unit): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val c = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 30000
                }
                if (c.responseCode !in 200..299) return@runCatching null
                val total = c.contentLengthLong.takeIf { it > 0 }
                val out = File(context.cacheDir, "rustym-update.apk").apply { delete() }
                c.inputStream.use { input ->
                    out.outputStream().use { output ->
                        if (total == null) input.copyTo(output)
                        else {
                            var copied = 0L
                            var lastPct = -1
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                output.write(buf, 0, n)
                                copied += n
                                val pct = ((copied * 100) / total).toInt()
                                if (pct != lastPct) { lastPct = pct; onProgress(pct) }
                            }
                        }
                    }
                }
                c.disconnect()
                onProgress(null)
                out
            }.getOrNull()
        }

    /**
     * Streams the APK into a PackageInstaller session and commits it. The system
     * posts the install confirmation; our broadcast receiver relaunches it if the
     * user leaves it (STATUS_PENDING_USER_ACTION).
     */
    private fun stageInstall(context: Context, apk: File) {
        val appContext = context.applicationContext
        val installer = appContext.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            // Self-update: with UPDATE_PACKAGES_WITHOUT_USER_ACTION in the manifest, Android 12+
            // installs the update without the system prompt (and its Play Protect scan).
            setAppPackageName(appContext.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        val session = installer.openSession(sessionId)
        try {
            apk.inputStream().use { input ->
                session.openWrite("rustym_apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }

            // Register before commit so the install status broadcast cannot arrive first.
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context, intent: Intent) {
                    val extras = intent.extras ?: return
                    when (extras.getInt(PackageInstaller.EXTRA_STATUS, -1)) {
                        PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                            @Suppress("DEPRECATION")
                            val confirm = extras.get(Intent.EXTRA_INTENT) as? Intent
                            runCatching {
                                confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                appContext.startActivity(confirm!!)
                            }
                        }
                        PackageInstaller.STATUS_SUCCESS -> {
                            status = "Install confirmed - the new version starts after it finishes."
                            runCatching { appContext.unregisterReceiver(this) }
                        }
                        else -> {
                            val msg = extras.getString(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                            status = "Install didn't finish${if (msg.isNotBlank()) " - $msg" else ""}."
                            runCatching { appContext.unregisterReceiver(this) }
                        }
                    }
                }
            }
            val filter = IntentFilter(ACTION_INSTALL_STATUS)
            if (Build.VERSION.SDK_INT >= 33) {
                appContext.registerReceiver(receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(receiver, filter)
            }

            val statusIntent = Intent(ACTION_INSTALL_STATUS).setPackage(appContext.packageName)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            session.commit(PendingIntent.getBroadcast(appContext, sessionId, statusIntent, flags).intentSender)
        } finally {
            session.close()
        }
    }
}
