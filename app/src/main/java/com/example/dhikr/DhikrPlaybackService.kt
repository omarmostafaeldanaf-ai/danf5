package com.example.dhikr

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
import com.example.adhan.AdhanWakeLock

class DhikrPlaybackService : Service() {

    private var hasEnteredForeground = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                isServiceRunning = false
                DhikrAudioPlayer.stop(applicationContext)
                exitForegroundAndStop()
                return START_NOT_STICKY
            }

            ACTION_SPEAK -> {
                val phraseId = intent.getStringExtra(EXTRA_PHRASE_ID).orEmpty()
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "تذكير الذكر"
                val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
                val delayMs = intent.getLongExtra(EXTRA_DELAY_MS, 0L)
                val resolvedPhrase = resolvePhrase(phraseId, title, text)
                if (resolvedPhrase == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                val subtitle = if (resolvedPhrase.audioReciterAr.isNotBlank()) {
                    "بصوت ${resolvedPhrase.audioReciterAr}"
                } else {
                    resolvedPhrase.textAr
                }
                val fgStarted = tryStartForeground(title, subtitle)
                isServiceRunning = fgStarted

                DhikrAudioPlayer.playPhrase(
                    context = applicationContext,
                    phrase = resolvedPhrase,
                    delayMillis = delayMs,
                    onFinished = {
                        if (fgStarted) {
                            stopSpeaking(applicationContext)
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

    private fun resolvePhrase(
        phraseId: String,
        title: String,
        text: String
    ): com.example.data.model.DhikrReminderPhrase? {
        if (phraseId.isNotBlank()) {
            DhikrReminderStore.load(applicationContext).findPhraseById(phraseId)?.let { return it }
        }
        if (text.isBlank()) return null
        return com.example.data.model.DhikrReminderPhrase(
            id = phraseId.ifBlank { "transient_${text.hashCode()}" },
            category = com.example.data.model.DhikrReminderCategory.CUSTOM,
            shortTitleAr = title,
            textAr = text,
            isCustom = true
        )
    }

    private fun tryStartForeground(title: String, text: String): Boolean {
        return runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.dhikr_service_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }

            val stopIntent = Intent(this, DhikrPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            val stopPending = PendingIntent.getService(
                this,
                7120,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_adhan_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setSilent(true)
                .addAction(0, getString(R.string.dhikr_voice_stop), stopPending)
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

    private fun exitForegroundAndStop() {
        if (hasEnteredForeground) {
            runCatching {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            }
            hasEnteredForeground = false
        }
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIFICATION_ID)
        }
        stopSelf()
    }

    override fun onDestroy() {
        isServiceRunning = false
        hasEnteredForeground = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_SPEAK = "com.example.dhikr.ACTION_SPEAK"
        const val ACTION_STOP = "com.example.dhikr.ACTION_STOP_SPEAK"
        const val EXTRA_PHRASE_ID = "extra_phrase_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_TEXT = "extra_text"
        const val EXTRA_DELAY_MS = "extra_delay_ms"
        private const val CHANNEL_ID = "aldanaf_dhikr_playback_v1"
        private const val NOTIFICATION_ID = 7106

        @Volatile
        var isServiceRunning: Boolean = false
            private set

        fun startSpeaking(
            context: Context,
            phraseId: String? = null,
            phraseTitle: String,
            phraseText: String,
            delayMillis: Long = 0L
        ): Boolean {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, DhikrPlaybackService::class.java).apply {
                action = ACTION_SPEAK
                if (!phraseId.isNullOrBlank()) putExtra(EXTRA_PHRASE_ID, phraseId)
                putExtra(EXTRA_TITLE, phraseTitle)
                putExtra(EXTRA_TEXT, phraseText)
                putExtra(EXTRA_DELAY_MS, delayMillis)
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
                val resolved = if (!phraseId.isNullOrBlank()) {
                    DhikrReminderStore.load(appCtx).findPhraseById(phraseId)
                } else {
                    null
                } ?: com.example.data.model.DhikrReminderPhrase(
                    id = phraseId ?: "transient_${phraseText.hashCode()}",
                    category = com.example.data.model.DhikrReminderCategory.CUSTOM,
                    shortTitleAr = phraseTitle,
                    textAr = phraseText,
                    isCustom = true
                )
                DhikrAudioPlayer.playPhrase(appCtx, resolved, delayMillis)
            }
            return startedFgs
        }

        fun stopSpeaking(context: Context) {
            val appCtx = context.applicationContext
            DhikrAudioPlayer.stop(appCtx)
            if (isServiceRunning) {
                val stopIntent = Intent(appCtx, DhikrPlaybackService::class.java).apply {
                    action = ACTION_STOP
                }
                runCatching { appCtx.startService(stopIntent) }.onFailure {
                    runCatching { appCtx.stopService(Intent(appCtx, DhikrPlaybackService::class.java)) }
                }
            }
        }
    }
}
