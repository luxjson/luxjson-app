package com.luxjson.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class NativeDebugEvent(
    val timestamp: Long,
    val level: String,
    val source: String,
    val message: String
)

object NativeDebugLog {
    private const val MAX_EVENTS = 150
    private val lock = Any()
    private val _events = MutableStateFlow<List<NativeDebugEvent>>(emptyList())
    val events = _events.asStateFlow()

    fun record(level: String, source: String, message: String) {
        val clean = redact(message).take(1200)
        synchronized(lock) {
            _events.value = (_events.value + NativeDebugEvent(
                timestamp = System.currentTimeMillis(),
                level = level.uppercase().take(10),
                source = source.take(80),
                message = clean
            )).takeLast(MAX_EVENTS)
        }
    }

    fun clear() {
        synchronized(lock) { _events.value = emptyList() }
    }

    fun export(): String {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault())
        return events.value.joinToString(separator = "\n") { entry ->
            val time = formatter.format(Instant.ofEpochMilli(entry.timestamp))
            "[$time] [${entry.level}] [${entry.source}] ${entry.message}"
        }
    }

    private fun redact(value: String): String = value
        .replace(Regex("(?i)Bearer\\s+[A-Za-z0-9._~+/-]+=*"), "Bearer [REDACTED]")
        .replace(
            Regex("(?i)(token|api[_-]?key|password|secret)(\\s*[:=]\\s*)[^\\s,;]+")
        ) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTED]"
        }
}
