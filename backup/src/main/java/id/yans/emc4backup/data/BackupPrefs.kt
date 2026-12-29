package id.yans.emc4backup.data

import android.content.Context

object BackupPrefs {
    private const val PREF = "emc4_backup_prefs"

    fun load(context: Context): BackupSettings {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val mode = if (p.getString("speed", SpeedMode.KILAT.id) == SpeedMode.TURBO.id) {
            SpeedMode.TURBO
        } else {
            SpeedMode.KILAT
        }
        return BackupSettings(
            backupRoot = p.getString("root", BackupEngine.DEFAULT_BACKUP_ROOT)
                ?: BackupEngine.DEFAULT_BACKUP_ROOT,
            speedMode = mode,
            flags = BackupFlags(
                includeApk = p.getBoolean("apk", true),
                includeCache = p.getBoolean("cache", false),
                includeObb = p.getBoolean("obb", true),
                includeExternal = p.getBoolean("ext", true),
                includeMedia = p.getBoolean("media", true),
                includeSystemApps = p.getBoolean("system", false)
            )
        )
    }

    fun save(context: Context, settings: BackupSettings) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString("root", settings.backupRoot)
            .putString("speed", settings.speedMode.id)
            .putBoolean("apk", settings.flags.includeApk)
            .putBoolean("cache", settings.flags.includeCache)
            .putBoolean("obb", settings.flags.includeObb)
            .putBoolean("ext", settings.flags.includeExternal)
            .putBoolean("media", settings.flags.includeMedia)
            .putBoolean("system", settings.flags.includeSystemApps)
            .apply()
    }
}
