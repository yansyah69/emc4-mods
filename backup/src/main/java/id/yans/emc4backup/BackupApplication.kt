package id.yans.emc4backup

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class BackupApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                BackupJobServiceChannel.ID,
                getString(R.string.job_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.job_channel_desc)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

object BackupJobServiceChannel {
    const val ID = "emc4_backup_jobs"
}
