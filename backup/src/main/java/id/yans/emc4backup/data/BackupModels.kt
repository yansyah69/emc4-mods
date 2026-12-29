package id.yans.emc4backup.data

enum class SpeedMode(val id: String, val label: String, val summary: String) {
    KILAT("kilat", "Kilat", "Arsip tar tanpa kompresi, kecepatan maksimum"),
    TURBO("turbo", "Turbo", "Kompresi cepat zstd/lz4/gzip, ukuran lebih kecil")
}

data class BackupFlags(
    val includeApk: Boolean = true,
    val includeCache: Boolean = false,
    val includeObb: Boolean = true,
    val includeExternal: Boolean = true,
    val includeMedia: Boolean = true,
    val includeSystemApps: Boolean = false
) {
    fun toEngineFlags(): String {
        val parts = mutableListOf<String>()
        if (includeApk) parts += "apk"
        if (includeCache) parts += "cache"
        if (includeObb) parts += "obb"
        if (includeExternal) parts += "ext"
        if (includeMedia) parts += "media"
        return parts.joinToString(",")
    }
}

data class BackupSettings(
    val backupRoot: String = BackupEngine.DEFAULT_BACKUP_ROOT,
    val speedMode: SpeedMode = SpeedMode.KILAT,
    val flags: BackupFlags = BackupFlags()
)

data class InstalledApp(
    val packageName: String,
    val label: String,
    val systemApp: Boolean,
    val versionName: String
)

data class ProbeStatus(
    val root: Boolean = false,
    val uid: String = "",
    val abi: String = "",
    val tarReady: Boolean = false,
    val compressor: String = "",
    val engine: String = "",
    val arm64: Boolean = false,
    val message: String = "Memeriksa root..."
)

data class ArchiveApp(
    val packageName: String,
    val label: String = "",
    val bytes: Long,
    val createdAt: Long,
    val flags: String,
    val compressor: String
)

data class BackupArchive(
    val id: String,
    val path: String,
    val createdAt: Long,
    val appCount: Int,
    val bytes: Long,
    val apps: List<ArchiveApp>,
    val flags: String = ""
)

data class JobProgress(
    val running: Boolean = false,
    val title: String = "",
    val packageName: String = "",
    val packageLabel: String = "",
    val stage: String = "",
    val current: Int = 0,
    val total: Int = 0,
    val percent: Float = 0f,
    val log: List<String> = emptyList(),
    val finished: Boolean = false,
    val successCount: Int = 0,
    val failCount: Int = 0,
    val error: String? = null,
    val action: String = ""
) {
    fun safePercent(): Float {
        val value = percent
        return if (value.isNaN() || value.isInfinite()) 0f else value.coerceIn(0f, 1f)
    }

    fun displayName(): String = packageLabel.ifBlank { packageName }
}
