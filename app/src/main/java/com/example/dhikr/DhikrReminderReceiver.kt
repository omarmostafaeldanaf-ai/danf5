package com.example.dhikr

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.adhan.AdhanWakeLock
import com.example.data.model.DhikrAdvanceResult
import com.example.data.model.DhikrReminderConfig
import com.example.data.model.DhikrReminderEngine
import com.example.data.model.DhikrReminderMode
import com.example.data.model.toArabicDigits
import com.example.ui.components.AppRoutes
import java.util.Calendar

class DhikrReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        when (intent.action) {
            ACTION_PAUSE_DHIKR_REMINDERS -> {
                DhikrPlaybackService.stopSpeaking(appCtx)
                DhikrReminderScheduler.cancel(appCtx)
                runCatching {
                    val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.cancel(NOTIFICATION_ID)
                }
                return
            }
            ACTION_NEXT_DHIKR_NOW -> {
                triggerReminderInternal(appCtx, isManualPreview = true)
                return
            }
            else -> {
                triggerReminderInternal(appCtx, isManualPreview = false)
            }
        }
    }

    companion object {
        const val CHANNEL_ID_SOUND = "aldanaf_dhikr_reminder_sound_v1"
        const val CHANNEL_ID_SILENT = "aldanaf_dhikr_reminder_silent_v1"
        const val NOTIFICATION_ID = 7105
        const val ACTION_PAUSE_DHIKR_REMINDERS = "com.example.dhikr.ACTION_PAUSE_REMINDERS"
        const val ACTION_NEXT_DHIKR_NOW = "com.example.dhikr.ACTION_NEXT_NOW"

        fun triggerReminderInternal(
            context: Context,
            isManualPreview: Boolean,
            nowMillis: Long = System.currentTimeMillis()
        ): DhikrAdvanceResult? {
            val appCtx = context.applicationContext
            val config = DhikrReminderStore.load(appCtx)

            if (!isManualPreview && !config.isEnabled) {
                return null
            }

            if (!isManualPreview && config.quietHoursEnabled) {
                val currentHour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
                if (DhikrReminderEngine.isInQuietHours(currentHour, config.quietStartHour, config.quietEndHour)) {
                    DhikrReminderScheduler.scheduleNext(appCtx, config, nowMillis)
                    return null
                }
            }

            val advance = DhikrReminderEngine.fireAndAdvance(config, nowMillis)
            val updated = DhikrReminderStore.save(appCtx, advance.updatedConfig)

            postDhikrNotification(
                context = appCtx,
                config = updated,
                result = advance,
                isManualPreview = isManualPreview
            )

            if (updated.voiceEnabled || isManualPreview) {
                AdhanWakeLock.acquireCpuWake(appCtx, timeoutMs = 60_000L)
                DhikrPlaybackService.startSpeaking(
                    context = appCtx,
                    phraseId = advance.phraseToDisplay.id,
                    phraseTitle = advance.phraseToDisplay.shortTitleAr,
                    phraseText = advance.phraseToDisplay.textAr,
                    delayMillis = if (updated.soundEnabled) 450L else 0L
                )
            }

            if (updated.isEnabled) {
                DhikrReminderScheduler.scheduleNext(appCtx, updated, nowMillis)
            }

            return advance
        }

        fun postDhikrNotification(
            context: Context,
            config: DhikrReminderConfig,
            result: DhikrAdvanceResult,
            isManualPreview: Boolean = false
        ) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val useSound = config.soundEnabled
            val channelId = if (useSound) CHANNEL_ID_SOUND else CHANNEL_ID_SILENT

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    if (useSound) {
                        context.getString(R.string.dhikr_channel_name)
                    } else {
                        context.getString(R.string.dhikr_silent_channel_name)
                    },
                    if (useSound) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.dhikr_channel_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(useSound)
                    if (!useSound) {
                        setSound(null, null)
                    }
                }
                nm.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, AppRoutes.DHIKR_REMINDER)
            }
            val openPending = PendingIntent.getActivity(
                context,
                7110,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val nextIntent = Intent(context, DhikrReminderReceiver::class.java).apply {
                action = ACTION_NEXT_DHIKR_NOW
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                7111,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val pauseIntent = Intent(context, DhikrReminderReceiver::class.java).apply {
                action = ACTION_PAUSE_DHIKR_REMINDERS
            }
            val pausePending = PendingIntent.getBroadcast(
                context,
                7112,
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val phrase = result.phraseToDisplay
            val intervalSummary = DhikrReminderEngine.formatIntervalAr(config.safeIntervalMinutes)
            val title = buildString {
                if (isManualPreview) append("معاينة الذكر • ")
                append(phrase.shortTitleAr)
                if (config.mode == DhikrReminderMode.SEQUENCE && result.totalStepsInMode > 1) {
                    append(" (${(result.displayedStepIndex + 1).toArabicDigits()} من ${result.totalStepsInMode.toArabicDigits()})")
                }
            }
            val subText = buildString {
                if (config.mode == DhikrReminderMode.SEQUENCE) {
                    append("التناوب الدوري • $intervalSummary")
                } else {
                    append("تذكير الذكر • $intervalSummary")
                }
                if (phrase.audioReciterAr.isNotBlank()) {
                    append(" • بصوت ${phrase.audioReciterAr}")
                }
            }

            val bodyText = if (phrase.virtueAr.isNotBlank()) {
                "${phrase.textAr}\n— ${phrase.virtueAr}"
            } else {
                phrase.textAr
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_adhan_notification)
                .setContentTitle(title)
                .setContentText(phrase.textAr)
                .setSubText(subText)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(bodyText)
                        .setBigContentTitle(title)
                )
                .setPriority(if (useSound) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openPending)
                .addAction(0, context.getString(R.string.dhikr_action_next), nextPending)

            if (config.isEnabled) {
                builder.addAction(0, context.getString(R.string.dhikr_action_pause), pausePending)
            }

            runCatching {
                nm.notify(NOTIFICATION_ID, builder.build())
            }
        }
    }
}
