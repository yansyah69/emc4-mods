package id.yans.emc4mods.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

enum class BridgeMode(val label: String) {
    ROOTLESS("Rootless Native"),
    KSU("Module Mode"),
    OFFLINE("Offline")
}

data class DaemonStatus(
    val alive: Boolean = false,
    val pid: String = "",
    val mode: BridgeMode = BridgeMode.OFFLINE,
    val timestamp: Long = 0L,
    val battTempC: Double = 0.0,
    val boardTempC: Double = 0.0,
    val battVoltageMv: Int = 0,
    val battCurrentMa: Int = 0,
    val battWatts: Double = 0.0,
    val battCapacity: Int = 0,
    val battStatus: String = "Unknown",
    val quickChargeType: String = "Standard",
    val powerMaxW: Int = 90,
    val drmFps: Int = -1,
    val foregroundPkg: String = "",
    val activeThermal: String = "stock",
    val activeThermalSource: String = "global",
    val bypassActive: Boolean = false,
    val unlock120Active: Boolean = false,
    val chargingLimitApplied: String = "stock",
    val selinux: String = "Unknown",
    val verifiedBoot: String = "unknown",
    val keyboxPresent: Boolean = false
)

object EmcBridge {

    const val ROOTLESS_DIR = "/data/system/emc4_mods"
    const val KSU_DIR = "/data/adb/emc4_mods"

    private const val CONFIG_NAME = "config.json"
    private const val STATUS_NAME = "status.json"
    private const val CMD_QUEUE_NAME = "cmd.queue"
    const val KEYBOX_NAME = "keybox.xml"

    private fun isRootlessDirUsable(): Boolean {
        return try {
            val dir = File(ROOTLESS_DIR)
            dir.exists() && dir.isDirectory && (dir.canWrite() || File(dir, STATUS_NAME).canRead())
        } catch (_: Exception) {
            false
        }
    }

    suspend fun detectMode(): BridgeMode = withContext(Dispatchers.IO) {
        if (isRootlessDirUsable()) {
            BridgeMode.ROOTLESS
        } else if (RootShell.isRootAvailable()) {
            BridgeMode.KSU
        } else {
            BridgeMode.OFFLINE
        }
    }

    fun activeDataDir(mode: BridgeMode): String =
        if (mode == BridgeMode.ROOTLESS) ROOTLESS_DIR else KSU_DIR

    suspend fun readStatus(): DaemonStatus = withContext(Dispatchers.IO) {
        // 1. Try 100% Rootless direct File I/O first
        val rootlessFile = File(ROOTLESS_DIR, STATUS_NAME)
        val rootlessRaw = try {
            if (rootlessFile.exists() && rootlessFile.canRead()) rootlessFile.readText() else null
        } catch (_: Exception) {
            null
        }
        if (!rootlessRaw.isNullOrBlank()) {
            return@withContext parseStatus(rootlessRaw, BridgeMode.ROOTLESS)
        }

        // 2. Fallback to KSU dev mode via RootShell
        if (RootShell.isRootAvailable()) {
            val ksuRaw = RootShell.readText("$KSU_DIR/$STATUS_NAME")
            if (!ksuRaw.isNullOrBlank()) {
                return@withContext parseStatus(ksuRaw, BridgeMode.KSU)
            }
            // Fallback PID check if daemon is running older status format
            val pidRes = RootShell.exec(
                "PID=\$(cat $KSU_DIR/daemon.pid 2>/dev/null); " +
                    "if [ -n \"\$PID\" ] && kill -0 \"\$PID\" 2>/dev/null; then echo \"\$PID\"; " +
                    "else pidof emc4modsd 2>/dev/null | awk '{print \$1}'; fi",
                timeoutMs = 2000L
            )
            val pid = pidRes.stdout.trim()
            val alive = pid.isNotEmpty() && pid.all { it.isDigit() }
            return@withContext DaemonStatus(alive = alive, pid = pid, mode = BridgeMode.KSU)
        }

        DaemonStatus(alive = false, mode = BridgeMode.OFFLINE)
    }

    private fun parseStatus(raw: String, fallbackMode: BridgeMode): DaemonStatus {
        return try {
            val obj = JSONObject(raw)
            val pidInt = obj.optInt("daemon_pid", 0)
            val ts = obj.optLong("timestamp", 0L)
            val nowSec = System.currentTimeMillis() / 1000L
            val fresh = ts <= 0L || (nowSec - ts) in -10..15
            val modeStr = obj.optString("mode", "")
            val parsedMode = when (modeStr.lowercase()) {
                "rootless" -> BridgeMode.ROOTLESS
                "ksu" -> BridgeMode.KSU
                else -> fallbackMode
            }
            DaemonStatus(
                alive = pidInt > 0 && fresh,
                pid = if (pidInt > 0) pidInt.toString() else "",
                mode = parsedMode,
                timestamp = ts,
                battTempC = obj.optDouble("batt_temp_c", 0.0),
                boardTempC = obj.optDouble("board_temp_c", 0.0),
                battVoltageMv = obj.optInt("batt_voltage_mv", 0),
                battCurrentMa = obj.optInt("batt_current_ma", 0),
                battWatts = obj.optDouble("batt_watts", 0.0),
                battCapacity = obj.optInt("batt_capacity", 0),
                battStatus = obj.optString("batt_status", "Unknown"),
                quickChargeType = obj.optString("quick_charge_type", "Standard"),
                powerMaxW = obj.optInt("power_max_w", 90),
                drmFps = obj.optInt("drm_fps", -1),
                foregroundPkg = obj.optString("foreground_pkg", ""),
                activeThermal = obj.optString("active_thermal", "stock"),
                activeThermalSource = obj.optString("active_thermal_source", "global"),
                bypassActive = obj.optBoolean("bypass_active", false),
                unlock120Active = obj.optBoolean("unlock_120_active", false),
                chargingLimitApplied = obj.optString("charging_limit_applied", "stock"),
                selinux = obj.optString("selinux", "Unknown"),
                verifiedBoot = obj.optString("verified_boot", "unknown"),
                keyboxPresent = obj.optBoolean("keybox_present", false)
            )
        } catch (_: Exception) {
            DaemonStatus(alive = false, mode = fallbackMode)
        }
    }

    suspend fun loadConfig(): EmcConfig = withContext(Dispatchers.IO) {
        val rootlessFile = File(ROOTLESS_DIR, CONFIG_NAME)
        val rootlessRaw = try {
            if (rootlessFile.exists() && rootlessFile.canRead()) rootlessFile.readText() else null
        } catch (_: Exception) {
            null
        }
        if (!rootlessRaw.isNullOrBlank()) {
            return@withContext EmcConfig.fromJson(rootlessRaw)
        }
        val ksuRaw = RootShell.readText("$KSU_DIR/$CONFIG_NAME")
        if (!ksuRaw.isNullOrBlank()) {
            return@withContext EmcConfig.fromJson(ksuRaw)
        }
        EmcConfig()
    }

    suspend fun saveConfig(config: EmcConfig): Boolean = withContext(Dispatchers.IO) {
        val json = config.toJson()
        if (isRootlessDirUsable()) {
            try {
                val target = File(ROOTLESS_DIR, CONFIG_NAME)
                val tmp = File(ROOTLESS_DIR, "$CONFIG_NAME.tmp")
                tmp.writeText(json)
                if (!tmp.renameTo(target)) {
                    target.writeText(json)
                    tmp.delete()
                }
                return@withContext true
            } catch (_: Exception) {
                // Fall through to KSU fallback if direct write fails
            }
        }
        RootShell.writeFile("$KSU_DIR/$CONFIG_NAME", json)
    }

    suspend fun enqueueCommand(commandLine: String): Boolean = withContext(Dispatchers.IO) {
        val clean = commandLine.replace("\r", "").replace("\n", "").trim()
        if (clean.isEmpty()) return@withContext false

        if (isRootlessDirUsable()) {
            try {
                val queue = File(ROOTLESS_DIR, CMD_QUEUE_NAME)
                queue.appendText("$clean\n")
                return@withContext true
            } catch (_: Exception) {
                // Fall through to KSU fallback
            }
        }
        val escaped = clean.replace("'", "'\\''")
        RootShell.exec("mkdir -p '$KSU_DIR' && printf '%s\n' '$escaped' >> '$KSU_DIR/$CMD_QUEUE_NAME'").isSuccess
    }

    suspend fun importKeybox(rawXml: String): Boolean = withContext(Dispatchers.IO) {
        val clean = rawXml.trim()
        if (clean.isEmpty() || !clean.contains("AndroidAttestation") && !clean.contains("Keybox") && !clean.contains("PrivateKey")) {
            return@withContext false
        }
        if (isRootlessDirUsable()) {
            try {
                val target = File(ROOTLESS_DIR, KEYBOX_NAME)
                val tmp = File(ROOTLESS_DIR, "$KEYBOX_NAME.tmp")
                tmp.writeText(clean)
                if (!tmp.renameTo(target)) {
                    target.writeText(clean)
                    tmp.delete()
                }
                return@withContext true
            } catch (_: Exception) {
                // Fall through to KSU fallback.
            }
        }
        RootShell.writeFile("$KSU_DIR/$KEYBOX_NAME", clean)
    }
}
