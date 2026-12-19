package com.example.dhikr

import android.content.Context
import android.media.AudioAttributes as AndroidAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.adhan.AdhanWakeLock
import com.example.audio.ExoPlayerHelper
import com.example.data.model.DhikrReminderPhrase
import com.example.radio.RadioController
import com.example.radio.RadioPlaybackService
import java.io.File

/**
 * Plays periodic Dhikr aloud using real Sheikh MP3 recordings first
 * (bundled raw MP3s -> cached local MP3s -> remote Sheikh MP3 stream with background caching),
 * falling back seamlessly to Arabic TTS ([DhikrVoiceSpeaker]) only for custom phrases
 * or when offline with an uncached phrase.
 */
object DhikrAudioPlayer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var exoPlayer: ExoPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var streamWatchdogRunnable: Runnable? = null
    private var delayedPlayRunnable: Runnable? = null
    private var completionCallback: (() -> Unit)? = null

    @Volatile
    var isPlaying: Boolean = false
        private set

    @Volatile
    var activePhraseId: String? = null
        private set

    @Volatile
    var activeReciterName: String? = null
        private set

    fun playPhrase(
        context: Context,
        phrase: DhikrReminderPhrase,
        delayMillis: Long = 0L,
        onFinished: (() -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val source = DhikrAudioRepository.resolvePlaybackSource(appCtx, phrase)
        activePhraseId = phrase.id
        activeReciterName = when (source) {
            is DhikrAudioSource.BundledRaw -> source.reciterAr
            is DhikrAudioSource.CachedFile -> source.reciterAr
            is DhikrAudioSource.RemoteStream -> source.reciterAr
            DhikrAudioSource.TtsOnly -> null
        }

        if (source is DhikrAudioSource.TtsOnly) {
            isPlaying = false
            DhikrVoiceSpeaker.speak(
                context = appCtx,
                rawText = phrase.textAr,
                delayMillis = delayMillis,
                onFinished = onFinished
            )
            return
        }

        isPlaying = true
        mainHandler.post {
            stopPlayersOnly(appCtx)
            isPlaying = true
            activePhraseId = phrase.id
            activeReciterName = phrase.audioReciterAr
            completionCallback = onFinished

            val startRunnable = Runnable {
                delayedPlayRunnable = null
                startSourceOnMainThread(appCtx, phrase, source)
            }
            if (delayMillis > 0L) {
                delayedPlayRunnable = startRunnable
                mainHandler.postDelayed(startRunnable, delayMillis)
            } else {
                startRunnable.run()
            }
        }
    }

    fun stop(context: Context? = null) {
        val appCtx = context?.applicationContext
        DhikrVoiceSpeaker.stop(appCtx)
        mainHandler.post {
            stopPlayersOnly(appCtx)
            completionCallback = null
        }
    }

    private fun startSourceOnMainThread(
        appCtx: Context,
        phrase: DhikrReminderPhrase,
        source: DhikrAudioSource
    ) {
        val radioState = RadioController.state.value
        if (radioState.isPlaying || radioState.isBuffering) {
            runCatching { RadioPlaybackService.stopRadio(appCtx) }
        }

        requestTransientAudioFocus(appCtx)

        when (source) {
            is DhikrAudioSource.BundledRaw -> {
                if (!playRawWithMediaPlayer(appCtx, source.resId) &&
                    !playUriWithExoPlayer(appCtx, listOf(ExoPlayerHelper.rawResourceUri(source.resId).toString()))
                ) {
                    fallbackToTts(appCtx, phrase.textAr)
                }
            }
            is DhikrAudioSource.CachedFile -> {
                if (!playFileWithMediaPlayer(appCtx, source.file) &&
                    !playUriWithExoPlayer(appCtx, listOf(Uri.fromFile(source.file).toString()))
                ) {
                    fallbackToTts(appCtx, phrase.textAr)
                }
            }
            is DhikrAudioSource.RemoteStream -> {
                if (isNetworkAvailable(appCtx)) {
                    // Also cache on disk in background so future reminders work offline
                    DhikrAudioRepository.prefetchInBackground(appCtx, phrase)
                    if (!streamSheikhWithExoPlayer(appCtx, source.urls, phrase.textAr)) {
                        fallbackToTts(appCtx, phrase.textAr)
                    }
                } else {
                    fallbackToTts(appCtx, phrase.textAr)
                }
            }
            DhikrAudioSource.TtsOnly -> {
                fallbackToTts(appCtx, phrase.textAr)
            }
        }
    }

    private fun playRawWithMediaPlayer(appCtx: Context, rawResId: Int): Boolean {
        return runCatching {
            val afd = appCtx.resources.openRawResourceFd(rawResId) ?: return@runCatching false
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(
                    AndroidAudioAttributes.Builder()
                        .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
                        .setContentType(AndroidAudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } finally {
                runCatching { afd.close() }
            }
            mp.setOnCompletionListener { finishSession(appCtx) }
            mp.setOnErrorListener { _, _, _ ->
                finishSession(appCtx)
                true
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            scheduleSafetyTimeout(appCtx, 55_000L)
            true
        }.getOrDefault(false)
    }

    private fun playFileWithMediaPlayer(appCtx: Context, file: File): Boolean {
        return runCatching {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AndroidAudioAttributes.Builder()
                    .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
                    .setContentType(AndroidAudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener { finishSession(appCtx) }
            mp.setOnErrorListener { _, _, _ ->
                finishSession(appCtx)
                true
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            scheduleSafetyTimeout(appCtx, 55_000L)
            true
        }.getOrDefault(false)
    }

    private fun playUriWithExoPlayer(appCtx: Context, uris: List<String>): Boolean {
        return runCatching {
            val player = ExoPlayerHelper.buildAudioPlayer(
                context = appCtx,
                usage = C.USAGE_MEDIA,
                handleAudioFocus = false,
                networkWakeLock = false
            )
            exoPlayer = player
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        finishSession(appCtx)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    finishSession(appCtx)
                }
            })
            player.setMediaItem(MediaItem.fromUri(uris.first()))
            player.prepare()
            player.playWhenReady = true
            scheduleSafetyTimeout(appCtx, 55_000L)
            true
        }.getOrDefault(false)
    }

    private fun streamSheikhWithExoPlayer(
        appCtx: Context,
        candidates: List<String>,
        fallbackTtsText: String
    ): Boolean {
        if (candidates.isEmpty()) return false
        return runCatching {
            var candidateIndex = 0
            var hasStartedAudio = false

            val player = ExoPlayerHelper.buildAudioPlayer(
                context = appCtx,
                usage = C.USAGE_MEDIA,
                handleAudioFocus = false,
                networkWakeLock = false
            )
            exoPlayer = player

            val watchdog = Runnable {
                if (!hasStartedAudio && isPlaying) {
                    fallbackToTts(appCtx, fallbackTtsText)
                }
            }
            streamWatchdogRunnable = watchdog
            mainHandler.postDelayed(watchdog, 6_500L)

            player.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    if (playing) {
                        hasStartedAudio = true
                        cancelWatchdog()
                        scheduleSafetyTimeout(appCtx, 55_000L)
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        finishSession(appCtx)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (!hasStartedAudio && isPlaying) {
                        candidateIndex++
                        if (candidateIndex < candidates.size) {
                            runCatching {
                                player.setMediaItem(MediaItem.fromUri(candidates[candidateIndex]))
                                player.prepare()
                                player.playWhenReady = true
                            }.onFailure {
                                cancelWatchdog()
                                fallbackToTts(appCtx, fallbackTtsText)
                            }
                        } else {
                            cancelWatchdog()
                            fallbackToTts(appCtx, fallbackTtsText)
                        }
                    } else if (isPlaying) {
                        finishSession(appCtx)
                    }
                }
            })

            player.setMediaItem(MediaItem.fromUri(candidates[0]))
            player.prepare()
            player.playWhenReady = true
            true
        }.getOrDefault(false)
    }

    private fun fallbackToTts(appCtx: Context, rawText: String) {
        val cb = completionCallback
        stopPlayersOnly(appCtx)
        completionCallback = null
        DhikrVoiceSpeaker.speak(
            context = appCtx,
            rawText = rawText,
            delayMillis = 0L,
            onFinished = cb
        )
    }

    private fun scheduleSafetyTimeout(appCtx: Context, timeoutMs: Long) {
        cancelWatchdog()
        val watchdog = Runnable {
            if (isPlaying) finishSession(appCtx)
        }
        streamWatchdogRunnable = watchdog
        mainHandler.postDelayed(watchdog, timeoutMs)
    }

    private fun cancelWatchdog() {
        streamWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        streamWatchdogRunnable = null
    }

    private fun finishSession(appCtx: Context) {
        val cb = completionCallback
        stopPlayersOnly(appCtx)
        completionCallback = null
        runCatching { cb?.invoke() }
    }

    private fun stopPlayersOnly(appCtx: Context?) {
        isPlaying = false
        activePhraseId = null
        activeReciterName = null
        delayedPlayRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedPlayRunnable = null
        cancelWatchdog()
        mediaPlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        exoPlayer?.let { player ->
            runCatching { player.stop() }
            runCatching { player.release() }
        }
        exoPlayer = null
        abandonTransientAudioFocus(appCtx)
        AdhanWakeLock.releaseCpuWake()
    }

    private fun requestTransientAudioFocus(appCtx: Context) {
        runCatching {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AndroidAudioAttributes.Builder()
                            .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
                            .setContentType(AndroidAudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonTransientAudioFocus(appCtx: Context?) {
        if (appCtx == null) return
        runCatching {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }
}
