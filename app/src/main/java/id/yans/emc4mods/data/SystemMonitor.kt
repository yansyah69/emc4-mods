package id.yans.emc4mods.data

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

data class MemoryUsage(
    val usedGb: Double,
    val totalGb: Double,
    val freeGb: Double,
    val percent: Float
)

data class DeviceSpecs(
    val model: String,
    val codename: String,
    val soc: String,
    val hyperOs: String,
    val androidVersion: String,
    val apiLevel: Int,
    val securityPatch: String,
    val kernel: String,
    val buildId: String
)

data class HomeSnapshot(
    val daemonActive: Boolean,
    val daemonPid: String,
    val bridgeMode: BridgeMode,
    val ram: MemoryUsage,
    val storage: MemoryUsage,
    val specs: DeviceSpecs,
    val liveStatus: DaemonStatus
)

data class IntegritySnapshot(
    val bridgeMode: BridgeMode,
    val keyboxPresent: Boolean,
    val keyboxPath: String,
    val selinuxState: String,
    val verifiedBootState: String,
    val fingerprint: String,
    val brand: String,
    val device: String,
    val model: String,
    val securityPatch: String
)

data class BatteryLiveInfo(
    val watts: Double,
    val voltageMv: Int,
    val currentMa: Int,
    val capacity: Int,
    val status: String,
    val tempC: Double,
    val quickChargeType: String,
    val powerMaxW: Int,
    val chargingLimitApplied: String = "stock"
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

object SystemMonitor {

    private const val GB = 1024.0 * 1024.0 * 1024.0

    fun readRamUsage(context: Context): MemoryUsage {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val total = info.totalMem.toDouble() / GB
        val free = info.availMem.toDouble() / GB
        val used = (total - free).coerceAtLeast(0.0)
        val pct = if (total > 0.0) (used / total).toFloat().coerceIn(0f, 1f) else 0f
        return MemoryUsage(used, total, free, pct)
    }

    fun readStorageUsage(): MemoryUsage {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.toDouble() / GB
        val free = stat.availableBytes.toDouble() / GB
        val used = (total - free).coerceAtLeast(0.0)
        val pct = if (total > 0.0) (used / total).toFloat().coerceIn(0f, 1f) else 0f
        return MemoryUsage(used, total, free, pct)
    }

    private fun readPropNoRoot(prop: String, default: String = ""): String {
        return try {
            val proc = ProcessBuilder("getprop", prop).redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            proc.waitFor()
            out.ifEmpty { default }
        } catch (_: Exception) {
            default
        }
    }

    private fun readKernelVersion(): String {
        return try {
            File("/proc/version").readText()
                .substringAfter("Linux version ", "")
                .substringBefore(" ")
                .ifBlank { System.getProperty("os.version") ?: "6.6" }
        } catch (_: Exception) {
            System.getProperty("os.version") ?: "6.6"
        }
    }

    suspend fun readHomeSnapshot(context: Context): HomeSnapshot = withContext(Dispatchers.IO) {
        val status = EmcBridge.readStatus()
        val socModel = readPropNoRoot("ro.soc.model")
            .ifBlank { readPropNoRoot("ro.board.platform", Build.HARDWARE) }
        val hyperOsVer = readPropNoRoot("ro.mi.os.version.name")
            .ifBlank { readPropNoRoot("ro.miui.ui.version.name", "HyperOS 4") }
        val kernel = readKernelVersion()

        val specs = DeviceSpecs(
            model = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            codename = Build.DEVICE,
            soc = socModel,
            hyperOs = hyperOsVer,
            androidVersion = Build.VERSION.RELEASE,
            apiLevel = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            kernel = kernel,
            buildId = Build.DISPLAY
        )

        HomeSnapshot(
            daemonActive = status.alive,
            daemonPid = status.pid,
            bridgeMode = status.mode,
            ram = readRamUsage(context),
            storage = readStorageUsage(),
            specs = specs,
            liveStatus = status
        )
    }

    suspend fun readIntegritySnapshot(): IntegritySnapshot = withContext(Dispatchers.IO) {
        val status = EmcBridge.readStatus()
        val dataDir = EmcBridge.activeDataDir(status.mode)
        val keyboxPath = "$dataDir/${EmcBridge.KEYBOX_NAME}"
        val selinux = if (status.selinux != "Unknown") {
            status.selinux
        } else {
            readPropNoRoot("ro.boot.selinux", "Enforcing")
        }
        val verifiedBoot = if (status.verifiedBoot != "unknown") {
            status.verifiedBoot
        } else {
            readPropNoRoot("ro.boot.verifiedbootstate", "green")
        }

        IntegritySnapshot(
            bridgeMode = status.mode,
            keyboxPresent = status.keyboxPresent || File(keyboxPath).let { it.exists() && it.length() > 0 },
            keyboxPath = keyboxPath,
            selinuxState = selinux,
            verifiedBootState = verifiedBoot,
            fingerprint = Build.FINGERPRINT,
            brand = Build.BRAND,
            device = Build.DEVICE,
            model = Build.MODEL,
            securityPatch = Build.VERSION.SECURITY_PATCH
        )
    }

    suspend fun readBatteryLive(): BatteryLiveInfo = withContext(Dispatchers.IO) {
        val status = EmcBridge.readStatus()
        if (status.alive && status.battVoltageMv > 0) {
            return@withContext BatteryLiveInfo(
                watts = status.battWatts,
                voltageMv = status.battVoltageMv,
                currentMa = status.battCurrentMa,
                capacity = status.battCapacity,
                status = status.battStatus,
                tempC = status.battTempC,
                quickChargeType = status.quickChargeType,
                powerMaxW = status.powerMaxW,
                chargingLimitApplied = status.chargingLimitApplied
            )
        }

        // Direct sysfs fallback when daemon hasn't emitted status yet
        fun readSys(path: String): String {
            return try {
                val f = File(path)
                if (f.exists() && f.canRead()) f.readText().trim() else ""
            } catch (_: Exception) {
                ""
            }
        }

        val voltRaw = readSys("/sys/class/power_supply/battery/voltage_now").toLongOrNull() ?: 0L
        val voltMv = if (voltRaw > 1_000_000L) (voltRaw / 1000L).toInt() else voltRaw.toInt()
        val currRaw = readSys("/sys/class/power_supply/battery/current_now").toLongOrNull() ?: 0L
        val currMa = if (abs(currRaw) > 30_000L) (currRaw / 1000L).toInt() else currRaw.toInt()
        val watts = (voltMv.toDouble() * abs(currMa).toDouble()) / 1_000_000.0
        val cap = readSys("/sys/class/power_supply/battery/capacity").toIntOrNull() ?: 0
        val stat = readSys("/sys/class/power_supply/battery/status").ifBlank { "Unknown" }
        val tempRaw = readSys("/sys/class/power_supply/battery/temp").toDoubleOrNull() ?: 0.0
        val tempC = if (tempRaw > 100.0) tempRaw / 10.0 else tempRaw

        BatteryLiveInfo(
            watts = watts,
            voltageMv = voltMv,
            currentMa = currMa,
            capacity = cap,
            status = stat,
            tempC = tempC,
            quickChargeType = "Standard",
            powerMaxW = 90
        )
    }

    suspend fun readLiveTempC(): Double = withContext(Dispatchers.IO) {
        val status = EmcBridge.readStatus()
        if (status.alive && status.boardTempC > 0.0) {
            return@withContext status.boardTempC
        }
        if (status.alive && status.battTempC > 0.0) {
            return@withContext status.battTempC
        }
        try {
            val f = File("/sys/class/power_supply/battery/temp")
            if (f.exists() && f.canRead()) {
                val raw = f.readText().trim().toDoubleOrNull() ?: 0.0
                return@withContext if (raw > 100.0) raw / 10.0 else raw
            }
        } catch (_: Exception) {
            // Ignore
        }
        0.0
    }

    suspend fun loadUserApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        apps.filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { info ->
                InstalledAppInfo(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info)?.toString()?.ifBlank { info.packageName }
                        ?: info.packageName
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}
