package com.rustym.mobile

import android.app.Application
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Saves every uncaught crash to a readable file before the process dies.
 * The file stays in app-private storage, so other apps cannot read it.
 */
object CrashReporter {
    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { save(app, describe(thread, error)) }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun describe(thread: Thread, error: Throwable): String = buildString {
        appendLine("Rustym crash report")
        appendLine("time:   ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
        appendLine("thread: ${thread.name}")
        appendLine("device: ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.SDK_INT}")
        appendLine()
        appendLine(stack(error))
    }

    private fun stack(error: Throwable): String {
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }

    /** The last saved crash report, or null when nothing was saved. */
    fun latest(context: android.content.Context): String? = runCatching {
        crashFile(context).takeIf { it.isFile }?.readText()
    }.getOrNull()

    /** Removes the saved crash report after the user shares it. */
    fun clear(context: android.content.Context) {
        runCatching { crashFile(context).delete() }
    }

    private fun crashFile(context: android.content.Context): File =
        File(File(context.getExternalFilesDir(null) ?: context.filesDir, "crash"), "last-crash.txt")

    private fun save(app: Application, text: String) {
        val name = "rustym-crash-${System.currentTimeMillis()}.txt"
        // App-private folder: no public Downloads copy, so no other app can read the stack trace.
        runCatching {
            val dir = File(app.getExternalFilesDir(null) ?: app.filesDir, "crash").apply { mkdirs() }
            File(dir, name).writeText(text)
            File(dir, "last-crash.txt").writeText(text)
        }
    }
}
