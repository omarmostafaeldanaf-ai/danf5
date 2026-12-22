package com.example.data.local

import android.content.Context
import com.example.data.model.OfflineReciter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class AyahTimingSegment(
    val ayahNumber: Int,
    val startMs: Long,
    val endMs: Long
)

class AyahTimingRepository(context: Context? = null) {

    private val cacheDir: File? = context?.applicationContext?.filesDir?.let {
        File(it, "ayat_timings").apply { mkdirs() }
    }

    private val memoryCache = ConcurrentHashMap<String, List<AyahTimingSegment>>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    suspend fun getSurahTimings(reciter: OfflineReciter, surahId: Int): List<AyahTimingSegment> {
        return getSurahTimings(readId = reciter.mp3QuranReadId, surahId = surahId)
    }

    suspend fun getSurahTimings(readId: Int, surahId: Int): List<AyahTimingSegment> =
        withContext(Dispatchers.IO) {
            if (readId <= 0 || surahId !in 1..114) return@withContext emptyList()
            val cacheKey = keyFor(readId, surahId)
            memoryCache[cacheKey]?.let { if (it.isNotEmpty()) return@withContext it }

            val diskFile = fileFor(readId, surahId)
            if (diskFile != null && diskFile.exists() && diskFile.length() > 8L) {
                val parsedDisk = runCatching { parseTimingsJson(diskFile.readText(Charsets.UTF_8)) }
                    .getOrDefault(emptyList())
                if (parsedDisk.isNotEmpty()) {
                    memoryCache[cacheKey] = parsedDisk
                    return@withContext parsedDisk
                }
            }

            val url = "https://www.mp3quran.net/api/v3/ayat_timing?surah=$surahId&read=$readId"
            val fetchedJson = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "AlDanafIslamicApp/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    resp.body?.string()
                }
            }.getOrNull() ?: return@withContext emptyList()

            val parsed = runCatching { parseTimingsJson(fetchedJson) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) {
                memoryCache[cacheKey] = parsed
                diskFile?.let { file ->
                    runCatching {
                        file.parentFile?.mkdirs()
                        file.writeText(fetchedJson, Charsets.UTF_8)
                    }
                }
            }
            parsed
        }

    suspend fun prefetchSurahTimings(reciter: OfflineReciter, surahId: Int): Boolean {
        if (reciter.mp3QuranReadId <= 0 || surahId !in 1..114) return false
        val diskFile = fileFor(reciter.mp3QuranReadId, surahId)
        if (diskFile != null && diskFile.exists() && diskFile.length() > 8L) return true
        return getSurahTimings(reciter.mp3QuranReadId, surahId).isNotEmpty()
    }

    private fun keyFor(readId: Int, surahId: Int): String = "r${readId}_s${surahId}"

    private fun fileFor(readId: Int, surahId: Int): File? =
        cacheDir?.let { File(it, "${keyFor(readId, surahId)}.json") }

    companion object {
        /**
         * Parses MP3Quran v3 ayat_timing JSON array and skips Isti'adha/Basmalah rows (ayah <= 0).
         */
        fun parseTimingsJson(rawJson: String): List<AyahTimingSegment> {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
            val array = runCatching { JSONArray(trimmed) }.getOrNull() ?: return emptyList()
            val result = ArrayList<AyahTimingSegment>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val ayahNum = obj.optInt("ayah", -1)
                if (ayahNum <= 0) continue
                val startMs = obj.optLong("start_time", -1L)
                val endMs = obj.optLong("end_time", -1L)
                if (startMs < 0L || endMs < startMs) continue
                result.add(
                    AyahTimingSegment(
                        ayahNumber = ayahNum,
                        startMs = startMs,
                        endMs = endMs
                    )
                )
            }
            return result.sortedBy { it.startMs }
        }

        /**
         * Binary-searches the active ayah segment for a given playback position in milliseconds.
         * Returns the first segment if positionMs is before the first ayah starts (e.g. during Basmalah).
         */
        fun findAyahAtPosition(segments: List<AyahTimingSegment>, positionMs: Long): AyahTimingSegment? {
            if (segments.isEmpty()) return null
            if (positionMs <= segments.first().startMs) return segments.first()
            if (positionMs >= segments.last().endMs) return segments.last()

            var low = 0
            var high = segments.lastIndex
            var candidate = segments.first()
            while (low <= high) {
                val mid = (low + high) ushr 1
                val seg = segments[mid]
                if (positionMs in seg.startMs..seg.endMs) {
                    return seg
                } else if (positionMs < seg.startMs) {
                    high = mid - 1
                } else {
                    candidate = seg
                    low = mid + 1
                }
            }
            return candidate
        }

        fun findSegmentForAyah(segments: List<AyahTimingSegment>, ayahNumber: Int): AyahTimingSegment? {
            return segments.firstOrNull { it.ayahNumber == ayahNumber }
        }
    }
}
