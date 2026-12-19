package com.example.adhan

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
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.FAMOUS_SHEIKHS

class AdhanPlaybackService : Service() {

    private var hasEnteredForeground = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                isServiceRunning = false
                AdhanAudioEngine.stop(this)
                cancelAlertNotification(this)
                if (hasEnteredForeground) {
                    runCatching {
                        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    }
                    hasEnteredForeground = false
                }
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_PLAY -> {
                val sheikhId = intent.getStringExtra(EXTRA_SHEIKH_ID) ?: "mulla"
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
                val sheikh = FAMOUS_SHEIKHS.firstOrNull { it.id == sheikhId } ?: FAMOUS_SHEIKHS.first()

                val fgStarted = tryStartForegroundNotification(prayerName, sheikh.nameAr)
                if (!AdhanAudioEngine.isSessionActive) {
                    isServiceRunning = false
                    if (fgStarted) {
                        runCatching {
                            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        }
                        hasEnteredForeground = false
                    }
                    stopSelf()
                    return START_NOT_STICKY
                }

                isServiceRunning = fgStarted

                // Play audio cleanly via AdhanAudioEngine whether FGS succeeded or fell back in-process
                AdhanAudioEngine.play(
                    context = applicationContext,
                    sheikhId = sheikhId,
                    onSessionEnded = {
                        if (fgStarted) {
                            stopAdhan(applicationContext)
                        } else {
                            AdhanWakeLock.releaseCpuWake()
                        }
                    }
                )

                if (!fgStarted) {
                    stopSelf()
                }
                return START_NOT_STICKY
            }

            else -> {
                isServiceRunning = false
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    private fun tryStartForegroundNotification(prayerName: String, sheikhName: String): Boolean {
        return runCatching {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.adhan_service_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                )
                manager.createNotificationChannel(channel)
            }

            val stopIntent = Intent(this, AdhanStopReceiver::class.java)
            val stopPending = PendingIntent.getBroadcast(
                this,
                901,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_adhan_notification)
                .setContentTitle("أذان $prayerName")
                .setContentText("بصوت $sheikhName")
                .setOngoing(true)
                .addAction(0, getString(R.string.adhan_stop), stopPending)
                .build()

            val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgType)
            hasEnteredForeground = true
            true
        }.getOrDefault(false)
    }

    override fun onDestroy() {
        isServiceRunning = false
        hasEnteredForeground = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.example.adhan.ACTION_PLAY"
        const val ACTION_STOP = "com.example.adhan.ACTION_STOP"
        const val EXTRA_SHEIKH_ID = "extra_sheikh_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        private const val CHANNEL_ID = "aldanaf_adhan_playback_v2"
        private const val NOTIFICATION_ID = 7001

        @Volatile
        var isServiceRunning: Boolean = false
            private set

        val isSessionActive: Boolean
            get() = AdhanAudioEngine.isSessionActive

        fun startAdhan(context: Context, sheikhId: String, prayerName: String): Boolean {
            val appCtx = context.applicationContext
            AdhanAudioEngine.markSessionStarting()
            val intent = Intent(appCtx, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_SHEIKH_ID, sheikhId)
                putExtra(EXTRA_PRAYER_NAME, prayerName)
            }
            val startedFgs = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ContextCompat.startForegroundService(appCtx, intent)
                } else {
                    appCtx.startService(intent)
                }
                true
            }.getOrDefault(false)

            if (!startedFgs) {
                AdhanAudioEngine.play(appCtx, sheikhId)
            }
            return startedFgs
        }

        fun playDirect(context: Context, sheikhId: String) {
            AdhanAudioEngine.play(context.applicationContext, sheikhId)
        }

        fun stopAdhan(context: Context) {
            val appCtx = context.applicationContext
            AdhanAudioEngine.stop(appCtx)
            cancelAlertNotification(appCtx)
            if (isServiceRunning) {
                val stopIntent = Intent(appCtx, AdhanPlaybackService::class.java).apply {
                    action = ACTION_STOP
                }
                runCatching { appCtx.startService(stopIntent) }.onFailure {
                    runCatching { appCtx.stopService(Intent(appCtx, AdhanPlaybackService::class.java)) }
                }
            }
        }

        fun cancelAlertNotification(context: Context) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(AdhanAlarmReceiver.ALERT_NOTIFICATION_ID)
                nm.cancel(NOTIFICATION_ID)
            }
        }
    }
}
