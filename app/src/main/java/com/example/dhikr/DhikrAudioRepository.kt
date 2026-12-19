package com.example.dhikr

import android.content.Context
import com.example.R
import com.example.data.model.DhikrReminderConfig
import com.example.data.model.DhikrReminderMode
import com.example.data.model.DhikrReminderPhrase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

sealed interface DhikrAudioSource {
    data class BundledRaw(val resId: Int, val reciterAr: String) : DhikrAudioSource
    data class CachedFile(val file: File, val reciterAr: String) : DhikrAudioSource
    data class RemoteStream(
        val urls: List<String>,
        val phraseId: String,
        val reciterAr: String
    ) : DhikrAudioSource
    data object TtsOnly : DhikrAudioSource
}

object DhikrAudioRepository {

    private const val CACHE_DIR_NAME = "dhikr_sheikh_audio"
    private const val MIN_VALID_MP3_BYTES = 4_096L

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val _cachedPhraseIds = MutableStateFlow<Set<String>>(emptySet())
    val cachedPhraseIds: StateFlow<Set<String>> = _cachedPhraseIds.asStateFlow()

    fun cacheDir(context: Context): File =
        File(context.applicationContext.filesDir, CACHE_DIR_NAME)

    fun cacheFileFor(context: Context, phraseId: String): File {
        val safeId = phraseId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(cacheDir(context), "$safeId.mp3")
    }

    fun resolveBundledRawResId(bundledRawName: String?): Int? = when (bundledRawName) {
        "dhikr_salawat_short" -> R.raw.dhikr_salawat_short
        "dhikr_istighfar_short" -> R.raw.dhikr_istighfar_short
        "dhikr_istighfar_azim" -> R.raw.dhikr_istighfar_azim
        "dhikr_hawqala" -> R.raw.dhikr_hawqala
        "dhikr_subhan_bihamdihi" -> R.raw.dhikr_subhan_bihamdihi
        "dhikr_subhan_bihamdihi_azim" -> R.raw.dhikr_subhan_bihamdihi_azim
        "dhikr_baqiyat_salihat" -> R.raw.dhikr_baqiyat_salihat
        "dhikr_karb_afasy" -> R.raw.dhikr_karb_afasy
        else -> null
    }

    fun isAvailableOffline(context: Context, phrase: DhikrReminderPhrase): Boolean {
        if (resolveBundledRawResId(phrase.bundledRawName) != null) return true
        val file = cacheFileFor(context, phrase.id)
        return file.exists() && file.length() >= MIN_VALID_MP3_BYTES
    }

    fun refreshCachedIds(context: Context) {
        val dir = cacheDir(context)
        val cached = dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".mp3") && it.length() >= MIN_VALID_MP3_BYTES }
            ?.map { it.name.removeSuffix(".mp3") }
            ?.toSet()
            ?: emptySet()
        _cachedPhraseIds.value = cached
    }

    fun resolvePlaybackSource(context: Context, phrase: DhikrReminderPhrase): DhikrAudioSource {
        val rawResId = resolveBundledRawResId(phrase.bundledRawName)
        if (rawResId != null) {
            return DhikrAudioSource.BundledRaw(rawResId, phrase.audioReciterAr)
        }
        val cached = cacheFileFor(context, phrase.id)
        if (cached.exists() && cached.length() >= MIN_VALID_MP3_BYTES) {
            return DhikrAudioSource.CachedFile(cached, phrase.audioReciterAr)
        }
        if (phrase.audioUrls.isNotEmpty()) {
            return DhikrAudioSource.RemoteStream(phrase.audioUrls, phrase.id, phrase.audioReciterAr)
        }
        return DhikrAudioSource.TtsOnly
    }

    fun downloadToCacheSync(context: Context, phrase: DhikrReminderPhrase): File? {
        if (resolveBundledRawResId(phrase.bundledRawName) != null) return null
        if (phrase.audioUrls.isEmpty()) return null

        val dir = cacheDir(context).apply { if (!exists()) mkdirs() }
        val target = cacheFileFor(context, phrase.id)
        if (target.exists() && target.length() >= MIN_VALID_MP3_BYTES) {
            refreshCachedIds(context)
            return target
        }

        for (url in phrase.audioUrls) {
            val tmp = File(dir, "${target.name}.tmp")
            val ok = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "AlDanafIslamicApp/1.0 (Android)")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching false
                    val body = resp.body ?: return@runCatching false
                    body.byteStream().use { input ->
                        tmp.outputStream().use { out ->
                            input.copyTo(out)
                        }
                    }
                    tmp.length() >= MIN_VALID_MP3_BYTES
                }
            }.getOrDefault(false)

            if (ok) {
                if (target.exists()) target.delete()
                if (tmp.renameTo(target)) {
                    refreshCachedIds(context)
                    return target
                }
            }
            runCatching { if (tmp.exists()) tmp.delete() }
        }
        return null
    }

    fun prefetchInBackground(context: Context, phrase: DhikrReminderPhrase) {
        if (phrase.audioUrls.isEmpty() || isAvailableOffline(context, phrase)) return
        val appCtx = context.applicationContext
        ioScope.launch {
            downloadToCacheSync(appCtx, phrase)
        }
    }

    fun prefetchActiveConfig(context: Context, config: DhikrReminderConfig) {
        val appCtx = context.applicationContext
        val activePhrases = if (config.mode == DhikrReminderMode.SINGLE) {
            listOf(config.resolvedSinglePhrase())
        } else {
            config.resolvedSequencePhrases()
        }
        val toDownload = activePhrases.filter { it.audioUrls.isNotEmpty() && !isAvailableOffline(appCtx, it) }
        if (toDownload.isEmpty()) {
            refreshCachedIds(appCtx)
            return
        }
        ioScope.launch {
            toDownload.forEach { phrase ->
                downloadToCacheSync(appCtx, phrase)
            }
        }
    }

    fun prefetchAllSheikhAudio(
        context: Context,
        phrases: List<DhikrReminderPhrase>,
        onEachDone: ((completed: Int, total: Int) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val targets = phrases.filter { it.audioUrls.isNotEmpty() && !isAvailableOffline(appCtx, it) }
        if (targets.isEmpty()) {
            refreshCachedIds(appCtx)
            onEachDone?.invoke(0, 0)
            return
        }
        ioScope.launch {
            targets.forEachIndexed { idx, phrase ->
                downloadToCacheSync(appCtx, phrase)
                onEachDone?.invoke(idx + 1, targets.size)
            }
        }
    }
}
