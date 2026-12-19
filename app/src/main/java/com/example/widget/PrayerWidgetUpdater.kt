package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DailyPrayerWidgetWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        PrayerWidgetUpdater.updateAllWidgets(applicationContext)
        PrayerWidgetUpdater.scheduleMidnightRefresh(applicationContext)
        return Result.success()
    }
}

class WidgetDailyRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PrayerWidgetUpdater.updateAllWidgets(context)
                PrayerWidgetUpdater.scheduleMidnightRefresh(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

object PrayerWidgetUpdater {

    private const val PERIODIC_WORK_NAME = "aldanaf_daily_widget_refresh"
    private const val IMMEDIATE_WORK_NAME = "aldanaf_immediate_widget_refresh"
    private const val REQUEST_CODE_MIDNIGHT = 5820

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val radioUpdateMutex = Mutex()

    suspend fun updateAllWidgets(context: Context) {
        runCatching {
            val widget = PrayerTimesWidget()
            val ids = GlanceAppWidgetManager(context).getGlanceIds(PrayerTimesWidget::class.java)
            for (glanceId in ids) {
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[PrayerTimesWidget.KEY_REVISION] =
                        (prefs[PrayerTimesWidget.KEY_REVISION] ?: 0) + 1
                }
                widget.update(context, glanceId)
            }
        }
        updateRadioWidgets(context)
    }

    suspend fun updateRadioWidgets(context: Context) {
        radioUpdateMutex.withLock {
            runCatching {
                val widget = RadioWidget()
                val ids = GlanceAppWidgetManager(context).getGlanceIds(RadioWidget::class.java)
                for (glanceId in ids) {
                    updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[RadioWidget.KEY_REVISION] =
                            (prefs[RadioWidget.KEY_REVISION] ?: 0) + 1
                    }
                    widget.update(context, glanceId)
                }
            }
        }
    }

    fun enqueueRadioWidgetRefresh(context: Context) {
        val appContext = context.applicationContext
        widgetScope.launch {
            updateRadioWidgets(appContext)
        }
    }

    fun enqueueImmediateUpdate(context: Context) {
        runCatching {
            val req = OneTimeWorkRequestBuilder<DailyPrayerWidgetWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }

    fun scheduleDailyUpdates(context: Context) {
        runCatching {
            val periodic = PeriodicWorkRequestBuilder<DailyPrayerWidgetWorker>(
                6,
                TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )
        }
        scheduleMidnightRefresh(context)
    }

    fun scheduleMidnightRefresh(context: Context) {
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val midnightCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 1)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val intent = Intent(context, WidgetDailyRefreshReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_MIDNIGHT,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.set(AlarmManager.RTC, midnightCal.timeInMillis, pending)
        }
    }
}
