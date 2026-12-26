package com.example.tasmee

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Manages downloading, verifying, tracking, and deleting quantized Quranic Whisper GGML
 * model files in app-private storage (filesDir/whisper_models).
 */
class WhisperModelRepository(context: Context) {

    private val modelsDir: File = File(context.applicationContext.filesDir, "whisper_models").apply {
        mkdirs()
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val activeJobs = mutableMapOf<String, Job>()

    private val _statuses = MutableStateFlow<Map<String, WhisperModelDownloadStatus>>(scanLocalModels())
    val statuses: StateFlow<Map<String, WhisperModelDownloadStatus>> = _statuses.asStateFlow()

    private fun modelFile(info: WhisperOfflineModelInfo): File = File(modelsDir, info.fileName)
    private fun partFile(info: WhisperOfflineModelInfo): File = File(modelsDir, "${info.fileName}.part")

    private fun scanLocalModels(): Map<String, WhisperModelDownloadStatus> {
        return AVAILABLE_WHISPER_OFFLINE_MODELS.associate { info ->
            val file = modelFile(info)
            val status = if (file.exists() && file.length() > 1_000_000L) {
                WhisperModelDownloadStatus.Downloaded(
                    filePath = file.absolutePath,
                    sizeBytes = file.length()
                )
            } else {
                WhisperModelDownloadStatus.NotDownloaded
            }
            info.id to status
        }
    }

    fun getDownloadedModel(): WhisperOfflineModelInfo? {
        val current = _statuses.value
        return AVAILABLE_WHISPER_OFFLINE_MODELS.firstOrNull { info ->
            current[info.id] is WhisperModelDownloadStatus.Downloaded
        }
    }

    fun totalDownloadedBytes(): Long {
        return _statuses.value.values.sumOf { st ->
            if (st is WhisperModelDownloadStatus.Downloaded) st.sizeBytes else 0L
        }
    }

    fun startDownload(scope: CoroutineScope, model: WhisperOfflineModelInfo) {
        if (activeJobs[model.id]?.isActive == true) return
        val destFile = modelFile(model)
        if (destFile.exists() && destFile.length() > 1_000_000L) {
            _statuses.update {
                it + (model.id to WhisperModelDownloadStatus.Downloaded(destFile.absolutePath, destFile.length()))
            }
            return
        }

        val job = scope.launch(Dispatchers.IO) {
            val tempFile = partFile(model)
            var downloadedBytes = if (tempFile.exists()) tempFile.length() else 0L
            try {
                _statuses.update {
                    val initProg = (downloadedBytes.toFloat() / model.expectedSizeBytes.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    it + (model.id to WhisperModelDownloadStatus.Downloading(downloadedBytes, model.expectedSizeBytes, initProg))
                }

                val reqBuilder = Request.Builder().url(model.downloadUrl)
                if (downloadedBytes > 0L) {
                    reqBuilder.addHeader("Range", "bytes=$downloadedBytes-")
                }

                httpClient.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val append = response.code == 206 && downloadedBytes > 0L
                    if (!append) downloadedBytes = 0L

                    val body = response.body ?: throw IllegalStateException("Empty response")
                    val totalBytes = if (append && body.contentLength() > 0L) {
                        downloadedBytes + body.contentLength()
                    } else if (body.contentLength() > 0L) {
                        body.contentLength()
                    } else {
                        model.expectedSizeBytes
                    }

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile, append).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var lastUiEmit = 0L
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                output.write(buf, 0, read)
                                downloadedBytes += read
                                val now = System.currentTimeMillis()
                                if (now - lastUiEmit >= 120L || downloadedBytes >= totalBytes) {
                                    lastUiEmit = now
                                    val prog = (downloadedBytes.toFloat() / totalBytes.coerceAtLeast(1L)).coerceIn(0f, 1f)
                                    _statuses.update {
                                        it + (model.id to WhisperModelDownloadStatus.Downloading(downloadedBytes, totalBytes, prog))
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                }

                if (tempFile.length() < 1_000_000L) {
                    tempFile.delete()
                    throw IllegalStateException("Downloaded file is incomplete")
                }
                if (destFile.exists()) destFile.delete()
                if (!tempFile.renameTo(destFile)) {
                    tempFile.copyTo(destFile, overwrite = true)
                    tempFile.delete()
                }
                _statuses.update {
                    it + (model.id to WhisperModelDownloadStatus.Downloaded(destFile.absolutePath, destFile.length()))
                }
            } catch (_: CancellationException) {
                _statuses.update { it + (model.id to WhisperModelDownloadStatus.NotDownloaded) }
            } catch (_: Throwable) {
                _statuses.update {
                    it + (model.id to WhisperModelDownloadStatus.Failed("تعذّر تحميل النموذج. تحقق من الاتصال والمساحة المتاحة."))
                }
            } finally {
                activeJobs.remove(model.id)
            }
        }
        activeJobs[model.id] = job
    }

    fun cancelDownload(modelId: String) {
        activeJobs.remove(modelId)?.cancel()
        _statuses.update { it + (modelId to WhisperModelDownloadStatus.NotDownloaded) }
    }

    fun deleteModel(model: WhisperOfflineModelInfo) {
        activeJobs.remove(model.id)?.cancel()
        modelFile(model).delete()
        partFile(model).delete()
        _statuses.update { it + (model.id to WhisperModelDownloadStatus.NotDownloaded) }
    }
}
