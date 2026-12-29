package id.yans.emc4backup.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import id.yans.emc4backup.BackupJobServiceChannel
import id.yans.emc4backup.MainActivity
import id.yans.emc4backup.R
import id.yans.emc4backup.data.BackupArchive
import id.yans.emc4backup.data.BackupEngine
import id.yans.emc4backup.data.BackupPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BackupJobService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
        startInForeground("Menyiapkan proses...")
        acquireWakeLock()

        scope.launch {
            try {
                val settings = BackupPrefs.load(this@BackupJobService)
                when (action) {
                    ACTION_BACKUP -> {
                        val packages = intent.getStringArrayListExtra(EXTRA_PACKAGES).orEmpty()
                        BackupEngine.runBackup(this@BackupJobService, packages, settings)
                    }
                    ACTION_RESTORE -> {
                        val packages = intent.getStringArrayListExtra(EXTRA_PACKAGES).orEmpty()
                        val path = intent.getStringExtra(EXTRA_ARCHIVE_PATH).orEmpty()
                        val archive = BackupEngine.listArchives(settings.backupRoot)
                            .firstOrNull { it.path == path }
                            ?: BackupArchive(
                                id = path.substringAfterLast('/'),
                                path = path,
                                createdAt = 0L,
                                appCount = packages.size,
                                bytes = 0L,
                                apps = emptyList()
                            )
                        BackupEngine.runRestore(this@BackupJobService, archive, packages, settings)
                    }
                }
            } finally {
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun startInForeground(text: String) {
        val launch = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(this, BackupJobServiceChannel.ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(launch)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFY_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFY_ID, notification)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "emc4backup:job").apply {
            setReferenceCounted(false)
            acquire(60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    companion object {
        const val ACTION_BACKUP = "id.yans.emc4backup.BACKUP"
        const val ACTION_RESTORE = "id.yans.emc4backup.RESTORE"
        const val EXTRA_PACKAGES = "packages"
        const val EXTRA_ARCHIVE_PATH = "archive_path"
        private const val NOTIFY_ID = 42

        fun startBackup(context: Context, packages: List<String>) {
            val intent = Intent(context, BackupJobService::class.java).apply {
                action = ACTION_BACKUP
                putStringArrayListExtra(EXTRA_PACKAGES, ArrayList(packages))
            }
            context.startForegroundService(intent)
        }

        fun startRestore(context: Context, archivePath: String, packages: List<String>) {
            val intent = Intent(context, BackupJobService::class.java).apply {
                action = ACTION_RESTORE
                putExtra(EXTRA_ARCHIVE_PATH, archivePath)
                putStringArrayListExtra(EXTRA_PACKAGES, ArrayList(packages))
            }
            context.startForegroundService(intent)
        }
    }
}
