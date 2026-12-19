package com.example.data.local

import com.example.data.model.BUILTIN_RADIO_STATIONS
import com.example.data.model.RadioCategory
import com.example.data.model.RadioStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class RadioStationRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var cachedStations: List<RadioStation>? = null

    suspend fun loadStations(): List<RadioStation> = withContext(Dispatchers.IO) {
        cachedStations?.let { return@withContext it }

        val remote = runCatching {
            val req = Request.Builder()
                .url("https://www.mp3quran.net/api/v3/radios?language=ar")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                parseMp3QuranRadios(body)
            }
        }.getOrDefault(emptyList())

        val combined = buildList {
            // Pin curated built-in stations first (Cairo, Saudi, Tarateel & famous reciters incl. Hatem Farid)
            addAll(BUILTIN_RADIO_STATIONS)
            val existingKeys = map {
                it.streamUrl.lowercase().replace("backup.qurango.net", "qurango.net")
            }.toMutableSet()
            for (station in remote) {
                val key = station.streamUrl.lowercase().replace("backup.qurango.net", "qurango.net")
                if (existingKeys.add(key)) {
                    add(station)
                }
            }
        }
        cachedStations = combined
        combined
    }

    private fun parseMp3QuranRadios(jsonText: String): List<RadioStation> {
        if (jsonText.isBlank()) return emptyList()
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("radios") ?: return emptyList()
        val out = ArrayList<RadioStation>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "mp3q_$i")
            val name = obj.optString("name").trim()
            val rawUrl = obj.optString("url").trim()
            if (name.isBlank() || rawUrl.isBlank()) continue
            val safeUrl = if (rawUrl.startsWith("http://")) {
                "https://" + rawUrl.removePrefix("http://")
            } else {
                rawUrl
            }
            val isGeneral = name.contains("تراتيل") ||
                name.contains("تفسير") ||
                name.contains("الفتاوى") ||
                name.contains("الرقية") ||
                name.contains("الإذاعة") ||
                name.contains("عامة") ||
                name.contains("القرآن")
            out.add(
                RadioStation(
                    id = "mp3q_$id",
                    nameAr = name,
                    subtitleAr = if (isGeneral) "بث مباشر على مدار الساعة" else "تلاوات متواصلة • MP3Quran",
                    streamUrl = safeUrl,
                    backupUrl = rawUrl,
                    category = if (isGeneral) RadioCategory.GENERAL else RadioCategory.RECITERS,
                    isFeatured = false
                )
            )
        }
        return out
    }
}
