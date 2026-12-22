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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class FullMushafBatchState(
    val reciterId: String? = null,
    val isRunning: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 114,
    val failedCount: Int = 0
)

class OfflineRecitationRepository(
    context: Context,
    private val ayahTimingRepo: AyahTimingRepository = AyahTimingRepository(context)
) {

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
    private val batchJobs = ConcurrentHashMap<String, Job>()

    private val _statuses = MutableStateFlow<Map<String, SurahDownloadStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, SurahDownloadStatus>> = _statuses.asStateFlow()

    private val _batchState = MutableStateFlow(FullMushafBatchState())
    val batchState: StateFlow<FullMushafBatchState> = _batchState.asStateFlow()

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
            scope.launch { ayahTimingRepo.prefetchSurahTimings(reciter, safeSurah) }
            return
        }

        val job = scope.launch {
            downloadSurahInternal(reciter, safeSurah)
        }
        activeJobs[key] = job
    }

    fun downloadFullMushaf(reciter: OfflineReciter) {
        val recId = safeId(reciter.id)
        if (batchJobs[recId]?.isActive == true) return

        // Cancel any other running batch so bandwidth is focused cleanly.
        batchJobs.entries.toList().forEach { (otherId, job) ->
            if (otherId != recId) {
                batchJobs.remove(otherId)?.cancel()
            }
        }

        val alreadyDownloaded = (1..114).count { getDownloadedFile(reciter.id, it) != null }
        val missingSurahs = (1..114).filter { getDownloadedFile(reciter.id, it) == null }
        if (missingSurahs.isEmpty()) {
            refreshAllStatuses()
            _batchState.value = FullMushafBatchState(
                reciterId = reciter.id,
                isRunning = false,
                completedCount = 114,
                totalCount = 114,
                failedCount = 0
            )
            // Still ensure timing JSONs are warmed quietly.
            scope.launch {
                val sem = Semaphore(3)
                (1..114).map { s ->
                    async { sem.withPermit { ayahTimingRepo.prefetchSurahTimings(reciter, s) } }
                }.awaitAll()
            }
            return
        }

        _batchState.value = FullMushafBatchState(
            reciterId = reciter.id,
            isRunning = true,
            completedCount = alreadyDownloaded,
            totalCount = 114,
            failedCount = 0
        )

        val job = scope.launch {
            val completedCounter = AtomicInteger(alreadyDownloaded)
            val failedCounter = AtomicInteger(0)
            val semaphore = Semaphore(FULL_MUSHAF_CONCURRENCY)

            try {
                missingSurahs.map { surahId ->
                    async {
                        semaphore.withPermit {
                            ensureActive()
                            val key = keyFor(reciter.id, surahId)
                            val existingJob = activeJobs[key]
                            val ok = if (existingJob?.isActive == true) {
                                existingJob.join()
                                getDownloadedFile(reciter.id, surahId) != null
                            } else {
                                val childJob = coroutineContext[Job]
                                val downloadOk = downloadSurahInternal(reciter, surahId, registerExternalJob = childJob == null)
                                downloadOk
                            }
                            if (ok) {
                                val done = completedCounter.incrementAndGet()
                                _batchState.value = FullMushafBatchState(
                                    reciterId = reciter.id,
                                    isRunning = true,
                                    completedCount = done.coerceAtMost(114),
                                    totalCount = 114,
                                    failedCount = failedCounter.get()
                                )
                            } else {
                                val failed = failedCounter.incrementAndGet()
                                _batchState.value = FullMushafBatchState(
                                    reciterId = reciter.id,
                                    isRunning = true,
                                    completedCount = completedCounter.get().coerceAtMost(114),
                                    totalCount = 114,
                                    failedCount = failed
                                )
                            }
                        }
                    }
                }.awaitAll()

                _batchState.value = FullMushafBatchState(
                    reciterId = reciter.id,
                    isRunning = false,
                    completedCount = countDownloadedForReciter(reciter.id).coerceAtMost(114),
                    totalCount = 114,
                    failedCount = failedCounter.get()
                )
            } catch (ce: CancellationException) {
                _batchState.value = FullMushafBatchState(
                    reciterId = reciter.id,
                    isRunning = false,
                    completedCount = countDownloadedForReciter(reciter.id).coerceAtMost(114),
                    totalCount = 114,
                    failedCount = failedCounter.get()
                )
                throw ce
            } finally {
                batchJobs.remove(recId)
            }
        }
        batchJobs[recId] = job
    }

    fun cancelFullMushaf(reciterId: String) {
        val recId = safeId(reciterId)
        batchJobs.remove(recId)?.cancel()
        val prefix = "$recId:"
        activeJobs.keys.filter { it.startsWith(prefix) }.forEach { key ->
            activeJobs.remove(key)?.cancel()
            if (_statuses.value[key] is SurahDownloadStatus.Downloading) {
                updateStatus(key, SurahDownloadStatus.NotDownloaded)
            }
        }
        if (_batchState.value.reciterId == reciterId) {
            _batchState.value = _batchState.value.copy(
                isRunning = false,
                completedCount = countDownloadedForReciter(reciterId).coerceAtMost(114)
            )
        }
    }

    private suspend fun downloadSurahInternal(
        reciter: OfflineReciter,
        surahId: Int,
        registerExternalJob: Boolean = false
    ): Boolean {
        val safeSurah = surahId.coerceIn(1, 114)
        val key = keyFor(reciter.id, safeSurah)
        if (getDownloadedFile(reciter.id, safeSurah) != null) {
            refreshAllStatuses()
            ayahTimingRepo.prefetchSurahTimings(reciter, safeSurah)
            return true
        }

        updateStatus(key, SurahDownloadStatus.Downloading(0f, 0L, 0L))
        val urls = reciter.buildSurahDownloadUrls(safeSurah)
        val target = targetFileFor(reciter.id, safeSurah)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        var downloadedOk = false

        try {
            for (url in urls) {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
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
                                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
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
                // Warm millisecond ayah timings so offline playback also highlights live ayahs.
                ayahTimingRepo.prefetchSurahTimings(reciter, safeSurah)
            } else {
                if (tmp.exists()) tmp.delete()
                updateStatus(key, SurahDownloadStatus.Error("تعذر تحميل السورة، تحقق من الإنترنت"))
            }
            return downloadedOk
        } catch (ce: CancellationException) {
            if (tmp.exists()) tmp.delete()
            updateStatus(key, SurahDownloadStatus.NotDownloaded)
            throw ce
        } finally {
            if (!registerExternalJob) {
                activeJobs.remove(key)
            }
        }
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
        val recId = safeId(reciterId)
        batchJobs.remove(recId)?.cancel()
        val prefix = "$recId:"
        activeJobs.keys.filter { it.startsWith(prefix) }.forEach { k ->
            activeJobs.remove(k)?.cancel()
        }
        val recDir = File(rootDir, recId)
        runCatching {
            if (recDir.exists()) recDir.deleteRecursively()
        }
        val map = _statuses.value.toMutableMap()
        map.keys.filter { it.startsWith(prefix) }.forEach { map.remove(it) }
        _statuses.value = map
        if (_batchState.value.reciterId == reciterId) {
            _batchState.value = FullMushafBatchState()
        }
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
        private const val FULL_MUSHAF_CONCURRENCY = 2
    }
}
