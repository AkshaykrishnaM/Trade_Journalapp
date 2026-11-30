package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.BacktestDatabase
import com.example.data.local.SettingsEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.IstDateUtils
import com.example.domain.MilestoneStatus
import com.example.domain.PaceStatus
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * WorkManager periodic worker for approximate battery-friendly training, review, milestone, and pace alerts.
 * Does NOT request SCHEDULE_EXACT_ALARM privileges unnecessarily.
 */
class DailyTrainingReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!DailyReminderScheduler.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }
        DailyReminderScheduler.ensureChannels(applicationContext)

        val db = BacktestDatabase.getLiveInstance(applicationContext)
        val settings = db.settingsDao().getSettings() ?: SettingsEntity()
        val cycles = db.cycleDao().getAllCyclesAsc()
        val trades = db.tradeDao().getAllTradesAsc()
        val journals = db.journalDao().getAllEntriesAsc()
        val tz = settings.timezoneId.ifBlank { "Asia/Kolkata" }
        val todayIso = IstDateUtils.todayIstIso(timezoneId = tz)
        val snapshot = AnalyticsEngine.computeHomeSnapshot(settings, cycles, trades, journals = journals)

        if (settings.dailyReminderEnabled) {
            DailyReminderScheduler.postNotification(
                context = applicationContext,
                notifId = 2001,
                title = applicationContext.getString(R.string.reminder_notif_title),
                body = "${snapshot.completedCycles}/${snapshot.goalCycles} cycles done. Time for a focused replay session."
            )
        }

        if (settings.pendingDailyReviewReminderEnabled) {
            val trainedToday = trades.any { it.loggedDateIst == todayIso } || snapshot.todayCyclesDone > 0
            val reviewedToday = journals.any { it.isDailyReview && it.dateIso == todayIso }
            if (trainedToday && !reviewedToday) {
                DailyReminderScheduler.postNotification(
                    context = applicationContext,
                    notifId = 2002,
                    title = "Pending Daily Review",
                    body = "You trained today without completing a Daily Review entry."
                )
            }
        }

        if (settings.milestoneReminderEnabled &&
            (snapshot.milestoneStatus == MilestoneStatus.DUE_TODAY || snapshot.milestoneStatus == MilestoneStatus.OVERDUE)
        ) {
            val statusWord = if (snapshot.milestoneStatus == MilestoneStatus.DUE_TODAY) "due today" else "overdue"
            DailyReminderScheduler.postNotification(
                context = applicationContext,
                notifId = 2003,
                title = "Milestone Cycle #${snapshot.milestoneCycleNumber}",
                body = "Milestone Cycle #${snapshot.milestoneCycleNumber} is $statusWord."
            )
        }

        if (settings.paceWarningEnabled && snapshot.paceStatus == PaceStatus.BEHIND) {
            val rate = snapshot.requiredCyclesPerDay?.let { String.format("%.2f/day", it) } ?: "pace"
            DailyReminderScheduler.postNotification(
                context = applicationContext,
                notifId = 2004,
                title = "Training Pace Alert",
                body = "Behind schedule: ${snapshot.remainingCycles} cycles remaining ($rate required)."
            )
        }

        if (settings.weeklyReviewReminderEnabled) {
            val dayOfWeek = ZonedDateTime.now(IstDateUtils.zoneOf(tz)).dayOfWeek.value
            if (dayOfWeek == 7) { // Sunday summary nudge
                DailyReminderScheduler.postNotification(
                    context = applicationContext,
                    notifId = 2005,
                    title = "Weekly Backtest Review Ready",
                    body = "Generate your offline weekly statistics report in Insights."
                )
            }
        }

        return Result.success()
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val db = BacktestDatabase.getLiveInstance(context)
            // Schedule approximate WorkManager reminders reliably after reboot or timezone shift
            val pendingResult = goAsync()
            Thread {
                try {
                    val s = kotlinx.coroutines.runBlocking { db.settingsDao().getSettings() } ?: SettingsEntity()
                    if (s.dailyReminderEnabled || s.pendingDailyReviewReminderEnabled || s.weeklyReviewReminderEnabled) {
                        DailyReminderScheduler.scheduleDaily(context, s.dailyReminderHour, s.dailyReminderMinute, s.timezoneId)
                    }
                } finally {
                    pendingResult.finish()
                }
            }.start()
        }
    }
}

object DailyReminderScheduler {
    const val CHANNEL_ID = "backtest_daily_reminder"
    private const val WORK_NAME = "backtest_daily_reminders_work"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun postNotification(context: Context, notifId: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; fail gracefully.
        }
    }

    fun scheduleDaily(context: Context, hour: Int, minute: Int, timezoneId: String = "Asia/Kolkata") {
        ensureChannels(context)
        val zone = IstDateUtils.zoneOf(timezoneId)
        val now = ZonedDateTime.now(zone)
        var target = now.with(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59), 0))
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1L)

        val request = PeriodicWorkRequestBuilder<DailyTrainingReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelDaily(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
