package com.example.dhikr

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.adhan.AdhanAlarmScheduler
import com.example.data.model.DhikrReminderConfig
import com.example.data.model.DhikrReminderEngine

object DhikrReminderScheduler {

    private const val REQUEST_CODE_DHIKR_REMINDER = 5501

    fun canScheduleExact(context: Context): Boolean = AdhanAlarmScheduler.canScheduleExact(context)

    fun scheduleNext(
        context: Context,
        config: DhikrReminderConfig = DhikrReminderStore.load(context),
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val appCtx = context.applicationContext
        val alarmManager = runCatching {
            appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        }.getOrNull()

        if (alarmManager != null) {
            cancelExistingAlarm(appCtx, alarmManager)
        }

        if (!config.isEnabled) {
            DhikrReminderStore.save(appCtx, config.copy(nextTriggerAtMillis = 0L))
            return false
        }

        val triggerAtMillis = DhikrReminderEngine.computeNextTriggerMillis(config, nowMillis)
        DhikrReminderStore.save(appCtx, config.copy(nextTriggerAtMillis = triggerAtMillis))

        if (alarmManager == null) return false

        val intent = Intent(appCtx, DhikrReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            appCtx,
            REQUEST_CODE_DHIKR_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExact(appCtx)) {
            val exactSet = runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending
                )
                true
            }.getOrDefault(false)
            if (exactSet) return true
        }

        val idleSet = runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pending
            )
            true
        }.getOrDefault(false)
        if (idleSet) return true

        return runCatching {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            true
        }.getOrDefault(false)
    }

    fun cancel(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = runCatching {
            appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        }.getOrNull()
        if (alarmManager != null) {
            cancelExistingAlarm(appCtx, alarmManager)
        }
        DhikrReminderStore.update(appCtx) { current ->
            current.copy(isEnabled = false, nextTriggerAtMillis = 0L)
        }
    }

    fun rescheduleIfEnabled(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val current = DhikrReminderStore.load(context)
        return if (current.isEnabled) {
            scheduleNext(context, current, nowMillis)
        } else {
            false
        }
    }

    private fun cancelExistingAlarm(context: Context, alarmManager: AlarmManager) {
        runCatching {
            val intent = Intent(context, DhikrReminderReceiver::class.java)
            val existing = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_DHIKR_REMINDER,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }
}
