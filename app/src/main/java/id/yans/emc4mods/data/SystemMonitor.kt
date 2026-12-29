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
    val rootAvailable: Boolean,
    val ram: MemoryUsage,
    val storage: MemoryUsage,
    val specs: DeviceSpecs
)

data class IntegritySnapshot(
    val trickyStoreActive: Boolean,
    val trickyStoreInfo: String,
    val pifPresent: Boolean,
    val pifInfo: String,
    val ksuVersion: String,
    val selinuxState: String,
    val verifiedBootState: String,
    val fingerprint: String,
    val brand: String,
    val device: String,
    val model: String
)

data class BatteryLiveInfo(
    val watts: Double,
    val voltageMv: Int,
    val currentMa: Int,
    val capacity: Int,
    val status: String,
    val tempC: Double,
    val quickChargeType: String,
    val powerMaxW: Int
)

data class InstalledModule(
    val id: String,
    val name: String,
    val version: String,
    val enabled: Boolean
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

    suspend fun checkDaemon(): Pair<Boolean, String> {
        val cmd = "PID=\$(cat /data/adb/emc4_mods/daemon.pid 2>/dev/null); " +
            "if [ -n \"\$PID\" ] && kill -0 \"\$PID\" 2>/dev/null; then echo \"\$PID\"; " +
            "else pidof emc4modsd 2>/dev/null | awk '{print \$1}'; fi"
        val res = RootShell.exec(cmd, timeoutMs = 2500L)
        val pid = res.stdout.trim()
        return (pid.isNotEmpty() && pid.all { it.isDigit() }) to pid
    }

    suspend fun readHomeSnapshot(context: Context): HomeSnapshot {
        val rootOk = RootShell.isRootAvailable()
        val (daemonActive, pid) = if (rootOk) checkDaemon() else (false to "")

        val socModel = RootShell.getProp("ro.soc.model", "")
            .ifBlank { RootShell.getProp("ro.board.platform", Build.HARDWARE) }
        val hyperOsVer = RootShell.getProp("ro.mi.os.version.name", "")
            .ifBlank { RootShell.getProp("ro.miui.ui.version.name", "HyperOS") }
        val kernelFull = try {
            File("/proc/version").readText().trim()
        } catch (_: Exception) {
            System.getProperty("os.version") ?: "-"
        }
        val kernelShort = kernelFull
            .removePrefix("Linux version ")
            .substringBefore(" (")
            .ifBlank { kernelFull.take(48) }

        val specs = DeviceSpecs(
            model = Build.MODEL ?: "POCO F7",
            codename = Build.DEVICE ?: "onyx",
            soc = socModel,
            hyperOs = hyperOsVer,
            androidVersion = Build.VERSION.RELEASE ?: "-",
            apiLevel = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH ?: "-",
            kernel = kernelShort,
            buildId = Build.DISPLAY ?: Build.ID ?: "-"
        )

        return HomeSnapshot(
            daemonActive = daemonActive,
            daemonPid = pid,
            rootAvailable = rootOk,
            ram = readRamUsage(context),
            storage = readStorageUsage(),
            specs = specs
        )
    }

    suspend fun readIntegritySnapshot(): IntegritySnapshot {
        val trickyCmd = "if [ -d /data/adb/modules/tricky_store ]; then " +
            "if [ -f /data/adb/modules/tricky_store/disable ]; then echo 'DISABLED'; " +
            "else grep '^version=' /data/adb/modules/tricky_store/module.prop 2>/dev/null | cut -d= -f2 || echo 'ACTIVE'; fi; " +
            "else echo 'MISSING'; fi"
        val trickyCheck = RootShell.exec(trickyCmd).stdout.trim()

        val trickyActive = trickyCheck.isNotEmpty() && trickyCheck != "MISSING" && trickyCheck != "DISABLED"
        val trickyInfo = when (trickyCheck) {
            "MISSING", "" -> "Tidak terpasang"
            "DISABLED" -> "Terpasang (Nonaktif)"
            else -> "Aktif ($trickyCheck)"
        }

        val pifCmd = "for f in /data/adb/pif.prop /data/adb/pif.json /data/adb/modules/playintegrityfix/pif.json /data/adb/modules/playintegrityfix/pif.prop /data/adb/modules/playintegrityfork/custom.pif.json; do " +
            "if [ -f \"\$f\" ]; then echo \"\$f\"; break; fi; done"
        val pifCheck = RootShell.exec(pifCmd).stdout.trim()
        val pifPresent = pifCheck.isNotEmpty()
        val pifInfo = if (pifPresent) File(pifCheck).name else "Tidak ditemukan"

        val ksuVer = RootShell.exec(
            "ksud --version 2>/dev/null || /data/adb/ksud --version 2>/dev/null || echo 'Tidak terdeteksi'"
        ).stdout.trim().ifBlank { "Tidak terdeteksi" }

        val selinux = RootShell.exec("getenforce 2>/dev/null").stdout.trim().ifBlank { "Unknown" }
        val vbState = RootShell.getProp("ro.boot.verifiedbootstate", "unknown")
        val fingerprint = RootShell.getProp("ro.build.fingerprint", Build.FINGERPRINT ?: "-")
        val brand = RootShell.getProp("ro.product.brand", Build.BRAND ?: "-")
        val device = RootShell.getProp("ro.product.device", Build.DEVICE ?: "-")
        val model = RootShell.getProp("ro.product.model", Build.MODEL ?: "-")

        return IntegritySnapshot(
            trickyStoreActive = trickyActive,
            trickyStoreInfo = trickyInfo,
            pifPresent = pifPresent,
            pifInfo = pifInfo,
            ksuVersion = ksuVer,
            selinuxState = selinux,
            verifiedBootState = vbState,
            fingerprint = fingerprint,
            brand = brand,
            device = device,
            model = model
        )
    }

    suspend fun readBatteryLive(): BatteryLiveInfo {
        val cmd = "printf '%s|%s|%s|%s|%s|%s|%s|%s' " +
            "\"\$(cat /sys/class/power_supply/battery/voltage_now 2>/dev/null)\" " +
            "\"\$(cat /sys/class/power_supply/battery/current_now 2>/dev/null)\" " +
            "\"\$(cat /sys/class/power_supply/battery/capacity 2>/dev/null)\" " +
            "\"\$(cat /sys/class/power_supply/battery/status 2>/dev/null)\" " +
            "\"\$(cat /sys/class/thermal/thermal_message/board_sensor_temp 2>/dev/null)\" " +
            "\"\$(cat /sys/class/power_supply/battery/temp 2>/dev/null)\" " +
            "\"\$(cat /sys/class/qcom-battery/quick_charge_type 2>/dev/null)\" " +
            "\"\$(cat /sys/class/qcom-battery/power_max 2>/dev/null)\""
        val raw = RootShell.exec(cmd, timeoutMs = 2500L).stdout

        val parts = raw.split("|")
        val voltageRaw = parts.getOrNull(0)?.trim()?.toLongOrNull() ?: 0L
        val currentRaw = parts.getOrNull(1)?.trim()?.toLongOrNull() ?: 0L
        val capacity = parts.getOrNull(2)?.trim()?.toIntOrNull() ?: 0
        val status = parts.getOrNull(3)?.trim()?.ifBlank { "Unknown" } ?: "Unknown"
        val boardTempRaw = parts.getOrNull(4)?.trim()?.toDoubleOrNull()
        val battTempRaw = parts.getOrNull(5)?.trim()?.toDoubleOrNull()
        val qcType = parts.getOrNull(6)?.trim()?.ifBlank { "0" } ?: "0"
        val powerMaxRaw = parts.getOrNull(7)?.trim()?.toIntOrNull() ?: 90

        val voltageMv = when {
            voltageRaw > 100_000L -> (voltageRaw / 1000L).toInt()
            voltageRaw > 0L -> voltageRaw.toInt()
            else -> 4000
        }
        val currentMa = when {
            abs(currentRaw) > 30_000L -> (currentRaw / 1000L).toInt()
            else -> currentRaw.toInt()
        }
        val watts = abs((voltageMv / 1000.0) * (currentMa / 1000.0))

        val tempC = when {
            boardTempRaw != null && boardTempRaw > 1000.0 -> boardTempRaw / 1000.0
            boardTempRaw != null && boardTempRaw > 0.0 -> boardTempRaw
            battTempRaw != null && battTempRaw > 0.0 -> battTempRaw / 10.0
            else -> 0.0
        }

        val powerMaxW = when {
            powerMaxRaw > 1000 -> powerMaxRaw / 1000
            powerMaxRaw in 1..240 -> powerMaxRaw
            else -> 90
        }

        return BatteryLiveInfo(
            watts = watts,
            voltageMv = voltageMv,
            currentMa = currentMa,
            capacity = capacity,
            status = status,
            tempC = tempC,
            quickChargeType = qcType,
            powerMaxW = powerMaxW
        )
    }

    suspend fun readTemperatureC(): Double {
        val boardRaw = RootShell.readText("/sys/class/thermal/thermal_message/board_sensor_temp")
            ?.toDoubleOrNull()
        if (boardRaw != null && boardRaw > 0.0) {
            return if (boardRaw > 1000.0) boardRaw / 1000.0 else boardRaw
        }
        val battRaw = RootShell.readText("/sys/class/power_supply/battery/temp")?.toDoubleOrNull()
        if (battRaw != null && battRaw > 0.0) {
            return battRaw / 10.0
        }
        return 0.0
    }

    suspend fun listInstalledModules(): List<InstalledModule> {
        val cmd = "for d in /data/adb/modules/*; do " +
            "[ -d \"\$d\" ] || continue; " +
            "id=\$(basename \"\$d\"); " +
            "name=\$(grep '^name=' \"\$d/module.prop\" 2>/dev/null | head -n1 | cut -d= -f2-); " +
            "ver=\$(grep '^version=' \"\$d/module.prop\" 2>/dev/null | head -n1 | cut -d= -f2-); " +
            "en=1; [ -f \"\$d/disable\" ] && en=0; " +
            "printf '%s|%s|%s|%s\\n' \"\$id\" \"\${name:-\$id}\" \"\${ver:-?}\" \"\$en\"; " +
            "done"
        val res = RootShell.exec(cmd, timeoutMs = 3500L)
        if (!res.isSuccess || res.stdout.isBlank()) return emptyList()
        return res.stdout.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 4) return@mapNotNull null
            InstalledModule(
                id = p[0],
                name = p[1],
                version = p[2],
                enabled = p[3] == "1"
            )
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun listUserApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        apps.mapNotNull { info ->
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val hasLauncher = pm.getLaunchIntentForPackage(info.packageName) != null
            if ((!isSystem || isUpdatedSystem) && hasLauncher && info.packageName != context.packageName) {
                val label = pm.getApplicationLabel(info)?.toString()?.trim().orEmpty()
                    .ifBlank { info.packageName }
                InstalledAppInfo(packageName = info.packageName, label = label)
            } else {
                null
            }
        }.sortedBy { it.label.lowercase() }
    }
}
