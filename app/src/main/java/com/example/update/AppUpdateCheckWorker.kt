package com.example.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppUpdateChecker
import com.example.data.local.AppUpdateInfo
import com.example.data.local.UpdateCheckResult
import java.util.concurrent.TimeUnit

class AppUpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val checker = AppUpdateChecker(applicationContext)
        return when (val result = checker.checkForUpdate()) {
            is UpdateCheckResult.UpdateAvailable -> {
                val info = result.info
                if (!checker.hasNotifiedVersion(info.versionCode)) {
                    val posted = showUpdateNotification(applicationContext, info)
                    if (posted) {
                        checker.markNotifiedVersion(info.versionCode)
                    }
                }
                Result.success()
            }
            UpdateCheckResult.UpToDate -> Result.success()
            is UpdateCheckResult.Failed -> Result.retry()
        }
    }

    private fun showUpdateNotification(context: Context, info: AppUpdateInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تحديثات التطبيق",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "إشعار عند توفر إصدار جديد من تطبيق الدنف"
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (info.releaseNotes.isNotBlank()) {
            "الإصدار ${info.versionName} متاح الآن: ${info.releaseNotes}"
        } else {
            "الإصدار ${info.versionName} (بناء ${info.versionCode}) متاح الآن للتحميل"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("يتوفر تحديث جديد لتطبيق الدنف")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    companion object {
        private const val WORK_NAME = "aldanaf_app_update_check"
        private const val CHANNEL_ID = "app_update_channel"
        private const val NOTIFICATION_ID = 7104

        fun schedule(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()

                val request = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(
                    12, TimeUnit.HOURS,
                    2, TimeUnit.HOURS
                )
                    .setConstraints(constraints)
                    .build()

                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
