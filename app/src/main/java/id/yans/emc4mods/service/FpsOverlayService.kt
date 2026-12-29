package id.yans.emc4mods.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import id.yans.emc4mods.MainActivity
import id.yans.emc4mods.R
import id.yans.emc4mods.data.EmcBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class FpsOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var textView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var pollJob: Job? = null

    private var mode: String = MODE_COMPACT
    private var frameCount = 0
    private var lastFrameWindowNs = 0L
    private var choreographerFps = 60

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (lastFrameWindowNs == 0L) {
                lastFrameWindowNs = frameTimeNanos
            }
            frameCount++
            val elapsed = frameTimeNanos - lastFrameWindowNs
            if (elapsed >= 500_000_000L) {
                choreographerFps = ((frameCount * 1_000_000_000.0) / elapsed).roundToInt()
                    .coerceIn(1, 240)
                frameCount = 0
                lastFrameWindowNs = frameTimeNanos
            }
            if (overlayView != null) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        mode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_COMPACT
        if (mode == MODE_OFF) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification())

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (overlayView == null) {
            attachOverlay()
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
        startPolling()
        return START_STICKY
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.overlay_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Emc-4 FPS Monitor")
            .setContentText(
                if (mode == MODE_DETAILED) "Mode Detailed (FPS, °C, mA)" else "Mode Compact (FPS)"
            )
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun dp(value: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value,
        resources.displayMetrics
    ).roundToInt()

    private fun attachOverlay() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10f), dp(5f), dp(10f), dp(5f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10f).toFloat()
                setColor(Color.parseColor("#E80C1017"))
                setStroke(dp(1f), Color.parseColor("#06B6D4"))
            }
        }

        val tv = TextView(this).apply {
            text = "FPS --"
            setTextColor(Color.parseColor("#06B6D4"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.MONOSPACE
        }
        container.addView(tv)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(14f)
            y = dp(44f)
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).roundToInt()
                    params.y = startY + (event.rawY - touchY).roundToInt()
                    try {
                        windowManager?.updateViewLayout(container, params)
                    } catch (_: Exception) {
                        // Ignore layout race
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager?.addView(container, params)
            overlayView = container
            textView = tv
            layoutParams = params
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = serviceScope.launch {
            while (isActive) {
                val stats = withContext(Dispatchers.IO) { readLiveStats() }
                val fps = stats.first
                val tempC = stats.second
                val currentMa = stats.third
                val displayText = if (mode == MODE_DETAILED) {
                    String.format(
                        Locale.US,
                        "%d FPS · %.1f°C · %+d mA",
                        fps,
                        tempC,
                        currentMa
                    )
                } else {
                    String.format(Locale.US, "%d FPS", fps)
                }
                textView?.text = displayText
                delay(1000L)
            }
        }
    }

    private suspend fun readLiveStats(): Triple<Int, Double, Int> {
        val status = EmcBridge.readStatus()
        val fps = if (status.alive && status.drmFps in 1..240) {
            status.drmFps
        } else {
            choreographerFps
        }

        if (mode != MODE_DETAILED) {
            return Triple(fps, 0.0, 0)
        }

        if (status.alive) {
            val tempC = if (status.boardTempC > 0.0) status.boardTempC else status.battTempC
            return Triple(fps, tempC, status.battCurrentMa)
        }

        val battTemp = readSysDirect("/sys/class/power_supply/battery/temp")?.toDoubleOrNull() ?: 0.0
        val tempC = if (battTemp > 100.0) battTemp / 10.0 else battTemp
        val currRaw = readSysDirect("/sys/class/power_supply/battery/current_now")?.toLongOrNull() ?: 0L
        val currentMa = if (abs(currRaw) > 30_000L) (currRaw / 1000L).toInt() else currRaw.toInt()
        return Triple(fps, tempC, currentMa)
    }

    private fun readSysDirect(path: String): String? {
        return try {
            val f = File(path)
            if (f.exists() && f.canRead()) f.readText().trim() else null
        } catch (_: Exception) {
            null
        }
    }

    override fun onDestroy() {
        pollJob?.cancel()
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
                // Ignore
            }
        }
        overlayView = null
        textView = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "emc4_fps_overlay"
        const val NOTIFICATION_ID = 4041
        const val ACTION_STOP = "id.yans.emc4mods.ACTION_STOP_OVERLAY"
        const val EXTRA_MODE = "overlay_mode"

        const val MODE_OFF = "off"
        const val MODE_COMPACT = "compact"
        const val MODE_DETAILED = "detailed"

        fun applyMode(context: Context, mode: String) {
            val intent = Intent(context, FpsOverlayService::class.java)
            if (mode == MODE_OFF) {
                intent.action = ACTION_STOP
                context.stopService(intent)
            } else {
                intent.putExtra(EXTRA_MODE, mode)
                context.startForegroundService(intent)
            }
        }
    }
}
