package com.example.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.model.AppSettings
import com.example.data.model.PrayerTimeEntry
import com.example.domain.PrayerTimesCalculator
import java.util.Calendar

object AdhanAlarmScheduler {

    private const val REQUEST_CODE_ADHAN = 4401
    private const val REQUEST_CODE_SHOW_CLOCK = 4402
    private const val REQUEST_CODE_TEST_ADHAN = 4403

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        }.getOrDefault(false)
    }

    fun scheduleNextPrayerAlarm(context: Context, settings: AppSettings): Boolean {
        val alarmManager = runCatching {
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        }.getOrNull() ?: return false

        cancelExistingAlarm(context, alarmManager)

        val now = System.currentTimeMillis()
        val cityTz = PrayerTimesCalculator.resolveTimeZone(settings.location)
        val today = Calendar.getInstance(cityTz).apply { timeInMillis = now }
        val todayPrayers = PrayerTimesCalculator.calculateDayPrayers(
            latitude = settings.location.latitude,
            longitude = settings.location.longitude,
            method = settings.calculationMethod,
            madhab = settings.madhab,
            calendar = today,
            nowMillis = now
        )

        var nextPrayer: PrayerTimeEntry? = todayPrayers.firstOrNull { entry ->
            entry.type.isAdhanPrayer &&
                settings.enabledAdhanPrayers.contains(entry.type.id) &&
                entry.epochMillis > now + 2_000L
        }

        if (nextPrayer == null) {
            val tomorrow = Calendar.getInstance(cityTz).apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val tomorrowPrayers = PrayerTimesCalculator.calculateDayPrayers(
                latitude = settings.location.latitude,
                longitude = settings.location.longitude,
                method = settings.calculationMethod,
                madhab = settings.madhab,
                calendar = tomorrow,
                nowMillis = now
            )
            nextPrayer = tomorrowPrayers.firstOrNull { entry ->
                entry.type.isAdhanPrayer && settings.enabledAdhanPrayers.contains(entry.type.id)
            }
        }

        if (nextPrayer == null) return false

        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_ID, nextPrayer.type.id)
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_NAME, nextPrayer.type.nameAr)
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_TIME_TEXT, nextPrayer.formatted12h())
            putExtra(AdhanAlarmReceiver.EXTRA_SHEIKH_ID, settings.selectedSheikhId)
            putExtra(AdhanAlarmReceiver.EXTRA_FULL_SCREEN, settings.fullScreenAdhanEnabled)
            putExtra(AdhanAlarmReceiver.EXTRA_IS_TEST, false)
        }
        val alarmPending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ADHAN,
            intent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return scheduleAlarmClockOrFallback(context, alarmManager, nextPrayer.epochMillis, alarmPending)
    }

    fun scheduleTestAlarmInSeconds(
        context: Context,
        settings: AppSettings,
        seconds: Int = 10
    ): Boolean {
        val alarmManager = runCatching {
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        }.getOrNull() ?: return false

        val triggerAt = System.currentTimeMillis() + seconds.coerceAtLeast(1) * 1000L

        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_ID, "test")
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_NAME, "تجربة الآذان")
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_TIME_TEXT, "اختبار التنبيه على شاشة القفل")
            putExtra(AdhanAlarmReceiver.EXTRA_SHEIKH_ID, settings.selectedSheikhId)
            putExtra(AdhanAlarmReceiver.EXTRA_FULL_SCREEN, true)
            putExtra(AdhanAlarmReceiver.EXTRA_IS_TEST, true)
        }
        val testPending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_TEST_ADHAN,
            intent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return scheduleAlarmClockOrFallback(context, alarmManager, triggerAt, testPending)
    }

    private fun scheduleAlarmClockOrFallback(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        operationPending: PendingIntent
    ): Boolean {
        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPending = PendingIntent.getActivity(
            context,
            REQUEST_CODE_SHOW_CLOCK,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExact(context)) {
            val alarmClockSet = runCatching {
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPending)
                alarmManager.setAlarmClock(info, operationPending)
                true
            }.getOrDefault(false)
            if (alarmClockSet) return true

            val exactIdleSet = runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operationPending
                )
                true
            }.getOrDefault(false)
            if (exactIdleSet) return true
        }

        val idleSet = runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                operationPending
            )
            true
        }.getOrDefault(false)
        if (idleSet) return true

        return runCatching {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, operationPending)
            true
        }.getOrDefault(false)
    }

    private fun cancelExistingAlarm(context: Context, alarmManager: AlarmManager) {
        runCatching {
            val intent = Intent(context, AdhanAlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_ADHAN,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}
