package com.example.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BacktestRepository
import com.example.domain.IstDateUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ActiveSessionForegroundService : Service() {

    @Inject
    lateinit var repository: BacktestRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> {
                scope.launch {
                    val cycles = repository.cyclesFlow.first()
                    val active = cycles.firstOrNull { it.isRunning }
                    if (active != null) {
                        repository.pauseCycle(active.id)
                    }
                    stopSelfAndNotification()
                }
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                scope.launch {
                    val cycles = repository.cyclesFlow.first()
                    val paused = cycles.firstOrNull { it.isPaused }
                    if (paused != null) {
                        repository.resumeCycle(paused.id)
                    }
                    startUpdatingTicker()
                }
                return START_STICKY
            }
            ACTION_STOP -> {
                stopSelfAndNotification()
                return START_NOT_STICKY
            }
            else -> {
                promoteToForeground(buildNotification("Active Replay Session", "Session timer running", isRunning = true))
                startUpdatingTicker()
                return START_STICKY
            }
        }
    }

    private fun startUpdatingTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val cycles = repository.cyclesFlow.first()
                val active = cycles.firstOrNull { it.isRunning }
                val paused = cycles.firstOrNull { it.isPaused }
                val target = active ?: paused
                if (target == null) {
                    stopSelfAndNotification()
                    break
                }
                val elapsed = IstDateUtils.formatDurationHms(target.elapsedActiveMs())
                val title = "Cycle #${target.cycleNumber} • ${target.currentReplayMonth}"
                val text = if (target.isRunning) {
                    "Active training timer: $elapsed"
                } else {
                    "Paused at $elapsed (paused time excluded)"
                }
                val notif = buildNotification(title, text, isRunning = target.isRunning)
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, notif)
                delay(1000L)
            }
        }
    }

    private fun promoteToForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(title: String, text: String, isRunning: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            501,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleActionIntent = Intent(this, ActiveSessionForegroundService::class.java).apply {
            action = if (isRunning) ACTION_PAUSE else ACTION_RESUME
        }
        val togglePending = PendingIntent.getService(
            this,
            502,
            toggleActionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            503,
            Intent(this, ActiveSessionForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, if (isRunning) "Pause" else "Resume", togglePending)
            .addAction(0, "Hide", stopIntent)
            .build()
    }

    private fun stopSelfAndNotification() {
        tickerJob?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "backtest_active_session"
        const val NOTIFICATION_ID = 4101
        const val ACTION_START = "com.example.action.START_SESSION_FGS"
        const val ACTION_PAUSE = "com.example.action.PAUSE_SESSION_FGS"
        const val ACTION_RESUME = "com.example.action.RESUME_SESSION_FGS"
        const val ACTION_STOP = "com.example.action.STOP_SESSION_FGS"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Active Backtest Session",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ongoing training timer notification with Pause/Resume controls"
                }
                nm.createNotificationChannel(ch)
            }
        }

        fun start(context: Context) {
            ensureChannel(context)
            val intent = Intent(context, ActiveSessionForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ActiveSessionForegroundService::class.java))
        }
    }
}
