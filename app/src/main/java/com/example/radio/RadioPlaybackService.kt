package com.example.radio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.MainActivity
import com.example.R
import com.example.audio.ExoPlayerHelper
import com.example.data.model.BUILTIN_RADIO_STATIONS
import com.example.data.model.RadioStation
import com.example.widget.PrayerWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RadioPlayerState(
    val currentStation: RadioStation = BUILTIN_RADIO_STATIONS.first(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val errorMessage: String? = null,
    val sleepMinutesRemaining: Int? = null
)

object RadioController {
    private val _state = MutableStateFlow(RadioPlayerState())
    val state: StateFlow<RadioPlayerState> = _state.asStateFlow()

    internal fun updateState(transform: (RadioPlayerState) -> RadioPlayerState) {
        _state.update(transform)
    }

    fun selectStationWithoutPlaying(station: RadioStation) {
        _state.update { it.copy(currentStation = station, errorMessage = null) }
    }
}

class RadioPlaybackService : Service() {

    private var exoPlayer: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var sleepTickRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                cancelSleepTimer()
                stopPlayer()
                RadioController.updateState {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = null,
                        sleepMinutesRemaining = null
                    )
                }
                PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_PAUSE -> {
                exoPlayer?.pause()
                RadioController.updateState { it.copy(isPlaying = false, isBuffering = false) }
                updateNotification(isPlaying = false)
                PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this)
            }

            ACTION_RESUME -> {
                val current = RadioController.state.value.currentStation
                startForegroundWithNotification(station = current, isPlaying = true, isBuffering = true)
                startStationStream(current)
            }

            ACTION_SET_SLEEP_TIMER -> {
                val minutes = intent.getIntExtra(EXTRA_SLEEP_MINUTES, 0)
                setSleepTimer(minutes)
            }

            ACTION_PLAY_STATION -> {
                val fallback = BUILTIN_RADIO_STATIONS.first()
                val station = RadioStation(
                    id = intent.getStringExtra(EXTRA_STATION_ID) ?: fallback.id,
                    nameAr = intent.getStringExtra(EXTRA_STATION_NAME) ?: fallback.nameAr,
                    subtitleAr = intent.getStringExtra(EXTRA_STATION_SUBTITLE) ?: fallback.subtitleAr,
                    streamUrl = intent.getStringExtra(EXTRA_STREAM_URL) ?: fallback.streamUrl,
                    backupUrl = intent.getStringExtra(EXTRA_BACKUP_URL).orEmpty(),
                    extraBackupUrls = intent.getStringArrayListExtra(EXTRA_EXTRA_BACKUP_URLS) ?: emptyList(),
                    playlistBaseUrl = intent.getStringExtra(EXTRA_PLAYLIST_BASE_URL).orEmpty()
                )
                startStationStream(station)
            }
        }
        return START_NOT_STICKY
    }

    private fun startStationStream(station: RadioStation) {
        stopPlayer()
        RadioController.updateState {
            it.copy(
                currentStation = station,
                isPlaying = false,
                isBuffering = true,
                errorMessage = null
            )
        }
        startForegroundWithNotification(station = station, isPlaying = true, isBuffering = true)
        PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this)

        val playlistBase = station.playlistBaseUrl.trim()
        val candidates = (listOf(station.streamUrl, station.backupUrl) + station.extraBackupUrls)
            .filter { it.isNotBlank() }
            .distinct()

        if (playlistBase.isBlank() && candidates.isEmpty()) {
            RadioController.updateState {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "لا يوجد رابط بث متاح لهذه الإذاعة"
                )
            }
            updateNotification(isPlaying = false)
            return
        }

        var idx = 0

        val player = ExoPlayerHelper.buildAudioPlayer(
            context = this,
            usage = C.USAGE_MEDIA,
            handleAudioFocus = true,
            networkWakeLock = true
        )
        exoPlayer = player

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        RadioController.updateState { it.copy(isBuffering = true) }
                        PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this@RadioPlaybackService)
                    }
                    Player.STATE_READY -> {
                        RadioController.updateState {
                            it.copy(
                                isBuffering = false,
                                isPlaying = player.playWhenReady,
                                errorMessage = null
                            )
                        }
                        updateNotification(isPlaying = player.playWhenReady)
                        PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this@RadioPlaybackService)
                    }
                    Player.STATE_ENDED -> {
                        RadioController.updateState { it.copy(isPlaying = false, isBuffering = false) }
                        updateNotification(isPlaying = false)
                        PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this@RadioPlaybackService)
                    }
                    Player.STATE_IDLE -> Unit
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                RadioController.updateState {
                    it.copy(
                        isPlaying = isPlaying,
                        isBuffering = if (isPlaying) false else it.isBuffering
                    )
                }
                updateNotification(isPlaying = isPlaying)
                PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this@RadioPlaybackService)
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Stream error on candidate[$idx]=${candidates.getOrNull(idx)}", error)
                if (playlistBase.isNotBlank()) {
                    RadioController.updateState {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "تعذر الاتصال بالبث حالياً، يرجى التحقق من الإنترنت"
                        )
                    }
                    updateNotification(isPlaying = false)
                    PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this@RadioPlaybackService)
                    return
                }
                idx++
                if (idx < candidates.size) {
                    player.setMediaItem(MediaItem.fromUri(candidates[idx]))
                    player.prepare()
                    player.playWhenReady = true
                } else {
                    RadioController.updateState {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "تعذر الاتصال بالبث حالياً، يرجى التحقق من الإنترنت أو تجربة إذاعة أخرى"
                        )
                    }
                    updateNotification(isPlaying = false)
                    PrayerWidgetUpdater.enqueueRadioWidgetRefresh(this@RadioPlaybackService)
                }
            }
        })

        if (playlistBase.isNotBlank()) {
            val normalizedBase = if (playlistBase.endsWith("/")) playlistBase else "$playlistBase/"
            val items = (1..114).map { num ->
                val file = num.toString().padStart(3, '0') + ".mp3"
                MediaItem.fromUri(normalizedBase + file)
            }
            val startIdx = ((System.currentTimeMillis() / 360_000L) % 114L).toInt().coerceIn(0, 113)
            player.repeatMode = Player.REPEAT_MODE_ALL
            player.setMediaItems(items, startIdx, 0L)
        } else {
            player.setMediaItem(MediaItem.fromUri(candidates.first()))
        }
        player.prepare()
        player.playWhenReady = true
    }

    private fun setSleepTimer(minutes: Int) {
        cancelSleepTimer()
        if (minutes <= 0) {
            RadioController.updateState { it.copy(sleepMinutesRemaining = null) }
            return
        }
        var remaining = minutes
        RadioController.updateState { it.copy(sleepMinutesRemaining = remaining) }
        val tick = object : Runnable {
            override fun run() {
                remaining -= 1
                if (remaining <= 0) {
                    stopRadio(this@RadioPlaybackService)
                } else {
                    RadioController.updateState { it.copy(sleepMinutesRemaining = remaining) }
                    handler.postDelayed(this, 60_000L)
                }
            }
        }
        sleepTickRunnable = tick
        handler.postDelayed(tick, 60_000L)
    }

    private fun cancelSleepTimer() {
        sleepTickRunnable?.let { handler.removeCallbacks(it) }
        sleepTickRunnable = null
    }

    private fun startForegroundWithNotification(
        station: RadioStation,
        isPlaying: Boolean,
        isBuffering: Boolean
    ) {
        ensureNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(station, isPlaying, isBuffering))
    }

    private fun updateNotification(isPlaying: Boolean) {
        val state = RadioController.state.value
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(state.currentStation, isPlaying, state.isBuffering))
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.radio_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        station: RadioStation,
        isPlaying: Boolean,
        isBuffering: Boolean
    ): android.app.Notification {
        val playPauseIntent = Intent(this, RadioPlaybackService::class.java).apply {
            action = if (isPlaying) ACTION_PAUSE else ACTION_RESUME
        }
        val playPausePendingIntent = if (!isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(
                this,
                8102,
                playPauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getService(
                this,
                8102,
                playPauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_adhan_notification)
            .setContentTitle(station.nameAr)
            .setContentText(
                when {
                    isBuffering -> "جاري الاتصال بالبث المباشر..."
                    isPlaying -> "البث المباشر قيد التشغيل"
                    else -> "البث متوقف مؤقتاً"
                }
            )
            .setOngoing(isPlaying || isBuffering)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    8101,
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .addAction(
                0,
                if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                playPausePendingIntent
            )
            .addAction(
                0,
                "إغلاق",
                PendingIntent.getService(
                    this,
                    8103,
                    Intent(this, RadioPlaybackService::class.java).apply {
                        action = ACTION_STOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()
    }

    private fun stopPlayer() {
        runCatching {
            exoPlayer?.stop()
            exoPlayer?.release()
        }
        exoPlayer = null
    }

    override fun onDestroy() {
        cancelSleepTimer()
        stopPlayer()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "RadioPlaybackService"
        const val ACTION_PLAY_STATION = "com.example.radio.ACTION_PLAY_STATION"
        const val ACTION_PAUSE = "com.example.radio.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.radio.ACTION_RESUME"
        const val ACTION_STOP = "com.example.radio.ACTION_STOP"
        const val ACTION_SET_SLEEP_TIMER = "com.example.radio.ACTION_SET_SLEEP_TIMER"

        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_STATION_NAME = "extra_station_name"
        const val EXTRA_STATION_SUBTITLE = "extra_station_subtitle"
        const val EXTRA_STREAM_URL = "extra_stream_url"
        const val EXTRA_BACKUP_URL = "extra_backup_url"
        const val EXTRA_EXTRA_BACKUP_URLS = "extra_extra_backup_urls"
        const val EXTRA_PLAYLIST_BASE_URL = "extra_playlist_base_url"
        const val EXTRA_SLEEP_MINUTES = "extra_sleep_minutes"

        private const val CHANNEL_ID = "aldanaf_quran_radio"
        private const val NOTIFICATION_ID = 7020

        fun playStation(context: Context, station: RadioStation) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_PLAY_STATION
                putExtra(EXTRA_STATION_ID, station.id)
                putExtra(EXTRA_STATION_NAME, station.nameAr)
                putExtra(EXTRA_STATION_SUBTITLE, station.subtitleAr)
                putExtra(EXTRA_STREAM_URL, station.streamUrl)
                putExtra(EXTRA_BACKUP_URL, station.backupUrl)
                putStringArrayListExtra(EXTRA_EXTRA_BACKUP_URLS, ArrayList(station.extraBackupUrls))
                putExtra(EXTRA_PLAYLIST_BASE_URL, station.playlistBaseUrl)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun togglePauseResume(context: Context, currentlyPlaying: Boolean) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = if (currentlyPlaying) ACTION_PAUSE else ACTION_RESUME
            }
            if (currentlyPlaying) {
                runCatching { context.startService(intent) }
            } else {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun setSleepTimer(context: Context, minutes: Int) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_SET_SLEEP_TIMER
                putExtra(EXTRA_SLEEP_MINUTES, minutes)
            }
            runCatching { context.startService(intent) }
        }

        fun stopRadio(context: Context) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
