package com.example.adhan

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.local.SettingsRepository
import com.example.widget.PrayerWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AdhanAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val prayerTimeText = intent.getStringExtra(EXTRA_PRAYER_TIME_TEXT) ?: ""
        val sheikhId = SettingsRepository.getSyncedSheikhIdOrNull(appCtx)
            ?: intent.getStringExtra(EXTRA_SHEIKH_ID)
            ?: "mulla"
        val fullScreenEnabled = intent.getBooleanExtra(EXTRA_FULL_SCREEN, true)
        val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)

        AdhanWakeLock.acquireCpuWake(appCtx, timeoutMs = 25_000L)

        runCatching {
            showFullScreenAdhanNotification(
                context = appCtx,
                prayerName = prayerName,
                prayerTimeText = prayerTimeText,
                sheikhId = sheikhId,
                fullScreenEnabled = fullScreenEnabled || isTest,
                isTest = isTest
            )
        }

        // Start audio safely via foreground service (with automatic direct in-process fallback if OS blocks FGS)
        AdhanPlaybackService.startAdhan(
            context = appCtx,
            sheikhId = sheikhId,
            prayerName = prayerName
        )

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!isTest) {
                    val settings = runCatching {
                        SettingsRepository(appCtx).getSettingsSnapshot()
                    }.getOrNull()
                    if (settings != null) {
                        AdhanAlarmScheduler.scheduleNextPrayerAlarm(appCtx, settings)
                    }
                    runCatching { PrayerWidgetUpdater.updateAllWidgets(appCtx) }
                }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_TIME_TEXT = "extra_prayer_time_text"
        const val EXTRA_SHEIKH_ID = "extra_sheikh_id"
        const val EXTRA_FULL_SCREEN = "extra_full_screen"
        const val EXTRA_IS_TEST = "extra_is_test"
        const val ALERT_CHANNEL_ID = "aldanaf_adhan_fullscreen_v6"
        const val ALERT_NOTIFICATION_ID = 7002

        fun showFullScreenAdhanNotification(
            context: Context,
            prayerName: String,
            prayerTimeText: String,
            sheikhId: String,
            fullScreenEnabled: Boolean,
            isTest: Boolean = false
        ) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    ALERT_CHANNEL_ID,
                    context.getString(R.string.adhan_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.adhan_channel_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                    enableVibration(true)
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }

            val fullScreenIntent = Intent(context, AdhanAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, prayerName)
                putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, prayerTimeText)
                putExtra(AdhanAlertActivity.EXTRA_SHEIKH_ID, sheikhId)
                putExtra(AdhanAlertActivity.EXTRA_IS_TEST, isTest)
            }

            val fullScreenPending = PendingIntent.getActivity(
                context,
                7010,
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Use BroadcastReceiver for notification action so tapping Stop never hits background service start restrictions
            val stopIntent = Intent(context, AdhanStopReceiver::class.java)
            val stopPending = PendingIntent.getBroadcast(
                context,
                7011,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val smallPreviewBitmap = runCatching {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = 8
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeResource(context.resources, R.drawable.img_adhan_background, opts)
            }.getOrNull()

            val title = if (isTest) "تجربة الآذان - $prayerName" else "حان الآن موعد أذان $prayerName"
            val builder = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_adhan_notification)
                .setContentTitle(title)
                .setContentText("حي على الصلاة - $prayerTimeText")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(true)
                .setContentIntent(fullScreenPending)
                .addAction(0, context.getString(R.string.adhan_stop), stopPending)

            if (smallPreviewBitmap != null) {
                builder.setLargeIcon(smallPreviewBitmap)
            }

            if (fullScreenEnabled) {
                builder.setFullScreenIntent(fullScreenPending, true)
            }

            runCatching {
                nm.notify(ALERT_NOTIFICATION_ID, builder.build())
            }

            if (fullScreenEnabled) {
                val pm = runCatching { context.getSystemService(Context.POWER_SERVICE) as PowerManager }.getOrNull()
                val km = runCatching { context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager }.getOrNull()
                val isScreenInteractive = pm?.isInteractive ?: true
                val isKeyguardLocked = km?.isKeyguardLocked ?: false

                if (!isScreenInteractive) {
                    AdhanWakeLock.acquireScreenWake(context, timeoutMs = 45_000L)
                }

                // If screen is unlocked (Android doesn't auto-launch fullScreenIntent when interactive),
                // safely attempt launching AdhanAlertActivity if allowed by the OS (no invalid ActivityOptions bundle).
                if (isScreenInteractive && !isKeyguardLocked) {
                    runCatching { context.startActivity(fullScreenIntent) }
                        .onFailure { runCatching { fullScreenPending.send() } }
                }
            }
        }
    }
}

class AdhanStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AdhanPlaybackService.stopAdhan(context.applicationContext)
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = runCatching {
                    SettingsRepository(appCtx).getSettingsSnapshot()
                }.getOrNull()
                if (settings != null) {
                    AdhanAlarmScheduler.scheduleNextPrayerAlarm(appCtx, settings)
                }
                runCatching { com.example.dhikr.DhikrReminderScheduler.rescheduleIfEnabled(appCtx) }
                runCatching { PrayerWidgetUpdater.updateAllWidgets(appCtx) }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}
