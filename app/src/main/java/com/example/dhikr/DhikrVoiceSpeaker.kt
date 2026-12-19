package com.example.dhikr

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.adhan.AdhanWakeLock
import java.util.Locale
import java.util.UUID

/**
 * Speaks periodic Dhikr phrases aloud in clear Arabic using Android's TextToSpeech
 * engine with transient ducking audio focus, text normalization (e.g. expanding ﷺ),
 * and safe chime fallback if Arabic TTS data is missing on the device.
 */
object DhikrVoiceSpeaker {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var timeoutRunnable: Runnable? = null
    private var completionCallback: (() -> Unit)? = null
    private var activeUtteranceId: String? = null
    private var delayedSpeakRunnable: Runnable? = null

    @Volatile
    var isSpeaking: Boolean = false
        private set

    @Volatile
    var lastSpokenText: String? = null
        private set

    @Volatile
    var arabicTtsSupported: Boolean? = null
        private set

    fun prepareTextForSpeech(rawText: String): String {
        return rawText
            .replace("ﷺ", " صلى الله عليه وسلم ")
            .replace("•", "، ")
            .replace("۝", "، ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun checkArabicTtsAvailability(
        context: Context,
        onResult: (Boolean) -> Unit
    ) {
        val appCtx = context.applicationContext
        mainHandler.post {
            var probeTts: TextToSpeech? = null
            probeTts = TextToSpeech(appCtx) { status ->
                val available = if (status == TextToSpeech.SUCCESS) {
                    val engine = probeTts
                    val res = engine?.let { selectBestArabicLocaleAndVoice(it) } ?: false
                    arabicTtsSupported = res
                    res
                } else {
                    arabicTtsSupported = false
                    false
                }
                runCatching { probeTts?.shutdown() }
                onResult(available)
            }
        }
    }

    fun speak(
        context: Context,
        rawText: String,
        delayMillis: Long = 0L,
        onFinished: (() -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val cleanText = prepareTextForSpeech(rawText)
        if (cleanText.isBlank()) {
            onFinished?.invoke()
            return
        }
        isSpeaking = true
        lastSpokenText = cleanText
        mainHandler.post {
            stopInternal(appCtx, invokePreviousCallback = false)
            isSpeaking = true
            lastSpokenText = cleanText
            completionCallback = onFinished

            val startRunnable = Runnable {
                delayedSpeakRunnable = null
                startTtsOnMainThread(appCtx, cleanText)
            }
            if (delayMillis > 0L) {
                delayedSpeakRunnable = startRunnable
                mainHandler.postDelayed(startRunnable, delayMillis)
            } else {
                startRunnable.run()
            }
        }
    }

    fun stop(context: Context? = null) {
        val appCtx = context?.applicationContext
        mainHandler.post {
            stopInternal(appCtx, invokePreviousCallback = false)
        }
    }

    private fun startTtsOnMainThread(appCtx: Context, cleanText: String) {
        cancelTimeout()
        val safetyTimeout = Runnable {
            finishSession(appCtx)
        }
        timeoutRunnable = safetyTimeout
        mainHandler.postDelayed(safetyTimeout, 22_000L)

        requestSpeechAudioFocus(appCtx)

        val utteranceId = "dhikr_${UUID.randomUUID()}"
        activeUtteranceId = utteranceId

        runCatching {
            val existing = tts
            if (existing != null) {
                speakWithEngine(appCtx, existing, cleanText, utteranceId)
                return
            }

            var createdEngine: TextToSpeech? = null
            createdEngine = TextToSpeech(appCtx) { status ->
                mainHandler.post {
                    val engine = createdEngine
                    if (status != TextToSpeech.SUCCESS || engine == null) {
                        arabicTtsSupported = false
                        playFallbackChimeAndFinish(appCtx)
                        return@post
                    }
                    tts = engine
                    speakWithEngine(appCtx, engine, cleanText, utteranceId)
                }
            }
        }.onFailure {
            playFallbackChimeAndFinish(appCtx)
        }
    }

    private fun speakWithEngine(
        appCtx: Context,
        engine: TextToSpeech,
        cleanText: String,
        utteranceId: String
    ) {
        val arabicReady = selectBestArabicLocaleAndVoice(engine)
        arabicTtsSupported = arabicReady
        if (!arabicReady) {
            playFallbackChimeAndFinish(appCtx)
            return
        }

        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        engine.setSpeechRate(0.88f)
        engine.setPitch(1.0f)

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit

            override fun onDone(id: String?) {
                if (id == activeUtteranceId) {
                    mainHandler.post { finishSession(appCtx) }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == activeUtteranceId) {
                    mainHandler.post { playFallbackChimeAndFinish(appCtx) }
                }
            }

            override fun onError(id: String?, errorCode: Int) {
                if (id == activeUtteranceId) {
                    mainHandler.post { playFallbackChimeAndFinish(appCtx) }
                }
            }
        })

        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        val result = runCatching {
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (result == TextToSpeech.ERROR) {
            playFallbackChimeAndFinish(appCtx)
        }
    }

    private fun selectBestArabicLocaleAndVoice(engine: TextToSpeech): Boolean {
        val candidates = listOf(
            Locale.forLanguageTag("ar-SA"),
            Locale.forLanguageTag("ar-EG"),
            Locale.forLanguageTag("ar")
        )
        for (loc in candidates) {
            val avail = runCatching { engine.isLanguageAvailable(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (avail >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = loc
                val voices = runCatching { engine.voices }.getOrNull().orEmpty()
                val preferredVoice: Voice? = voices
                    .filter { it.locale?.language == "ar" && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
                    .sortedBy { if (it.isNetworkConnectionRequired) 1 else 0 }
                    .firstOrNull()
                if (preferredVoice != null) {
                    runCatching { engine.voice = preferredVoice }
                }
                return true
            }
        }
        return false
    }

    private fun playFallbackChimeAndFinish(appCtx: Context) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val ringtone = RingtoneManager.getRingtone(appCtx, uri)
            ringtone?.play()
        }
        mainHandler.postDelayed({ finishSession(appCtx) }, 1_600L)
    }

    private fun requestSpeechAudioFocus(appCtx: Context) {
        runCatching {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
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

    private fun abandonSpeechAudioFocus(appCtx: Context?) {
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

    private fun finishSession(appCtx: Context?) {
        val cb = completionCallback
        stopInternal(appCtx, invokePreviousCallback = false)
        runCatching { cb?.invoke() }
    }

    private fun stopInternal(appCtx: Context?, invokePreviousCallback: Boolean) {
        isSpeaking = false
        activeUtteranceId = null
        delayedSpeakRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedSpeakRunnable = null
        cancelTimeout()
        runCatching { tts?.stop() }
        abandonSpeechAudioFocus(appCtx)
        AdhanWakeLock.releaseCpuWake()
        val cb = completionCallback
        completionCallback = null
        if (invokePreviousCallback) {
            runCatching { cb?.invoke() }
        }
    }

    private fun cancelTimeout() {
        timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        timeoutRunnable = null
    }
}
