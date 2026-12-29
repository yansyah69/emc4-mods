package id.yans.emc4backup.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LogEntry(
    val timestamp: Long,
    val level: String,
    val action: String,
    val packageName: String = "",
    val label: String = "",
    val message: String
) {
    fun formattedTime(): String =
        SimpleDateFormat("dd MMM HH:mm:ss", Locale("id", "ID")).format(Date(timestamp))
}

object AppLog {
    private const val MAX_ENTRIES = 1500
    private const val FILE_NAME = "emc4_backup_log.jsonl"

    private val lock = Any()
    private var logFile: File? = null
    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    fun init(context: Context) {
        synchronized(lock) {
            if (logFile != null) return
            val file = File(context.filesDir, FILE_NAME)
            logFile = file
            _entries.value = readFile(file)
        }
        info("app", message = "EMC4 Backup siap. Log dimulai.")
    }

    fun info(action: String, packageName: String = "", label: String = "", message: String) {
        append("INFO", action, packageName, label, message)
    }

    fun warn(action: String, packageName: String = "", label: String = "", message: String) {
        append("WARN", action, packageName, label, message)
    }

    fun error(action: String, packageName: String = "", label: String = "", message: String) {
        append("ERROR", action, packageName, label, message)
    }

    fun crash(throwable: Throwable) {
        val stack = throwable.stackTraceToString().lineSequence().take(18).joinToString("\n")
        append(
            level = "CRASH",
            action = "crash",
            packageName = "",
            label = "",
            message = "${throwable.javaClass.simpleName}: ${throwable.message.orEmpty()}\n$stack"
        )
    }

    fun clear() {
        synchronized(lock) {
            logFile?.writeText("")
            _entries.value = emptyList()
        }
        info("log", message = "Log dikosongkan.")
    }

    fun exportText(): String {
        val snapshot = _entries.value
        if (snapshot.isEmpty()) return "Belum ada log."
        return snapshot.joinToString("\n") { entry ->
            buildString {
                append(entry.formattedTime())
                append(" [")
                append(entry.level)
                append("] ")
                append(entry.action)
                if (entry.label.isNotBlank() || entry.packageName.isNotBlank()) {
                    append(" · ")
                    append(entry.label.ifBlank { entry.packageName })
                    if (entry.packageName.isNotBlank() && entry.label.isNotBlank()) {
                        append(" (")
                        append(entry.packageName)
                        append(")")
                    }
                }
                append(" — ")
                append(entry.message.replace('\n', ' '))
            }
        }
    }

    private fun append(
        level: String,
        action: String,
        packageName: String,
        label: String,
        message: String
    ) {
        val entry = LogEntry(
            timestamp = System.currentTimeMillis(),
            level = level,
            action = action,
            packageName = packageName,
            label = label,
            message = message.trim().ifBlank { "-" }
        )
        synchronized(lock) {
            val next = (_entries.value + entry).takeLast(MAX_ENTRIES)
            _entries.value = next
            val file = logFile ?: return
            try {
                file.appendText(entry.toJson().toString() + "\n")
                if (next.size >= MAX_ENTRIES && file.length() > 512_000) {
                    file.writeText(next.joinToString("\n") { it.toJson().toString() } + "\n")
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun readFile(file: File): List<LogEntry> {
        if (!file.exists()) return emptyList()
        return try {
            file.readLines()
                .mapNotNull { line -> parse(line) }
                .takeLast(MAX_ENTRIES)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parse(line: String): LogEntry? {
        if (line.isBlank()) return null
        return try {
            val obj = JSONObject(line)
            LogEntry(
                timestamp = obj.optLong("ts", 0L),
                level = obj.optString("level", "INFO"),
                action = obj.optString("action"),
                packageName = obj.optString("pkg"),
                label = obj.optString("label"),
                message = obj.optString("message")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun LogEntry.toJson(): JSONObject =
        JSONObject()
            .put("ts", timestamp)
            .put("level", level)
            .put("action", action)
            .put("pkg", packageName)
            .put("label", label)
            .put("message", message)
}
