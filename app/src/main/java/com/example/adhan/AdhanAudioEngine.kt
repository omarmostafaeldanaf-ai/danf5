package com.example.adhan

import android.content.Context
import android.media.AudioAttributes as AndroidAudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.audio.ExoPlayerHelper
import com.example.data.model.FAMOUS_SHEIKHS
import com.example.data.model.SheikhMuezzin
import com.example.radio.RadioController
import com.example.radio.RadioPlaybackService

/**
 * Centralized, crash-proof audio engine for Adhan playback.
 * Runs all player operations strictly on the Main Looper and guarantees
 * instant local MP3 fallback if network, ExoPlayer, or foreground service fails.
 */
object AdhanAudioEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var exoPlayer: ExoPlayer? = null
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var streamTimeoutRunnable: Runnable? = null
    private var completionCallback: (() -> Unit)? = null

    @Volatile
    var isSessionActive: Boolean = false
        private set

    @Volatile
    var currentPlayingSheikhId: String? = null
        private set

    @Volatile
    var currentPlayingRawResId: Int? = null
        private set

    fun markSessionStarting() {
        isSessionActive = true
    }

    fun play(
        context: Context,
        sheikhId: String,
        onSessionEnded: (() -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val resolvedSheikh = FAMOUS_SHEIKHS.firstOrNull { it.id == sheikhId } ?: FAMOUS_SHEIKHS.first()
        isSessionActive = true
        currentPlayingSheikhId = resolvedSheikh.id
        currentPlayingRawResId = resolvedSheikh.localRawResId
        mainHandler.post {
            playOnMainThread(appCtx, resolvedSheikh.id, onSessionEnded)
        }
    }

    fun stop(context: Context? = null) {
        isSessionActive = false
        currentPlayingSheikhId = null
        currentPlayingRawResId = null
        mainHandler.post {
            stopOnMainThread(context?.applicationContext)
        }
    }

    private fun playOnMainThread(
        appCtx: Context,
        sheikhId: String,
        onSessionEnded: (() -> Unit)?
    ) {
        cancelTimeout()
        releasePlayersOnly()
        completionCallback = onSessionEnded

        val radioState = RadioController.state.value
        if (radioState.isPlaying || radioState.isBuffering) {
            runCatching { RadioPlaybackService.stopRadio(appCtx) }
        }

        val sheikh = FAMOUS_SHEIKHS.firstOrNull { it.id == sheikhId } ?: FAMOUS_SHEIKHS.first()
        currentPlayingSheikhId = sheikh.id
        currentPlayingRawResId = sheikh.localRawResId
        val audioUsage = resolveAudioUsage(appCtx)

        // Play the selected Sheikh's bundled local recording first for instant, 100% distinct playback
        // regardless of lock-screen background network restrictions or ISP buffering delays.
        if (playRawResource(appCtx, sheikh.localRawResId, audioUsage)) {
            return
        }

        if (sheikh.localRawResId != R.raw.adhan_fallback &&
            playRawResource(appCtx, R.raw.adhan_fallback, audioUsage)
        ) {
            return
        }

        if (isNetworkAvailable(appCtx)) {
            val candidates = listOf(sheikh.audioUrl, sheikh.backupAudioUrl)
                .filter { it.isNotBlank() }
                .distinct()
            if (candidates.isNotEmpty() && startStreamingFallback(appCtx, candidates, audioUsage)) {
                return
            }
        }

        playSystemAlarmRingtoneFallback(appCtx)
    }

    private fun startStreamingFallback(
        appCtx: Context,
        candidates: List<String>,
        audioUsage: Int
    ): Boolean {
        return runCatching {
            var candidateIndex = 0
            var hasStartedAudio = false

            val player = ExoPlayerHelper.buildAudioPlayer(
                context = appCtx,
                usage = audioUsage,
                handleAudioFocus = true,
                networkWakeLock = false
            )
            exoPlayer = player

            val watchdog = Runnable {
                if (!hasStartedAudio && isSessionActive) {
                    playSystemAlarmRingtoneFallback(appCtx)
                }
            }
            streamTimeoutRunnable = watchdog
            mainHandler.postDelayed(watchdog, 6_000L)

            player.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) {
                        hasStartedAudio = true
                        cancelTimeout()
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        finishSession()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (!hasStartedAudio && isSessionActive) {
                        candidateIndex++
                        if (candidateIndex < candidates.size) {
                            runCatching {
                                player.setMediaItem(MediaItem.fromUri(candidates[candidateIndex]))
                                player.prepare()
                                player.playWhenReady = true
                            }.onFailure {
                                hasStartedAudio = true
                                cancelTimeout()
                                playSystemAlarmRingtoneFallback(appCtx)
                            }
                        } else {
                            hasStartedAudio = true
                            cancelTimeout()
                            playSystemAlarmRingtoneFallback(appCtx)
                        }
                    }
                }
            })

            player.setMediaItem(MediaItem.fromUri(candidates[0]))
            player.prepare()
            player.playWhenReady = true
            true
        }.getOrDefault(false)
    }

    private fun playRawResource(appCtx: Context, rawResId: Int, audioUsage: Int): Boolean {
        if (!isSessionActive) return false
        cancelTimeout()
        releasePlayersOnly()

        val startedMp = runCatching {
            val afd = appCtx.resources.openRawResourceFd(rawResId) ?: return@runCatching false
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(
                    AndroidAudioAttributes.Builder()
                        .setUsage(
                            if (audioUsage == C.USAGE_MEDIA) {
                                AndroidAudioAttributes.USAGE_MEDIA
                            } else {
                                AndroidAudioAttributes.USAGE_ALARM
                            }
                        )
                        .setContentType(AndroidAudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } finally {
                runCatching { afd.close() }
            }
            mp.setOnCompletionListener { finishSession() }
            mp.setOnErrorListener { _, _, _ ->
                if (rawResId != R.raw.adhan_fallback) {
                    if (!playRawResource(appCtx, R.raw.adhan_fallback, audioUsage)) {
                        playSystemAlarmRingtoneFallback(appCtx)
                    }
                } else {
                    playSystemAlarmRingtoneFallback(appCtx)
                }
                true
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            true
        }.getOrDefault(false)

        if (startedMp) return true

        val startedExoRaw = runCatching {
            val player = ExoPlayerHelper.buildAudioPlayer(
                context = appCtx,
                usage = audioUsage,
                handleAudioFocus = true,
                networkWakeLock = false
            )
            exoPlayer = player
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        finishSession()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (rawResId != R.raw.adhan_fallback) {
                        if (!playRawResource(appCtx, R.raw.adhan_fallback, audioUsage)) {
                            playSystemAlarmRingtoneFallback(appCtx)
                        }
                    } else {
                        playSystemAlarmRingtoneFallback(appCtx)
                    }
                }
            })
            player.setMediaItem(MediaItem.fromUri(ExoPlayerHelper.rawResourceUri(rawResId)))
            player.prepare()
            player.playWhenReady = true
            true
        }.getOrDefault(false)

        return startedExoRaw
    }

    private fun playSystemAlarmRingtoneFallback(appCtx: Context) {
        releasePlayersOnly()
        val started = runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(appCtx, uri) ?: return@runCatching false
            ringtone.play()
            fallbackRingtone = ringtone
            true
        }.getOrDefault(false)

        if (!started) {
            finishSession()
        }
    }

    private fun finishSession() {
        isSessionActive = false
        cancelTimeout()
        releasePlayersOnly()
        val cb = completionCallback
        completionCallback = null
        runCatching { cb?.invoke() }
    }

    private fun stopOnMainThread(appCtx: Context?) {
        cancelTimeout()
        releasePlayersOnly()
        completionCallback = null
        if (appCtx != null) {
            AdhanWakeLock.releaseCpuWake()
            AdhanWakeLock.releaseScreenWake()
        }
    }

    private fun releasePlayersOnly() {
        runCatching {
            exoPlayer?.stop()
            exoPlayer?.release()
        }
        exoPlayer = null

        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
            mediaPlayer?.release()
        }
        mediaPlayer = null

        runCatching {
            fallbackRingtone?.stop()
        }
        fallbackRingtone = null
    }

    private fun cancelTimeout() {
        streamTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        streamTimeoutRunnable = null
    }

    private fun resolveAudioUsage(context: Context): Int {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val alarmVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val musicVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (alarmVol == 0 && musicVol > 0) C.USAGE_MEDIA else C.USAGE_ALARM
        }.getOrDefault(C.USAGE_ALARM)
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }
}
