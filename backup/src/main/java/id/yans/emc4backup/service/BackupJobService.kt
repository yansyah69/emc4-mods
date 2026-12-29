package id.yans.emc4backup.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import id.yans.emc4backup.BackupJobServiceChannel
import id.yans.emc4backup.MainActivity
import id.yans.emc4backup.R
import id.yans.emc4backup.data.AppLog
import id.yans.emc4backup.data.BackupEngine
import id.yans.emc4backup.data.BackupPrefs
import id.yans.emc4backup.data.JobProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class BackupJobService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: PowerManager.WakeLock? = null
    private var progressJob: Job? = null
    private var lastNotifiedPackage: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action.isNullOrBlank()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        try {
            startInForeground(buildProgressNotification(JobProgress(running = true, title = "Menyiapkan proses...")))
        } catch (e: Exception) {
            AppLog.crash(e)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        acquireWakeLock()
        watchProgress()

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
                        BackupEngine.runRestore(this@BackupJobService, path, packages, settings)
                    }
                    else -> {
                        AppLog.warn("service", message = "Aksi tidak dikenal: $action")
                    }
                }
            } catch (e: Exception) {
                AppLog.crash(e)
                BackupEngine.failStart(
                    if (action == ACTION_RESTORE) "restore" else "backup",
                    e.message ?: "Proses terhenti."
                )
            } finally {
                progressJob?.cancel()
                postResultNotification(BackupEngine.progress.value)
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        progressJob?.cancel()
        scope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun watchProgress() {
        progressJob?.cancel()
        lastNotifiedPackage = ""
        progressJob = scope.launch {
            BackupEngine.progress.collectLatest { progress ->
                if (!progress.running) return@collectLatest
                val packageChanged = progress.packageName.isNotBlank() &&
                    progress.packageName != lastNotifiedPackage
                if (packageChanged) lastNotifiedPackage = progress.packageName
                notifyProgress(progress, alert = packageChanged)
            }
        }
    }

    private fun startInForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFY_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFY_ID, notification)
        }
    }

    private fun notifyProgress(progress: JobProgress, alert: Boolean) {
        try {
            NotificationManagerCompat.from(this).notify(
                NOTIFY_ID,
                buildProgressNotification(progress, alert)
            )
        } catch (e: Exception) {
            AppLog.warn("notif", message = "Gagal memperbarui notifikasi: ${e.message ?: "error"}")
        }
    }

    private fun buildProgressNotification(progress: JobProgress, alert: Boolean = false): Notification {
        val launch = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val appName = progress.displayName().ifBlank { "Menyiapkan" }
        val indexText = if (progress.total > 0) "${progress.current.coerceAtLeast(1)}/${progress.total}" else ""
        val stage = stageLabel(progress.stage)
        val title = when {
            progress.packageName.isNotBlank() && progress.action == "restore" ->
                "Restore $appName"
            progress.packageName.isNotBlank() ->
                "Backup $appName"
            else -> progress.title.ifBlank { getString(R.string.app_name) }
        }
        val text = buildString {
            if (indexText.isNotBlank()) append(indexText)
            if (stage.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(stage)
            }
            val pct = (progress.safePercent() * 100).toInt()
            if (progress.running && progress.total > 0) {
                if (isNotEmpty()) append(" · ")
                append("$pct%")
            }
            if (isEmpty()) append(progress.title.ifBlank { "Menyiapkan proses..." })
        }
        val builder = NotificationCompat.Builder(this, BackupJobServiceChannel.ID)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSmallIcon(R.drawable.ic_stat_backup)
            .setContentIntent(launch)
            .setOngoing(true)
            .setOnlyAlertOnce(!alert)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(100, (progress.safePercent() * 100).toInt(), progress.total <= 0)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        loadAppBitmap(progress.packageName)?.let { builder.setLargeIcon(it) }
        return builder.build()
    }

    private fun postResultNotification(progress: JobProgress) {
        if (!progress.finished) return
        try {
            val launch = PendingIntent.getActivity(
                this,
                1,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val text = buildString {
                append("Berhasil ${progress.successCount} · Gagal ${progress.failCount}")
                if (!progress.error.isNullOrBlank()) {
                    append(" · ")
                    append(progress.error)
                }
            }
            val notification = NotificationCompat.Builder(this, BackupJobServiceChannel.RESULT_ID)
                .setContentTitle(progress.title.ifBlank { "Proses selesai" })
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_stat_backup)
                .setContentIntent(launch)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(this).notify(RESULT_NOTIFY_ID, notification)
        } catch (e: Exception) {
            AppLog.warn("notif", message = "Gagal menampilkan hasil: ${e.message ?: "error"}")
        }
    }

    private fun loadAppBitmap(packageName: String): Bitmap? {
        if (packageName.isBlank()) return null
        return try {
            val drawable = packageManager.getApplicationIcon(packageName)
            drawableToBitmap(drawable)
        } catch (_: Exception) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        return try {
            drawable.toBitmap(96, 96)
        } catch (_: Exception) {
            val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        }
    }

    private fun stageLabel(stage: String): String = when (stage) {
        "prepare", "mulai" -> "Menyiapkan"
        "apk", "install" -> "APK"
        "data_ce" -> "Data aplikasi"
        "data_de" -> "Data terkunci"
        "external" -> "Data eksternal"
        "obb" -> "OBB"
        "media" -> "Media"
        "meta" -> "Metadata"
        "permissions" -> "Izin"
        "done" -> "Selesai"
        else -> stage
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
        private const val RESULT_NOTIFY_ID = 43

        fun startBackup(context: Context, packages: List<String>) {
            try {
                val intent = Intent(context, BackupJobService::class.java).apply {
                    action = ACTION_BACKUP
                    putStringArrayListExtra(EXTRA_PACKAGES, ArrayList(packages))
                }
                context.startForegroundService(intent)
            } catch (e: Exception) {
                AppLog.crash(e)
                BackupEngine.failStart("backup", "Tidak bisa memulai backup: ${e.message ?: "error"}")
            }
        }

        fun startRestore(context: Context, archivePath: String, packages: List<String>) {
            try {
                val intent = Intent(context, BackupJobService::class.java).apply {
                    action = ACTION_RESTORE
                    putExtra(EXTRA_ARCHIVE_PATH, archivePath)
                    putStringArrayListExtra(EXTRA_PACKAGES, ArrayList(packages))
                }
                context.startForegroundService(intent)
            } catch (e: Exception) {
                AppLog.crash(e)
                BackupEngine.failStart("restore", "Tidak bisa memulai restore: ${e.message ?: "error"}")
            }
        }
    }
}
