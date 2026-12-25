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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File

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
    private const val ACTION_INSTALL_STATUS = "com.rustym.mobile.action.INSTALL_STATUS"

    /** Preferences + live status; both are Compose-observable. */
    var enabled by mutableStateOf(false)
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

    /** How one install session ended. */
    private sealed interface InstallResult {
        data object Installed : InstallResult
        data object Cancelled : InstallResult
        /** The phone refused a quiet install before any dialog; retry with the dialog. */
        data object Refused : InstallResult
        data class Failed(val message: String) : InstallResult
    }

    fun init(context: Context) {
        enabled = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
        if (!value) status = null
    }

    /**
     * The full background flow: check for a newer release, download its APK and
     * install it. Returns a short user-facing result message.
     */
    suspend fun run(context: Context): String {
        if (busy) return "An update is already in progress…"
        busy = true
        showDialog = true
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
                if (pct != null) status = "Downloading… $pct%"
            } ?: return "Download failed - check your connection.".also { status = it }

            status = "Preparing the install…"
            val result = runCatching { installWithBestFlow(context, apk) }.getOrElse { e ->
                InstallResult.Failed(e.message.orEmpty().ifBlank { "Android refused the install." })
            }
            return when (result) {
                InstallResult.Installed ->
                    "Installed - Rustym restarts with the new version.".also { status = it }
                InstallResult.Cancelled -> {
                    apk.delete()
                    "Update cancelled - nothing was changed.".also { status = it }
                }
                InstallResult.Refused -> {
                    apk.delete()
                    "Install didn't finish - Android refused the install.".also { status = it }
                }
                is InstallResult.Failed -> {
                    apk.delete()
                    "Install didn't finish - ${result.message}".also { status = it }
                }
            }
        } finally {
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
     * Installs [apk] over Rustym. On Android 12+ the quiet path is tried first
     * where it can work, and the normal system update dialog is used when the
     * phone refuses a quiet install (or always, on Xiaomi phones).
     */
    private suspend fun installWithBestFlow(context: Context, apk: File): InstallResult {
        val quietAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isXiaomi()
        if (quietAllowed) {
            val quiet = stageInstall(context, apk, requireUserAction = false)
            if (quiet !is InstallResult.Refused) return quiet
            status = "Android refused the quiet install - opening the update dialog…"
        }
        val dialog = stageInstall(context, apk, requireUserAction = true)
        return if (dialog is InstallResult.Refused) {
            InstallResult.Failed("Android refused the install.")
        } else dialog
    }

    /** Called when Rustym comes back to the screen; moves past the confirm step if the user returned. */
    fun onAppForeground() {
        if (busy && status?.startsWith("Waiting for you to confirm") == true) {
            status = "Android is installing the update… If the update dialog is still open, confirm it there."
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
                        status = "Waiting for you to confirm in Android's update dialog. Play Protect may also ask to scan."
                        val opened = confirm != null && runCatching {
                            confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            appContext.startActivity(confirm)
                        }.isSuccess
                        if (!opened) outcome.complete(InstallResult.Failed("couldn't open the install dialog."))
                    }
                    PackageInstaller.STATUS_SUCCESS -> outcome.complete(InstallResult.Installed)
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

            status = "Preparing the install…"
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
