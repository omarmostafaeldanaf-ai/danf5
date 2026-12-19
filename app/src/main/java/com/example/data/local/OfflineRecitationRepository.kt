package com.example.data.local

import android.content.Context
import com.example.data.model.OFFLINE_RECITERS
import com.example.data.model.OfflineReciter
import com.example.data.model.SurahDownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class OfflineRecitationRepository(context: Context) {

    private val rootDir = File(context.applicationContext.filesDir, "offline_recitations").apply {
        mkdirs()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _statuses = MutableStateFlow<Map<String, SurahDownloadStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, SurahDownloadStatus>> = _statuses.asStateFlow()

    init {
        refreshAllStatuses()
    }

    fun keyFor(reciterId: String, surahId: Int): String = "${safeId(reciterId)}:${surahId.coerceIn(1, 114)}"

    fun getDownloadedFile(reciterId: String, surahId: Int): File? {
        val file = targetFileFor(reciterId, surahId)
        return if (file.exists() && file.length() > MIN_VALID_MP3_BYTES) file else null
    }

    fun getTotalDownloadedBytes(): Long {
        if (!rootDir.exists()) return 0L
        return rootDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".mp3") }
            .sumOf { it.length() }
    }

    fun countDownloadedForReciter(reciterId: String): Int {
        val reciterDir = File(rootDir, safeId(reciterId))
        if (!reciterDir.exists()) return 0
        return reciterDir.listFiles()?.count {
            it.isFile && it.name.endsWith(".mp3") && it.length() > MIN_VALID_MP3_BYTES
        } ?: 0
    }

    fun refreshAllStatuses() {
        val snapshot = _statuses.value.toMutableMap()
        OFFLINE_RECITERS.forEach { reciter ->
            val recDir = File(rootDir, safeId(reciter.id))
            if (recDir.exists()) {
                recDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name.startsWith("s") && file.name.endsWith(".mp3") &&
                        file.length() > MIN_VALID_MP3_BYTES
                    ) {
                        val surahId = file.name.removePrefix("s").removeSuffix(".mp3").toIntOrNull()
                        if (surahId != null) {
                            val key = keyFor(reciter.id, surahId)
                            if (snapshot[key] !is SurahDownloadStatus.Downloading) {
                                snapshot[key] = SurahDownloadStatus.Downloaded(
                                    filePath = file.absolutePath,
                                    fileSizeBytes = file.length()
                                )
                            }
                        }
                    }
                }
            }
        }
        _statuses.value = snapshot
    }

    fun downloadSurah(reciter: OfflineReciter, surahId: Int) {
        val safeSurah = surahId.coerceIn(1, 114)
        val key = keyFor(reciter.id, safeSurah)
        if (activeJobs[key]?.isActive == true) return
        if (getDownloadedFile(reciter.id, safeSurah) != null) {
            refreshAllStatuses()
            return
        }

        val job = scope.launch {
            updateStatus(key, SurahDownloadStatus.Downloading(0f, 0L, 0L))
            val urls = reciter.buildSurahDownloadUrls(safeSurah)
            val target = targetFileFor(reciter.id, safeSurah)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            var downloadedOk = false

            try {
                for (url in urls) {
                    ensureActive()
                    val success = runCatching {
                        val req = Request.Builder()
                            .url(url)
                            .header("User-Agent", "AlDanafIslamicApp/1.0")
                            .build()
                        client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) return@use false
                            val body = resp.body ?: return@use false
                            val contentLen = body.contentLength()
                            target.parentFile?.mkdirs()
                            if (tmp.exists()) tmp.delete()

                            var totalRead = 0L
                            var lastNotifyAt = 0L
                            body.byteStream().use { input ->
                                tmp.outputStream().use { output ->
                                    val buffer = ByteArray(16_384)
                                    var read = input.read(buffer)
                                    while (read != -1) {
                                        ensureActive()
                                        output.write(buffer, 0, read)
                                        totalRead += read
                                        val now = System.currentTimeMillis()
                                        if (now - lastNotifyAt > 120L) {
                                            lastNotifyAt = now
                                            val prog = if (contentLen > 0) {
                                                (totalRead.toFloat() / contentLen.toFloat()).coerceIn(0f, 0.99f)
                                            } else {
                                                0.15f
                                            }
                                            updateStatus(key, SurahDownloadStatus.Downloading(prog, totalRead, contentLen))
                                        }
                                        read = input.read(buffer)
                                    }
                                }
                            }

                            if (tmp.exists() && tmp.length() > MIN_VALID_MP3_BYTES) {
                                if (target.exists()) target.delete()
                                tmp.renameTo(target)
                                true
                            } else {
                                if (tmp.exists()) tmp.delete()
                                false
                            }
                        }
                    }.getOrDefault(false)

                    if (success && target.exists() && target.length() > MIN_VALID_MP3_BYTES) {
                        downloadedOk = true
                        break
                    }
                }

                if (downloadedOk) {
                    updateStatus(
                        key,
                        SurahDownloadStatus.Downloaded(
                            filePath = target.absolutePath,
                            fileSizeBytes = target.length()
                        )
                    )
                } else {
                    if (tmp.exists()) tmp.delete()
                    updateStatus(key, SurahDownloadStatus.Error("تعذر تحميل السورة، تحقق من الإنترنت"))
                }
            } catch (ce: CancellationException) {
                if (tmp.exists()) tmp.delete()
                updateStatus(key, SurahDownloadStatus.NotDownloaded)
                throw ce
            } finally {
                activeJobs.remove(key)
            }
        }
        activeJobs[key] = job
    }

    fun cancelDownload(reciterId: String, surahId: Int) {
        val key = keyFor(reciterId, surahId)
        activeJobs.remove(key)?.cancel()
        updateStatus(key, SurahDownloadStatus.NotDownloaded)
    }

    fun deleteSurah(reciterId: String, surahId: Int) {
        val key = keyFor(reciterId, surahId)
        activeJobs.remove(key)?.cancel()
        val target = targetFileFor(reciterId, surahId)
        runCatching { if (target.exists()) target.delete() }
        updateStatus(key, SurahDownloadStatus.NotDownloaded)
    }

    fun deleteAllForReciter(reciterId: String) {
        val prefix = "${safeId(reciterId)}:"
        activeJobs.keys.filter { it.startsWith(prefix) }.forEach { k ->
            activeJobs.remove(k)?.cancel()
        }
        val recDir = File(rootDir, safeId(reciterId))
        runCatching {
            if (recDir.exists()) recDir.deleteRecursively()
        }
        val map = _statuses.value.toMutableMap()
        map.keys.filter { it.startsWith(prefix) }.forEach { map.remove(it) }
        _statuses.value = map
    }

    private fun updateStatus(key: String, status: SurahDownloadStatus) {
        val next = _statuses.value.toMutableMap()
        if (status is SurahDownloadStatus.NotDownloaded) {
            next.remove(key)
        } else {
            next[key] = status
        }
        _statuses.value = next
    }

    private fun targetFileFor(reciterId: String, surahId: Int): File {
        val dir = File(rootDir, safeId(reciterId))
        return File(dir, "s${surahId.coerceIn(1, 114)}.mp3")
    }

    private fun safeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "default" }

    companion object {
        private const val MIN_VALID_MP3_BYTES = 4_096L
    }
}
