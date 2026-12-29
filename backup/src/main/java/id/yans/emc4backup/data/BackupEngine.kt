package id.yans.emc4backup.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupEngine {
    const val DEFAULT_BACKUP_ROOT = "/data/media/0/EMC4Backup"
    private const val ENGINE_PATH = "/data/local/tmp/emc4backup.sh"

    private val _progress = MutableStateFlow(JobProgress())
    val progress: StateFlow<JobProgress> = _progress.asStateFlow()

    fun isSafePackage(pkg: String): Boolean {
        if (pkg.isBlank() || pkg == "id.yans.emc4backup") return false
        return pkg.matches(Regex("^[A-Za-z0-9._]+$")) && !pkg.contains("..")
    }

    fun isSafeBackupRoot(path: String): Boolean {
        if (!path.startsWith("/")) return false
        if (path.contains("..") || path.contains(" ") || path.contains("'") || path.contains(";")) return false
        return path.startsWith("/data/media/") ||
            path.startsWith("/sdcard/") ||
            path.startsWith("/storage/emulated/") ||
            path.startsWith("/data/adb/")
    }

    fun isSafeArchivePath(path: String): Boolean {
        if (!isSafeBackupRoot(path)) return false
        return path.contains("/EMC4Backup/")
    }

    fun appLabel(context: Context, packageName: String): String {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= 33) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(info)?.toString()?.ifBlank { packageName } ?: packageName
        } catch (_: Exception) {
            packageName
        }
    }

    suspend fun ensureEngine(context: Context): Boolean = withContext(Dispatchers.IO) {
        val bytes = context.assets.open("emc4backup.sh").use { it.readBytes() }
        RootShell.installEngine(bytes, ENGINE_PATH)
    }

    suspend fun probe(context: Context): ProbeStatus = withContext(Dispatchers.IO) {
        if (!RootShell.isRootAvailable()) {
            return@withContext ProbeStatus(
                root = false,
                message = "Root belum tersedia. Izinkan Magisk / KernelSU."
            )
        }
        if (!ensureEngine(context)) {
            return@withContext ProbeStatus(
                root = true,
                message = "Gagal memasang engine backup."
            )
        }
        val res = RootShell.exec("sh ${RootShell.shellQuote(ENGINE_PATH)} probe", timeoutMs = 6000L)
        val line = res.stdout.lineSequence().firstOrNull { it.startsWith("PROBE ") }.orEmpty()
        val map = parseKv(line.removePrefix("PROBE ").trim())
        val abi = map["abi"].orEmpty().ifBlank { Build.SUPPORTED_ABIS.firstOrNull().orEmpty() }
        val arm64 = abi.contains("aarch64") || abi.contains("arm64") ||
            Build.SUPPORTED_ABIS.any { it.contains("arm64") }
        ProbeStatus(
            root = true,
            uid = map["uid"].orEmpty(),
            abi = abi,
            tarReady = map["tar"] == "1",
            compressor = map["compressor"].orEmpty(),
            engine = map["engine"].orEmpty(),
            arm64 = arm64,
            message = when {
                !arm64 -> "Perangkat ini bukan ARM64."
                map["tar"] != "1" -> "Perintah tar tidak ditemukan."
                else -> "Root ARM64 siap. Engine ${map["engine"].orEmpty()}"
            }
        )
    }

    suspend fun listArchives(root: String): List<BackupArchive> = withContext(Dispatchers.IO) {
        if (!isSafeBackupRoot(root)) return@withContext emptyList()
        val listing = RootShell.exec(
            "if [ -d ${RootShell.shellQuote(root)} ]; then ls -1 ${RootShell.shellQuote(root)}; fi",
            timeoutMs = 8000L
        )
        if (!listing.isSuccess) return@withContext emptyList()
        val archives = mutableListOf<BackupArchive>()
        listing.stdout.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith(".") }
            .forEach { name ->
                readArchive("$root/$name")?.let(archives::add)
            }
        archives.sortedByDescending { it.createdAt }
    }

    suspend fun runBackup(
        context: Context,
        packages: List<String>,
        settings: BackupSettings
    ) = withContext(Dispatchers.IO) {
        try {
            runBackupInternal(context, packages, settings)
        } catch (e: Exception) {
            AppLog.crash(e)
            failJob("backup", "Backup terhenti: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    suspend fun runRestore(
        context: Context,
        archivePath: String,
        packages: List<String>,
        settings: BackupSettings
    ) = withContext(Dispatchers.IO) {
        try {
            runRestoreInternal(context, archivePath, packages, settings)
        } catch (e: Exception) {
            AppLog.crash(e)
            failJob("restore", "Restore terhenti: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    suspend fun deleteArchive(context: Context, archive: BackupArchive): Boolean = withContext(Dispatchers.IO) {
        if (!isSafeArchivePath(archive.path) && !archive.path.contains("/EMC4Backup/")) {
            AppLog.warn("delete", message = "Path arsip ditolak: ${archive.path}")
            return@withContext false
        }
        if (!ensureEngine(context)) return@withContext false
        val res = RootShell.exec(
            "sh ${RootShell.shellQuote(ENGINE_PATH)} delete ${RootShell.shellQuote(archive.path)}",
            timeoutMs = 20000L
        )
        val ok = res.isSuccess && res.stdout.contains("OK delete")
        if (ok) {
            AppLog.info("delete", message = "Arsip ${archive.id} dihapus.")
        } else {
            AppLog.error("delete", message = "Gagal menghapus ${archive.id}: ${res.stderr.ifBlank { res.stdout }}")
        }
        ok
    }

    fun resetProgress() {
        _progress.value = JobProgress()
    }

    fun failStart(action: String, message: String) {
        failJob(action, message)
    }

    private suspend fun runBackupInternal(
        context: Context,
        packages: List<String>,
        settings: BackupSettings
    ) {
        val safePkgs = packages.filter(::isSafePackage).distinct()
        if (safePkgs.isEmpty()) {
            failJob("backup", "Tidak ada aplikasi valid.")
            return
        }
        if (!isSafeBackupRoot(settings.backupRoot)) {
            failJob("backup", "Lokasi cadangan tidak valid.")
            return
        }
        if (!ensureEngine(context)) {
            failJob("backup", "Engine backup gagal dipasang.")
            return
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val archiveId = "backup_$stamp"
        val archivePath = "${settings.backupRoot}/$archiveId"
        RootShell.exec("mkdir -p ${RootShell.shellQuote(archivePath)}", timeoutMs = 5000L)

        var success = 0
        var fail = 0
        val logs = mutableListOf<String>()
        val appsJson = JSONArray()
        AppLog.info("backup", message = "Mulai backup ${safePkgs.size} aplikasi ke $archiveId")
        publish(
            running = true,
            action = "backup",
            title = "Mencadangkan ${safePkgs.size} aplikasi",
            total = safePkgs.size,
            log = logs
        )

        safePkgs.forEachIndexed { index, pkg ->
            val label = appLabel(context, pkg)
            publish(
                running = true,
                action = "backup",
                title = "Mencadangkan ${safePkgs.size} aplikasi",
                packageName = pkg,
                packageLabel = label,
                stage = "mulai",
                current = index + 1,
                total = safePkgs.size,
                percent = index.toFloat() / safePkgs.size.toFloat(),
                log = logs
            )
            AppLog.info("backup", pkg, label, "Mulai ${index + 1}/${safePkgs.size}")
            val cmd = "sh ${RootShell.shellQuote(ENGINE_PATH)} backup " +
                "${RootShell.shellQuote(pkg)} ${RootShell.shellQuote(archivePath)} " +
                "${RootShell.shellQuote(settings.speedMode.id)} " +
                "${RootShell.shellQuote(settings.flags.toEngineFlags())}"
            var ok = false
            var bytes = 0L
            val result = RootShell.stream(cmd, timeoutMs = 30 * 60 * 1000L) { line ->
                parseProgress(line, index, safePkgs.size, label)
                if (line.startsWith("OK $pkg")) {
                    ok = true
                    bytes = line.substringAfterLast(' ').toLongOrNull() ?: 0L
                }
                if (line.startsWith("FAIL ")) {
                    synchronized(logs) { logs += line }
                    AppLog.error("backup", pkg, label, line)
                }
            }
            if (ok && result.exitCode == 0) {
                success++
                val line = "OK $label"
                synchronized(logs) { logs += line }
                AppLog.info("backup", pkg, label, "Selesai · $bytes byte")
                appsJson.put(
                    JSONObject()
                        .put("package", pkg)
                        .put("label", label)
                        .put("bytes", bytes)
                )
            } else {
                fail++
                val detail = result.stderr.ifBlank { result.stdout }.ifBlank { "error" }
                val line = "Gagal $label: $detail"
                synchronized(logs) { logs += line }
                AppLog.error("backup", pkg, label, detail)
            }
        }

        val manifest = JSONObject()
            .put("id", archiveId)
            .put("created_at", System.currentTimeMillis() / 1000L)
            .put("engine", "1.0.4")
            .put("abi", "arm64-v8a")
            .put("mode", settings.speedMode.id)
            .put("flags", settings.flags.toEngineFlags())
            .put("apps", appsJson)
        RootShell.writeFile("$archivePath/manifest.json", manifest.toString(2))

        val summary = "Backup selesai. Berhasil $success, gagal $fail."
        AppLog.info("backup", message = summary)
        _progress.value = JobProgress(
            running = false,
            finished = true,
            action = "backup",
            title = "Backup selesai",
            current = safePkgs.size,
            total = safePkgs.size,
            percent = 1f,
            log = synchronized(logs) { logs.takeLast(40) },
            successCount = success,
            failCount = fail,
            error = if (fail > 0) "$fail aplikasi gagal dicadangkan" else null
        )
    }

    private suspend fun runRestoreInternal(
        context: Context,
        archivePath: String,
        packages: List<String>,
        settings: BackupSettings
    ) {
        if (!isSafeArchivePath(archivePath) && !isSafeBackupRoot(archivePath)) {
            failJob("restore", "Path arsip tidak valid.")
            return
        }
        if (!ensureEngine(context)) {
            failJob("restore", "Engine backup gagal dipasang.")
            return
        }

        val archive = readArchive(archivePath)
        val requested = packages.filter(::isSafePackage).distinct().ifEmpty {
            archive?.apps?.map { it.packageName }?.filter(::isSafePackage).orEmpty()
        }
        if (requested.isEmpty()) {
            failJob("restore", "Tidak ada aplikasi valid di arsip ini.")
            return
        }

        val flags = archiveFlags(archivePath).ifBlank { settings.flags.toEngineFlags() }
        var success = 0
        var fail = 0
        val logs = mutableListOf<String>()
        AppLog.info("restore", message = "Mulai restore ${requested.size} aplikasi dari ${archive?.id ?: archivePath}")
        publish(
            running = true,
            action = "restore",
            title = "Memulihkan ${requested.size} aplikasi",
            total = requested.size,
            log = logs
        )

        requested.forEachIndexed { index, pkg ->
            val label = archive?.apps?.firstOrNull { it.packageName == pkg }?.label
                ?.ifBlank { null }
                ?: appLabel(context, pkg)
            publish(
                running = true,
                action = "restore",
                title = "Memulihkan ${requested.size} aplikasi",
                packageName = pkg,
                packageLabel = label,
                stage = "mulai",
                current = index + 1,
                total = requested.size,
                percent = index.toFloat() / requested.size.toFloat(),
                log = logs
            )
            AppLog.info("restore", pkg, label, "Mulai ${index + 1}/${requested.size}")
            val cmd = "sh ${RootShell.shellQuote(ENGINE_PATH)} restore " +
                "${RootShell.shellQuote(pkg)} ${RootShell.shellQuote(archivePath)} " +
                "${RootShell.shellQuote(flags)}"
            var ok = false
            val result = RootShell.stream(cmd, timeoutMs = 30 * 60 * 1000L) { line ->
                parseProgress(line, index, requested.size, label)
                if (line.startsWith("OK $pkg")) ok = true
                if (line.startsWith("FAIL ")) {
                    synchronized(logs) { logs += line }
                }
            }
            if (ok && result.exitCode == 0) {
                success++
                synchronized(logs) { logs += "OK $label" }
                AppLog.info("restore", pkg, label, "Selesai")
            } else {
                fail++
                val failLine = result.stdout.lineSequence().lastOrNull { it.startsWith("FAIL ") }
                val detail = when {
                    failLine != null && result.stderr.isNotBlank() ->
                        "$failLine · ${result.stderr.lineSequence().first { it.isNotBlank() }}"
                    failLine != null -> failLine
                    else -> result.stderr.ifBlank { result.stdout }.ifBlank { "error" }
                }
                synchronized(logs) { logs += "Gagal $label: $detail" }
                AppLog.error("restore", pkg, label, detail)
            }
        }

        val summary = "Restore selesai. Berhasil $success, gagal $fail."
        AppLog.info("restore", message = summary)
        _progress.value = JobProgress(
            running = false,
            finished = true,
            action = "restore",
            title = "Restore selesai",
            current = requested.size,
            total = requested.size,
            percent = 1f,
            log = synchronized(logs) { logs.takeLast(40) },
            successCount = success,
            failCount = fail,
            error = if (fail > 0) "$fail aplikasi gagal dipulihkan" else null
        )
    }

    private suspend fun readArchive(path: String): BackupArchive? {
        val raw = RootShell.exec("cat ${RootShell.shellQuote("$path/manifest.json")} 2>/dev/null", 5000L)
        if (!raw.isSuccess || raw.stdout.isBlank()) return null
        return try {
            val obj = JSONObject(raw.stdout)
            val appsJson = obj.optJSONArray("apps") ?: JSONArray()
            val apps = buildList {
                for (i in 0 until appsJson.length()) {
                    val item = appsJson.optJSONObject(i) ?: continue
                    val pkg = item.optString("package")
                    if (pkg.isBlank()) continue
                    val meta = readMeta("$path/$pkg/meta.json")
                    add(
                        ArchiveApp(
                            packageName = pkg,
                            label = item.optString("label").ifBlank { pkg },
                            bytes = item.optLong("bytes", meta?.bytes ?: 0L),
                            createdAt = meta?.createdAt ?: obj.optLong("created_at", 0L),
                            flags = meta?.flags.orEmpty(),
                            compressor = meta?.compressor.orEmpty()
                        )
                    )
                }
            }
            BackupArchive(
                id = obj.optString("id", File(path).name),
                path = path,
                createdAt = obj.optLong("created_at", 0L),
                appCount = apps.size,
                bytes = apps.sumOf { it.bytes },
                apps = apps,
                flags = obj.optString("flags")
            )
        } catch (e: Exception) {
            AppLog.warn("archive", message = "Manifest tidak terbaca di $path: ${e.message ?: "error"}")
            null
        }
    }

    private suspend fun archiveFlags(path: String): String {
        val raw = RootShell.exec("cat ${RootShell.shellQuote("$path/manifest.json")} 2>/dev/null", 5000L)
        if (!raw.isSuccess || raw.stdout.isBlank()) return ""
        return try {
            JSONObject(raw.stdout).optString("flags")
        } catch (_: Exception) {
            ""
        }
    }

    private data class MetaBits(
        val bytes: Long,
        val createdAt: Long,
        val flags: String,
        val compressor: String
    )

    private suspend fun readMeta(path: String): MetaBits? {
        val raw = RootShell.exec("cat ${RootShell.shellQuote(path)} 2>/dev/null", 4000L)
        if (!raw.isSuccess || raw.stdout.isBlank()) return null
        return try {
            val obj = JSONObject(raw.stdout)
            MetaBits(
                bytes = obj.optLong("bytes", 0L),
                createdAt = obj.optLong("created_at", 0L),
                flags = obj.optString("flags"),
                compressor = obj.optString("compressor")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseProgress(line: String, index: Int, total: Int, label: String) {
        if (!line.startsWith("PROGRESS ")) return
        val parts = line.split(' ', limit = 5)
        if (parts.size < 5) return
        val step = parts[1].toFloatOrNull() ?: 0f
        val max = parts[2].toFloatOrNull() ?: 100f
        val pkg = parts[3]
        val stage = parts[4]
        val local = if (max <= 0f) 0f else (step / max).coerceIn(0f, 1f)
        val safeTotal = total.coerceAtLeast(1)
        val overall = ((index + local) / safeTotal.toFloat()).let {
            if (it.isNaN() || it.isInfinite()) 0f else it.coerceIn(0f, 1f)
        }
        val current = _progress.value
        _progress.value = current.copy(
            running = true,
            packageName = pkg,
            packageLabel = label.ifBlank { current.packageLabel },
            stage = stage,
            current = index + 1,
            total = total,
            percent = overall
        )
    }

    private fun publish(
        running: Boolean,
        action: String,
        title: String,
        packageName: String = "",
        packageLabel: String = "",
        stage: String = "",
        current: Int = 0,
        total: Int = 0,
        percent: Float = 0f,
        log: List<String>
    ) {
        val snapshot = synchronized(log) { log.takeLast(40) }
        _progress.value = JobProgress(
            running = running,
            action = action,
            title = title,
            packageName = packageName,
            packageLabel = packageLabel,
            stage = stage,
            current = current,
            total = total,
            percent = percent,
            log = snapshot
        )
    }

    private fun failJob(action: String, message: String) {
        AppLog.error(action, message = message)
        _progress.value = JobProgress(
            finished = true,
            action = action,
            title = if (action == "restore") "Restore gagal" else "Backup gagal",
            error = message
        )
    }

    private fun parseKv(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(' ')
            .mapNotNull { token ->
                val idx = token.indexOf('=')
                if (idx <= 0) null else token.substring(0, idx) to token.substring(idx + 1)
            }
            .toMap()
    }
}
