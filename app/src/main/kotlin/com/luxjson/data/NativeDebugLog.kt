package com.luxjson.data

import android.content.Context
import android.os.Process
import com.luxjson.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.system.exitProcess

data class NativeDebugEvent(
    val timestamp: Long,
    val level: String,
    val source: String,
    val message: String
)

object NativeDebugLog {
    private const val MAX_EVENTS = 150
    private val lock = Any()
    private var installed = false
    private var logFile: File? = null
    private val _events = MutableStateFlow<List<NativeDebugEvent>>(emptyList())
    val events = _events.asStateFlow()

    /** Install before the first Activity so uncaught startup crashes are retained. */
    fun install(context: Context) {
        synchronized(lock) {
            if (installed) return
            logFile = File(context.applicationContext.filesDir, "native-debug-events.jsonl")
            loadLocked()
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                record("FATAL", "uncaught:${thread.name}", error.stackTraceToString())
                if (previous != null) previous.uncaughtException(thread, error)
                else {
                    Process.killProcess(Process.myPid())
                    exitProcess(10)
                }
            }
            installed = true
            record("INFO", "startup", "Application process created.")
        }
    }

    fun record(level: String, source: String, message: String) {
        if (!BuildConfig.DEBUG) return
        val event = NativeDebugEvent(
            timestamp = System.currentTimeMillis(),
            level = level.uppercase().take(10),
            source = source.take(80),
            message = redact(message).take(1200)
        )
        synchronized(lock) {
            _events.value = (_events.value + event).takeLast(MAX_EVENTS)
            persistLocked()
        }
    }

    fun clear() {
        synchronized(lock) {
            _events.value = emptyList()
            runCatching { logFile?.delete() }
        }
    }

    fun export(): String {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault())
        return events.value.joinToString(separator = "\n") { entry ->
            val time = formatter.format(Instant.ofEpochMilli(entry.timestamp))
            "[$time] [${entry.level}] [${entry.source}] ${entry.message}"
        }
    }

    private fun loadLocked() {
        val loaded = runCatching {
            logFile?.takeIf { it.isFile }?.readLines()?.takeLast(MAX_EVENTS)
                ?.mapNotNull { line ->
                    runCatching {
                        val item = JSONObject(line)
                        NativeDebugEvent(
                            timestamp = item.optLong("timestamp"),
                            level = item.optString("level", "INFO"),
                            source = item.optString("source", "startup"),
                            message = redact(item.optString("message")).take(1200)
                        )
                    }.getOrNull()
                }.orEmpty()
        }.getOrDefault(emptyList())
        _events.value = loaded
    }

    private fun persistLocked() {
        runCatching {
            val file = logFile ?: return
            file.writeText(_events.value.joinToString("\n") { event ->
                JSONObject()
                    .put("timestamp", event.timestamp)
                    .put("level", event.level)
                    .put("source", event.source)
                    .put("message", event.message)
                    .toString()
            })
        }
    }

    private fun redact(value: String): String = value
        .replace(Regex("(?i)Bearer\\s+[A-Za-z0-9._~+/-]+=*"), "Bearer [REDACTED]")
        .replace(Regex("(?im)(authorization\\s*[:=]\\s*)[^\\r\\n]+")) { match ->
            "${match.groupValues[1]}[REDACTED]"
        }
        .replace(
            Regex("(?i)(token|api[_-]?key|password|secret)(\\s*[:=]\\s*)[^\\s,;]+")
        ) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTED]"
        }
}
