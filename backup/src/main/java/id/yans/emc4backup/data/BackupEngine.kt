package id.yans.emc4backup.data

import android.content.Context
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
        val safePkgs = packages.filter(::isSafePackage).distinct()
        if (safePkgs.isEmpty()) {
            _progress.value = JobProgress(finished = true, error = "Tidak ada aplikasi valid.")
            return@withContext
        }
        if (!isSafeBackupRoot(settings.backupRoot)) {
            _progress.value = JobProgress(finished = true, error = "Lokasi cadangan tidak valid.")
            return@withContext
        }
        if (!ensureEngine(context)) {
            _progress.value = JobProgress(finished = true, error = "Engine backup gagal dipasang.")
            return@withContext
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val archiveId = "backup_$stamp"
        val archivePath = "${settings.backupRoot}/$archiveId"
        RootShell.exec("mkdir -p ${RootShell.shellQuote(archivePath)}", timeoutMs = 5000L)

        var success = 0
        var fail = 0
        val logs = mutableListOf<String>()
        val appsJson = JSONArray()
        publish(
            running = true,
            title = "Mencadangkan ${safePkgs.size} aplikasi",
            total = safePkgs.size,
            log = logs
        )

        safePkgs.forEachIndexed { index, pkg ->
            publish(
                running = true,
                title = "Mencadangkan ${safePkgs.size} aplikasi",
                packageName = pkg,
                stage = "mulai",
                current = index,
                total = safePkgs.size,
                percent = index.toFloat() / safePkgs.size.toFloat(),
                log = logs
            )
            val cmd = "sh ${RootShell.shellQuote(ENGINE_PATH)} backup " +
                "${RootShell.shellQuote(pkg)} ${RootShell.shellQuote(archivePath)} " +
                "${RootShell.shellQuote(settings.speedMode.id)} " +
                "${RootShell.shellQuote(settings.flags.toEngineFlags())}"
            var ok = false
            var bytes = 0L
            val result = RootShell.stream(cmd, timeoutMs = 30 * 60 * 1000L) { line ->
                parseProgress(line, index, safePkgs.size)
                if (line.startsWith("OK $pkg")) {
                    ok = true
                    bytes = line.substringAfterLast(' ').toLongOrNull() ?: 0L
                }
                if (line.startsWith("FAIL ")) {
                    logs += line
                }
            }
            if (ok && result.exitCode == 0) {
                success++
                logs += "OK $pkg"
                appsJson.put(
                    JSONObject()
                        .put("package", pkg)
                        .put("bytes", bytes)
                )
            } else {
                fail++
                logs += "Gagal $pkg: ${result.stderr.ifBlank { result.stdout }.ifBlank { "error" }}"
            }
        }

        val manifest = JSONObject()
            .put("id", archiveId)
            .put("created_at", System.currentTimeMillis() / 1000L)
            .put("engine", "1.0.0")
            .put("abi", "arm64-v8a")
            .put("mode", settings.speedMode.id)
            .put("flags", settings.flags.toEngineFlags())
            .put("apps", appsJson)
        writeRootFile("$archivePath/manifest.json", manifest.toString(2))

        _progress.value = JobProgress(
            running = false,
            finished = true,
            title = "Backup selesai",
            current = safePkgs.size,
            total = safePkgs.size,
            percent = 1f,
            log = logs.takeLast(40),
            successCount = success,
            failCount = fail,
            error = if (fail > 0) "$fail aplikasi gagal dicadangkan" else null
        )
    }

    suspend fun runRestore(
        context: Context,
        archive: BackupArchive,
        packages: List<String>,
        settings: BackupSettings
    ) = withContext(Dispatchers.IO) {
        val safePkgs = packages.filter(::isSafePackage).distinct()
        if (safePkgs.isEmpty()) {
            _progress.value = JobProgress(finished = true, error = "Tidak ada aplikasi valid.")
            return@withContext
        }
        if (!ensureEngine(context)) {
            _progress.value = JobProgress(finished = true, error = "Engine backup gagal dipasang.")
            return@withContext
        }

        var success = 0
        var fail = 0
        val logs = mutableListOf<String>()
        publish(
            running = true,
            title = "Memulihkan ${safePkgs.size} aplikasi",
            total = safePkgs.size,
            log = logs
        )

        safePkgs.forEachIndexed { index, pkg ->
            publish(
                running = true,
                title = "Memulihkan ${safePkgs.size} aplikasi",
                packageName = pkg,
                stage = "mulai",
                current = index,
                total = safePkgs.size,
                percent = index.toFloat() / safePkgs.size.toFloat(),
                log = logs
            )
            val cmd = "sh ${RootShell.shellQuote(ENGINE_PATH)} restore " +
                "${RootShell.shellQuote(pkg)} ${RootShell.shellQuote(archive.path)} " +
                "${RootShell.shellQuote(settings.flags.toEngineFlags())}"
            var ok = false
            val result = RootShell.stream(cmd, timeoutMs = 30 * 60 * 1000L) { line ->
                parseProgress(line, index, safePkgs.size)
                if (line.startsWith("OK $pkg")) ok = true
                if (line.startsWith("FAIL ")) logs += line
            }
            if (ok && result.exitCode == 0) {
                success++
                logs += "OK $pkg"
            } else {
                fail++
                logs += "Gagal $pkg: ${result.stderr.ifBlank { result.stdout }.ifBlank { "error" }}"
            }
        }

        _progress.value = JobProgress(
            running = false,
            finished = true,
            title = "Restore selesai",
            current = safePkgs.size,
            total = safePkgs.size,
            percent = 1f,
            log = logs.takeLast(40),
            successCount = success,
            failCount = fail,
            error = if (fail > 0) "$fail aplikasi gagal dipulihkan" else null
        )
    }

    suspend fun deleteArchive(context: Context, archive: BackupArchive): Boolean = withContext(Dispatchers.IO) {
        if (!archive.path.contains("/EMC4Backup/")) return@withContext false
        if (!ensureEngine(context)) return@withContext false
        val res = RootShell.exec(
            "sh ${RootShell.shellQuote(ENGINE_PATH)} delete ${RootShell.shellQuote(archive.path)}",
            timeoutMs = 20000L
        )
        res.isSuccess && res.stdout.contains("OK delete")
    }

    fun resetProgress() {
        _progress.value = JobProgress()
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
                    val meta = readMeta("$path/$pkg/meta.json")
                    add(
                        ArchiveApp(
                            packageName = pkg,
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
                apps = apps
            )
        } catch (_: Exception) {
            null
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

    private suspend fun writeRootFile(path: String, content: String): Boolean {
        val tmp = "$path.tmp"
        val cmd = "cat > ${RootShell.shellQuote(tmp)} && mv ${RootShell.shellQuote(tmp)} ${RootShell.shellQuote(path)}"
        return try {
            val process = ProcessBuilder("su", "-c", cmd).start()
            process.outputStream.use { os ->
                os.write(content.toByteArray(Charsets.UTF_8))
                os.flush()
            }
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }

    private fun parseProgress(line: String, index: Int, total: Int) {
        if (!line.startsWith("PROGRESS ")) return
        val parts = line.split(' ', limit = 5)
        if (parts.size < 5) return
        val step = parts[1].toFloatOrNull() ?: 0f
        val max = parts[2].toFloatOrNull() ?: 100f
        val pkg = parts[3]
        val stage = parts[4]
        val local = if (max <= 0f) 0f else (step / max).coerceIn(0f, 1f)
        val overall = ((index + local) / total.toFloat()).coerceIn(0f, 1f)
        val current = _progress.value
        _progress.value = current.copy(
            running = true,
            packageName = pkg,
            stage = stage,
            current = index + 1,
            total = total,
            percent = overall
        )
    }

    private fun publish(
        running: Boolean,
        title: String,
        packageName: String = "",
        stage: String = "",
        current: Int = 0,
        total: Int = 0,
        percent: Float = 0f,
        log: List<String>
    ) {
        _progress.value = JobProgress(
            running = running,
            title = title,
            packageName = packageName,
            stage = stage,
            current = current,
            total = total,
            percent = percent,
            log = log.takeLast(40)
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
