package com.rustym.mobile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Hands-free updates: check GitHub, download the release APK and stage its
 * install through PackageInstaller. Android shows its one-tap install dialog
 * when the phone needs it ("Update" / "Install"). The user grants "Install
 * unknown apps" for Rustym once. On Android 12+ phones that allow it, a
 * self-update installs quietly without the dialog. Xiaomi HyperOS refuses
 * quiet self-updates and always needs the dialog, so Rustym asks for it there.
 */
object AutoUpdater {
    private const val PREFS = "rustym_settings"
    private const val KEY = "auto_update_enabled"
    private const val KEY_LAST_CHECK = "last_update_check_ms"
    private const val KEY_BUSY = "update_in_progress"
    private const val KEY_SESSION = "update_session_id"
    private const val KEY_FROM_VERSION = "update_from_version"
    private const val ACTION_INSTALL_STATUS = "com.rustym.mobile.action.INSTALL_STATUS"
    private const val APK_NAME = "rustym-update.apk"
    private const val CHANNEL_ID = "rustym_update"
    private const val NOTIFY_ID = 7102
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    /** Intent extra that opens the progress message box when the notification is tapped. */
    const val EXTRA_SHOW_DIALOG = "com.rustym.mobile.extra.SHOW_UPDATE_DIALOG"

    /** Preferences + live status; both are Compose-observable. */
    var enabled by mutableStateOf(true)
        private set
    var busy by mutableStateOf(false)
        private set
    var status by mutableStateOf<String?>(null)
        private set
    /** True while the progress message box should be on screen. */
    var showDialog by mutableStateOf(false)
        private set

    /** Closes the progress message box; the update keeps running in the background. */
    fun hideDialog() {
        showDialog = false
    }

    /** Opens the progress message box again, for example from the status-bar notification. */
    fun openDialog() {
        if (status != null || busy) showDialog = true
    }

    /** How one install session ended. */
    private sealed interface InstallResult {
        data object Installed : InstallResult
        data object Cancelled : InstallResult
        /** The phone refused a quiet install before any dialog; retry with the dialog. */
        data object Refused : InstallResult
        data class Failed(val message: String) : InstallResult
    }

    /** Result of the download step. */
    private sealed interface Download {
        data class Ok(val file: File) : Download
        data class Failed(val reason: String) : Download
    }

    fun init(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Auto-update is on by default for new installs; a saved choice still wins.
        enabled = prefs.getBoolean(KEY, true)
        // The process was killed while an update was running (phone restart, low memory).
        if (prefs.getBoolean(KEY_BUSY, false)) {
            val fromVersion = prefs.getString(KEY_FROM_VERSION, null)
            val pkg = runCatching { appContext.packageManager.getPackageInfo(appContext.packageName, 0) }.getOrNull()
            val currentVersion = pkg?.versionName.orEmpty()
            val currentVc = pkg?.longVersionCode?.toInt() ?: -1
            val seenVc = prefs.getInt("whatsnew_seen_vc", -1)
            val leftover = prefs.getInt(KEY_SESSION, -1)
            if (leftover >= 0) {
                runCatching {
                    val installer = appContext.packageManager.packageInstaller
                    if (installer.mySessions.any { it.sessionId == leftover }) installer.abandonSession(leftover)
                }
            }
            runCatching { File(appContext.cacheDir, APK_NAME).delete() }
            prefs.edit().putBoolean(KEY_BUSY, false).remove(KEY_SESSION).remove(KEY_FROM_VERSION).apply()
            busy = false
            // If the app version changed since the update started, the install completed and the
            // process was replaced before the flag could be cleared - not an interruption.
            // The versionCode fallback covers updates started by older app versions that didn't
            // record KEY_FROM_VERSION.
            val versionChanged = !fromVersion.isNullOrBlank() && currentVersion.isNotBlank() && fromVersion != currentVersion
            val updatedSinceLastSeen = currentVc > 0 && seenVc >= 0 && currentVc > seenVc
            if (versionChanged || updatedSinceLastSeen) {
                status = null
                showDialog = false
            } else {
                status = "The last update was interrupted. Open \"Check for updates\" to try again."
                showDialog = true
            }
        }
    }

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
        if (!value) status = null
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

    /**
     * The full background flow: check for a newer release, download its APK and
     * install it. Returns a short user-facing result message.
     */
    suspend fun run(context: Context): String {
        if (busy) return "An update is already in progress…"
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val fromVersion = runCatching {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName.orEmpty()
        }.getOrNull().orEmpty()
        busy = true
        showDialog = true
        prefs.edit()
            .putBoolean(KEY_BUSY, true)
            .putString(KEY_FROM_VERSION, fromVersion)
            .apply()
        // Delete an APK left over from an earlier run (for example after a failed install).
        runCatching { File(appContext.cacheDir, APK_NAME).delete() }

        fun finish(message: String): String {
            setStatus(appContext, message)
            return message
        }

        try {
            val versionName = appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName.orEmpty()
            setStatus(appContext, "Checking for updates…")
            val latest = Updater.releases(1).firstOrNull()
            when {
                latest == null -> return finish("Couldn't reach GitHub - check your connection.")
                !Updater.isNewer(latest.tag, versionName) ->
                    return finish("No new release - you're on the latest version ($versionName).")
                latest.apkUrl.isBlank() ->
                    return finish("New version ${latest.tag} is out, but it has no APK attached yet.")
            }

            if (!appContext.packageManager.canRequestPackageInstalls()) {
                return finish("Allow \"Install unknown apps\" for Rustym in Android settings, then try again.")
            }

            setStatus(appContext, "Downloading Rustym ${latest.tag.removePrefix("v")}…")
            val download = downloadApk(appContext, latest.apkUrl, latest.apkSize, latest.apkSha256) { pct ->
                if (pct != null) setStatus(appContext, "Downloading… $pct%", progress = pct)
            }
            val apk = when (download) {
                is Download.Ok -> download.file
                is Download.Failed -> return finish(download.reason)
            }

            setStatus(appContext, "Preparing the install…")
            val result = runCatching { installWithBestFlow(appContext, apk) }.getOrElse { e ->
                InstallResult.Failed(e.message.orEmpty().ifBlank { "Android refused the install." })
            }
            return when (result) {
                InstallResult.Installed ->
                    finish("Installed - Rustym restarts with the new version.")
                InstallResult.Cancelled ->
                    finish("Update cancelled - nothing was changed.")
                InstallResult.Refused ->
                    finish("Install didn't finish - Android refused the install.")
                is InstallResult.Failed ->
                    finish("Install didn't finish - ${result.message}")
            }
        } finally {
            runCatching { File(appContext.cacheDir, APK_NAME).delete() }
            prefs.edit().putBoolean(KEY_BUSY, false).remove(KEY_SESSION).remove(KEY_FROM_VERSION).apply()
            busy = false
            // Final state of the status-bar notification: no longer ongoing, tap opens the box.
            notifyUpdate(appContext, status ?: "Update finished.", progress = null, ongoing = false)
        }
    }

    /** Updates the live status and refreshes the progress notification. */
    private fun setStatus(context: Context, text: String, progress: Int? = null) {
        status = text
        notifyUpdate(context, text, progress, ongoing = true)
    }

    /** Status-bar notification with the current step, download percent and a "Show" action. */
    private fun notifyUpdate(context: Context, text: String, progress: Int?, ongoing: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "App updates",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Auto-update progress"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
            val open = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_SHOW_DIALOG, true)
            }
            val pending = PendingIntent.getActivity(
                context,
                0,
                open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_update)
                .setContentTitle(if (ongoing) "Updating Rustym" else "Rustym update")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pending)
                .addAction(0, "Show", pending)
                .setOnlyAlertOnce(true)
                .setOngoing(ongoing)
                .setAutoCancel(!ongoing)
            if (ongoing) {
                if (progress != null) builder.setProgress(100, progress.coerceIn(0, 100), false)
                else builder.setProgress(0, 0, true)
            }
            NotificationManagerCompat.from(context).notify(NOTIFY_ID, builder.build())
        }
    }

    /** Downloads with up to 3 attempts, then checks the file size and SHA-256 digest. */
    private suspend fun downloadApk(
        context: Context,
        url: String,
        expectedSize: Long,
        expectedSha256: String,
        onProgress: (Int?) -> Unit,
    ): Download = withContext(Dispatchers.IO) {
        val out = File(context.cacheDir, APK_NAME)
        var lastReason = "Download failed - check your connection."
        for (attempt in 1..3) {
            if (attempt > 1) {
                setStatus(context, "Download failed - retrying ($attempt of 3)…")
                delay(1500L * (attempt - 1))
            }
            val outcome: Result<String?> = runCatching {
                out.delete()
                val c = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                }
                try {
                    if (c.responseCode !in 200..299) return@runCatching "Server said ${c.responseCode}."
                    val total = c.contentLengthLong.takeIf { it > 0 }
                    c.inputStream.use { input ->
                        out.outputStream().use { output ->
                            if (total == null) {
                                input.copyTo(output)
                            } else {
                                var copied = 0L
                                var lastPct = -1
                                val buf = ByteArray(64 * 1024)
                                while (true) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    output.write(buf, 0, n)
                                    copied += n
                                    val pct = ((copied * 100) / total).toInt()
                                    if (pct != lastPct) {
                                        lastPct = pct
                                        onProgress(pct)
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    c.disconnect()
                }
                when {
                    expectedSize > 0 && out.length() != expectedSize ->
                        "The downloaded file is not complete. Try again."
                    expectedSha256.isNotBlank() && sha256(out) != expectedSha256 ->
                        "The downloaded file failed the safety check. Try again."
                    else -> null
                }
            }
            val error = outcome.getOrElse { null }
            if (outcome.isSuccess && error == null) {
                onProgress(null)
                return@withContext Download.Ok(out)
            }
            runCatching { out.delete() }
            if (error != null) lastReason = error
        }
        onProgress(null)
        Download.Failed(lastReason)
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Installs [apk] over Rustym. On Android 12+ the quiet path is tried first
     * where it can work, and the normal system update dialog is used when the
     * phone refuses a quiet install (or always, on Xiaomi phones).
     */
    private suspend fun installWithBestFlow(context: Context, apk: File): InstallResult {
        val quietAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isXiaomi()
        if (quietAllowed) {
            val quiet = stageInstall(context, apk, requireUserAction = false)
            if (quiet !is InstallResult.Refused) return quiet
            setStatus(context, "Android refused the quiet install - opening the update dialog…")
        }
        val dialog = stageInstall(context, apk, requireUserAction = true)
        return if (dialog is InstallResult.Refused) {
            InstallResult.Failed("Android refused the install.")
        } else dialog
    }

    /** Called when Rustym comes back to the screen; moves past the confirm step if the user returned. */
    fun onAppForeground(context: Context) {
        if (busy && status?.startsWith("Waiting for you to confirm") == true) {
            setStatus(
                context.applicationContext,
                "Android is installing the update… If the update dialog is still open, confirm it there.",
            )
        }
    }

    /** Xiaomi's HyperOS aborts quiet self-updates with "Permission denied". */
    private fun isXiaomi(): Boolean {
        val maker = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        return "xiaomi" in maker || "redmi" in maker || "poco" in maker
    }

    /**
     * Streams the APK into a PackageInstaller session, commits it and waits for
     * Android's answer. [requireUserAction] asks Android for the confirm dialog
     * (needed on HyperOS and for the first update); without it, Android 12+ may
     * install the update quietly. Pending confirmations are opened at once.
     */
    private suspend fun stageInstall(context: Context, apk: File, requireUserAction: Boolean): InstallResult {
        val appContext = context.applicationContext
        val installer = appContext.packageManager.packageInstaller
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(appContext.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(
                    if (requireUserAction) PackageInstaller.SessionParams.USER_ACTION_REQUIRED
                    else PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED,
                )
            }
        }
        val sessionId = installer.createSession(params)
        // Saved so a restart can clean up a session left behind by a killed process.
        prefs.edit().putInt(KEY_SESSION, sessionId).apply()
        val outcome = CompletableDeferred<InstallResult>()
        var cardShown = false

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val extras = intent.extras ?: return
                val code = extras.getInt(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                val message = extras.getString(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty().trim()
                when (code) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        cardShown = true
                        @Suppress("DEPRECATION")
                        val confirm = extras.get(Intent.EXTRA_INTENT) as? Intent
                        setStatus(
                            appContext,
                            "Waiting for you to confirm in Android's update dialog. Play Protect may also ask to scan.",
                        )
                        val opened = confirm != null && runCatching {
                            confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            appContext.startActivity(confirm)
                        }.isSuccess
                        if (!opened) outcome.complete(InstallResult.Failed("couldn't open the install dialog."))
                    }
                    PackageInstaller.STATUS_SUCCESS -> {
                        // Clear the in-progress mark first: the update can kill this process now.
                        prefs.edit().putBoolean(KEY_BUSY, false).remove(KEY_SESSION).remove(KEY_FROM_VERSION).apply()
                        outcome.complete(InstallResult.Installed)
                    }
                    else -> {
                        val result = when {
                            // Refused before any dialog (for example HyperOS on a
                            // quiet update): the caller retries with the dialog.
                            !cardShown && code in setOf(
                                PackageInstaller.STATUS_FAILURE,
                                PackageInstaller.STATUS_FAILURE_ABORTED,
                                PackageInstaller.STATUS_FAILURE_BLOCKED,
                            ) -> InstallResult.Refused
                            // The dialog was shown and the user closed it.
                            cardShown && code == PackageInstaller.STATUS_FAILURE_ABORTED ->
                                InstallResult.Cancelled
                            else -> InstallResult.Failed(
                                message.ifBlank { "Android refused the install." },
                            )
                        }
                        outcome.complete(result)
                    }
                }
            }
        }

        val filter = IntentFilter(ACTION_INSTALL_STATUS)
        try {
            // Register before commit so the install status broadcast cannot arrive first.
            if (Build.VERSION.SDK_INT >= 33) {
                appContext.registerReceiver(receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(receiver, filter)
            }

            setStatus(appContext, "Preparing the install…")
            withContext(Dispatchers.IO) {
                installer.openSession(sessionId).use { session ->
                    session.openWrite("rustym_apk", 0, apk.length()).use { out ->
                        apk.inputStream().use { it.copyTo(out) }
                        session.fsync(out)
                    }
                    val statusIntent = Intent(ACTION_INSTALL_STATUS).setPackage(appContext.packageName)
                    val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                        (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                    session.commit(PendingIntent.getBroadcast(appContext, sessionId, statusIntent, flags).intentSender)
                }
            }

            // The UI may leave the screen while the dialog is open; keep waiting for the answer.
            val result = withContext(NonCancellable) { outcome.await() }
            if (result !is InstallResult.Installed) runCatching { installer.abandonSession(sessionId) }
            return result
        } catch (e: Throwable) {
            runCatching { installer.abandonSession(sessionId) }
            throw e
        } finally {
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }
}
