package id.yans.emc4backup.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppCatalog {
    suspend fun load(context: Context, includeSystem: Boolean): List<InstalledApp> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val flags = PackageManager.GET_META_DATA
            val packages = if (Build.VERSION.SDK_INT >= 33) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(flags)
            }
            packages.mapNotNull { info ->
                if (info.packageName == context.packageName) return@mapNotNull null
                val system = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                if (system && !includeSystem) return@mapNotNull null
                val version = try {
                    pm.getPackageInfo(info.packageName, 0).versionName ?: ""
                } catch (_: Exception) {
                    ""
                }
                InstalledApp(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info)?.toString()?.ifBlank { info.packageName }
                        ?: info.packageName,
                    systemApp = system,
                    versionName = version
                )
            }.sortedWith(compareBy({ it.label.lowercase() }, { it.packageName }))
        }
}
