package id.yans.emc4backup

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import id.yans.emc4backup.data.AppLog

class BackupApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                AppLog.crash(throwable)
            } catch (_: Exception) {
            }
            previous?.uncaughtException(thread, throwable)
        }
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            val progress = NotificationChannel(
                BackupJobServiceChannel.ID,
                getString(R.string.job_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.job_channel_desc)
                setShowBadge(false)
            }
            val result = NotificationChannel(
                BackupJobServiceChannel.RESULT_ID,
                getString(R.string.job_result_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.job_result_channel_desc)
            }
            manager.createNotificationChannel(progress)
            manager.createNotificationChannel(result)
        }
    }
}

object BackupJobServiceChannel {
    const val ID = "emc4_backup_jobs_progress"
    const val RESULT_ID = "emc4_backup_jobs_result"
}
