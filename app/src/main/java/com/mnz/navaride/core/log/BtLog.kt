package com.mnz.navaride.core.log

import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Thread-safe bounded ring buffer for in-app diagnostics and Bluetooth/Audio event logs,
 * backed by optional file persistence so logs survive across app restarts and can be viewed
 * or copied directly from the Settings -> App Logs screen on a car head unit without ADB.
 */
class AppLogBuffer(
    private val maxEntries: Int = 500,
    private var logFile: File? = null
) {
    private val lock = Any()
    private val buffer = ArrayDeque<String>(maxEntries)
    private val _entries = MutableStateFlow<List<String>>(emptyList())
    val entries: StateFlow<List<String>> = _entries.asStateFlow()

    init {
        logFile?.let { loadFromFile(it) }
    }

    fun attachFile(file: File) {
        synchronized(lock) {
            if (logFile?.absolutePath == file.absolutePath) return
            logFile = file
            loadFromFile(file)
        }
    }

    private fun loadFromFile(file: File) {
        runCatching {
            if (file.exists()) {
                val lines = file.readLines().takeLast(maxEntries)
                buffer.clear()
                buffer.addAll(lines)
                _entries.value = buffer.toList()
            }
        }
    }

    fun append(tag: String, level: String, message: String) {
        val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val formatted = "[$timestamp] [$level/$tag] $message"
        synchronized(lock) {
            if (buffer.size >= maxEntries) {
                buffer.removeFirst()
            }
            buffer.addLast(formatted)
            val snapshot = buffer.toList()
            _entries.value = snapshot
            logFile?.let { file ->
                runCatching {
                    file.parentFile?.mkdirs()
                    file.writeText(snapshot.joinToString("\n") + "\n")
                }
            }
        }
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            _entries.value = emptyList()
            logFile?.let { file ->
                runCatching {
                    if (file.exists()) file.writeText("")
                }
            }
        }
    }

    fun formatAll(header: String = ""): String {
        val list = _entries.value
        return buildString {
            if (header.isNotBlank()) {
                appendLine(header.trim())
                appendLine("----------------------------------------")
            }
            if (list.isEmpty()) {
                append("(No logs recorded)")
            } else {
                append(list.joinToString("\n"))
            }
        }
    }
}

object BtLog {
    private const val TAG = "NavaBT"
    private const val AUDIO_TAG = "NavaAudio"
    private const val POWER_TAG = "NavaPower"
    private const val PERF_TAG = "NavaPerf"

    val buffer = AppLogBuffer(maxEntries = 500)

    fun attachFile(file: File) {
        buffer.attachFile(file)
    }

    fun i(message: String) {
        runCatching { Log.i(TAG, message) }
        buffer.append(TAG, "I", message)
    }

    fun w(message: String) {
        runCatching { Log.w(TAG, message) }
        buffer.append(TAG, "W", message)
    }

    fun e(message: String, throwable: Throwable? = null) {
        val detail = if (throwable != null) {
            "$message (${throwable.javaClass.simpleName}: ${throwable.message})"
        } else {
            message
        }
        runCatching { Log.e(TAG, detail, throwable) }
        buffer.append(TAG, "E", detail)
    }

    fun audio(message: String) {
        runCatching { Log.i(AUDIO_TAG, message) }
        buffer.append(AUDIO_TAG, "I", message)
    }

    fun power(message: String) {
        runCatching { Log.i(POWER_TAG, message) }
        buffer.append(POWER_TAG, "I", message)
    }

    fun perf(message: String) {
        runCatching { Log.i(PERF_TAG, message) }
        buffer.append(PERF_TAG, "I", message)
    }

    fun perf(tag: String, durationMs: Long, detail: String = "") {
        val msg = if (detail.isBlank()) "$tag=${durationMs}ms" else "$tag=${durationMs}ms ($detail)"
        perf(msg)
    }
}
