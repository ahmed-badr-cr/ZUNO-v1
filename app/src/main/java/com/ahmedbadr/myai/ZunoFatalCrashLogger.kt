package com.ahmedbadr.myai

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.MediaStore
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.IdentityHashMap
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private val installed = AtomicBoolean(false)
private val handlingCrash = AtomicBoolean(false)

fun installZunoFatalCrashLogging(context: Context) {
    if (!installed.compareAndSet(false, true)) return
    val appContext = context.applicationContext ?: context
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        try {
            if (handlingCrash.compareAndSet(false, true)) {
                runCatching {
                    val report = formatFatalCrashReport(
                        threadName = thread.name,
                        isMainThread = thread.name == "main",
                        throwable = throwable,
                        timestampUtc = currentUtcTimestamp(),
                        appVersion = appVersionSummary(appContext),
                        deviceSummary = deviceSummary(),
                        logcatTail = captureLogcatTail()
                    )
                    runCatching { persistCrashReport(appContext, report) }
                }
            }
        } catch (_: Throwable) {
            // Crash diagnostics must never replace the original failure.
        } finally {
            runCatching { previousHandler?.uncaughtException(thread, throwable) }
        }
    }
}

internal fun redactCrashReportSecrets(input: String): String {
    var output = input
    output = Regex("AIza[0-9A-Za-z_\\-]+").replace(output) {
        if (it.value.length >= 20) "[REDACTED_KEY]" else it.value
    }
    output = Regex("sk-[0-9A-Za-z_\\-]+").replace(output) {
        if (it.value.length >= 16) "[REDACTED_KEY]" else it.value
    }
    output = Regex("(?i)(Bearer\\s+)[^\\s\\x22'&,;]+").replace(output, "$1[REDACTED]")
    output = Regex("(?i)((?:api[_-]?key|x-goog-api-key|authorization)[\\s:=]+)[^\\s\\x22'&,;]+")
        .replace(output, "$1[REDACTED]")
    output = Regex("(?i)([?&](?:key|api_key)=)[^&\\s\\x22']+").replace(output, "$1[REDACTED]")
    return output
}

internal fun formatFatalCrashReport(
    threadName: String,
    isMainThread: Boolean,
    throwable: Throwable,
    timestampUtc: String,
    appVersion: String,
    deviceSummary: String,
    logcatTail: String?
): String {
    val report = StringBuilder()
    report.appendLine("Timestamp (UTC): $timestampUtc")
    report.appendLine("App Version: $appVersion")
    report.appendLine("Device/SDK/ABI: $deviceSummary")
    report.appendLine("Thread: $threadName (MainThread=$isMainThread)")
    report.appendLine()
    val seen = IdentityHashMap<Throwable, Boolean>()
    var current: Throwable? = throwable
    var level = 0
    while (current != null && level < 8 && seen.put(current, true) == null) {
        report.appendLine("Throwable[$level]: ${current.javaClass.name}")
        report.appendLine("Message[$level]: ${current.message ?: "(null)"}")
        report.appendLine("LocalizedMessage[$level]: ${current.localizedMessage ?: "(null)"}")
        current.suppressed.forEachIndexed { index, suppressed ->
            report.appendLine("Suppressed[$level.$index]: ${suppressed.javaClass.name}: ${suppressed.message ?: "(null)"}")
        }
        report.appendLine()
        current = current.cause
        level++
    }
    val stackTrace = StringWriter().also { writer ->
        PrintWriter(writer).use { throwable.printStackTrace(it) }
    }.toString()
    report.appendLine("--- STACK TRACE ---")
    report.append(stackTrace)
    if (!logcatTail.isNullOrBlank()) {
        report.appendLine()
        report.appendLine("--- LOGCAT TAIL ---")
        report.append(logcatTail)
    }
    return redactCrashReportSecrets(report.toString())
}

private fun currentUtcTimestamp(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())

private fun appVersionSummary(context: Context): String = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        info.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        info.versionCode.toLong()
    }
    "${info.versionName ?: "(unknown)"} ($code)"
}.getOrDefault("(unavailable)")

private fun deviceSummary(): String = runCatching {
    "${Build.MANUFACTURER} ${Build.MODEL}; Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}); ABI ${Build.SUPPORTED_ABIS.joinToString(",")}"
}.getOrDefault("(unavailable)")

internal fun filterLogcatLinesForPid(rawOutput: String, pid: Int): String =
    rawOutput.lineSequence()
        .filter { line ->
            val tokens = line.trim().split(Regex("\\s+"))
            tokens.size >= 4 && tokens[2] == pid.toString()
        }
        .joinToString("\n")
        .trim()

private fun captureLogcatTail(): String? = runCatching {
    val pid = Process.myPid()
    val command = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        listOf("logcat", "-d", "-v", "threadtime", "--pid=$pid", "-t", "200")
    } else {
        listOf("logcat", "-d", "-v", "threadtime", "-t", "400")
    }
    val process = ProcessBuilder(command)
        .redirectErrorStream(true)
        .start()
    val executor = Executors.newSingleThreadExecutor()
    try {
        val future = executor.submit<String> {
            val output = StringBuilder()
            process.inputStream.bufferedReader().use { reader ->
                val buffer = CharArray(4096)
                while (output.length < 65_536) {
                    val count = reader.read(buffer, 0, minOf(buffer.size, 65_536 - output.length))
                    if (count < 0) break
                    output.append(buffer, 0, count)
                }
            }
            output.toString()
        }
        val raw = future.get(2, TimeUnit.SECONDS).take(65_536)
        filterLogcatLinesForPid(raw, pid).takeIf { it.isNotBlank() }
    } finally {
        process.destroy()
        executor.shutdownNow()
    }
}.getOrNull()

internal fun persistCrashReport(context: Context, report: String) {
    runCatching {
        File(context.filesDir, "zuno-last-crash.txt").writeText(report, Charsets.UTF_8)
    }
    runCatching {
        context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)?.let { documents ->
            val directory = File(documents, "ZUNO")
            directory.mkdirs()
            File(directory, "zuno-last-crash.txt").writeText(report, Charsets.UTF_8)
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            val resolver = context.contentResolver
            val collection: Uri = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/ZUNO/"
            val projection = arrayOf(MediaStore.Downloads._ID)
            val selection = "${MediaStore.Downloads.DISPLAY_NAME} = ? AND (${MediaStore.Downloads.RELATIVE_PATH} = ? OR ${MediaStore.Downloads.RELATIVE_PATH} = ?)"
            val args = arrayOf("zuno-last-crash.txt", relativePath, "Download/ZUNO")
            var existingUri: Uri? = null
            resolver.query(collection, projection, selection, args, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID))
                    existingUri = Uri.withAppendedPath(collection, id.toString())
                }
            }
            val bytes = report.toByteArray(Charsets.UTF_8)
            var overwritten = false
            existingUri?.let { uri ->
                overwritten = runCatching {
                    resolver.openOutputStream(uri, "wt")?.use { stream ->
                        stream.write(bytes)
                        stream.flush()
                    } ?: error("Unable to open existing crash report")
                    true
                }.getOrDefault(false)
                if (!overwritten) runCatching { resolver.delete(uri, null, null) }
            }
            if (!overwritten) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, "zuno-last-crash.txt")
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                }
                val uri = resolver.insert(collection, values) ?: error("Unable to create crash report")
                resolver.openOutputStream(uri, "wt")?.use { stream ->
                    stream.write(bytes)
                    stream.flush()
                } ?: error("Unable to write crash report")
            }
        }
    }
}
