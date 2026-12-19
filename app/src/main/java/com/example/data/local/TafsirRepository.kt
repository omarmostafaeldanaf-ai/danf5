package com.example.data.local

import android.content.Context
import android.text.Html
import com.example.data.model.AyahTafsirResult
import com.example.data.model.TafsirBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class TafsirRepository(context: Context) {

    private val cacheDir = File(context.applicationContext.cacheDir, "tafsir_cache").apply {
        mkdirs()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val surahMemoryCache = ConcurrentHashMap<String, Map<Int, String>>()

    suspend fun getAyahTafsir(
        book: TafsirBook,
        surahId: Int,
        ayahNumber: Int
    ): Result<AyahTafsirResult> = withContext(Dispatchers.IO) {
        val cacheKey = "${book.slug}:$surahId"

        surahMemoryCache[cacheKey]?.get(ayahNumber)?.takeIf { it.isNotBlank() }?.let { cached ->
            return@withContext Result.success(
                AyahTafsirResult(book, surahId, ayahNumber, cached, isFromCache = true)
            )
        }

        readDiskSurahMap(book.slug, surahId)?.let { diskMap ->
            surahMemoryCache[cacheKey] = diskMap
            diskMap[ayahNumber]?.takeIf { it.isNotBlank() }?.let { cached ->
                return@withContext Result.success(
                    AyahTafsirResult(book, surahId, ayahNumber, cached, isFromCache = true)
                )
            }
        }

        // Primary: fetch entire Surah JSON from jsDelivr spa5k/tafsir_api so navigating nearby ayahs is instant
        val surahUrl = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/${book.slug}/$surahId.json"
        val surahRaw = executeGet(surahUrl)
        if (surahRaw != null) {
            val parsedMap = parseSurahTafsirJson(surahRaw)
            if (parsedMap.isNotEmpty()) {
                surahMemoryCache[cacheKey] = parsedMap
                writeDiskSurahMap(book.slug, surahId, parsedMap)
                val found = parsedMap[ayahNumber]
                if (!found.isNullOrBlank()) {
                    return@withContext Result.success(
                        AyahTafsirResult(book, surahId, ayahNumber, found, isFromCache = false)
                    )
                }
            }
        }

        // Fallback 1: single ayah file on spa5k/tafsir_api
        val singleUrl = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/${book.slug}/$surahId/$ayahNumber.json"
        val singleRaw = executeGet(singleUrl)
        if (singleRaw != null) {
            val text = parseSingleAyahTafsirJson(singleRaw)
            if (!text.isNullOrBlank()) {
                return@withContext Result.success(
                    AyahTafsirResult(book, surahId, ayahNumber, text, isFromCache = false)
                )
            }
        }

        // Fallback 2: AlQuran Cloud for Al-Muyassar
        if (book == TafsirBook.MUYASSAR) {
            val alQuranRaw = executeGet("https://api.alquran.cloud/v1/ayah/$surahId:$ayahNumber/ar.muyassar")
            if (alQuranRaw != null) {
                val root = runCatching { JSONObject(alQuranRaw) }.getOrNull()
                val text = root?.optJSONObject("data")?.optString("text")?.let(::cleanHtmlText)
                if (!text.isNullOrBlank()) {
                    return@withContext Result.success(
                        AyahTafsirResult(book, surahId, ayahNumber, text, isFromCache = false)
                    )
                }
            }
        }

        Result.failure(
            IllegalStateException("تعذر تحميل ${book.titleAr} حالياً. تأكد من الاتصال بالإنترنت أو جرّب تفسيراً آخر.")
        )
    }

    private fun executeGet(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "AlDanafIslamicApp/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    private fun parseSurahTafsirJson(raw: String): Map<Int, String> {
        val result = linkedMapOf<Int, String>()
        runCatching {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                parseAyahsArray(JSONArray(trimmed), result)
                return@runCatching
            }
            val root = JSONObject(trimmed)
            val ayahsAny = root.opt("ayahs")
            when (ayahsAny) {
                is JSONArray -> parseAyahsArray(ayahsAny, result)
                is JSONObject -> {
                    val keys = ayahsAny.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val num = key.toIntOrNull() ?: continue
                        val value = ayahsAny.opt(key)
                        val text = when (value) {
                            is JSONObject -> value.optString("text")
                            is String -> value
                            else -> ""
                        }
                        val cleaned = cleanHtmlText(text)
                        if (cleaned.isNotBlank()) result[num] = cleaned
                    }
                }
            }
        }
        return result
    }

    private fun parseAyahsArray(array: JSONArray, out: MutableMap<Int, String>) {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val ayahNum = obj.optInt("ayah", obj.optInt("numberInSurah", -1))
            val text = cleanHtmlText(obj.optString("text", ""))
            if (ayahNum > 0 && text.isNotBlank()) {
                out[ayahNum] = text
            }
        }
    }

    private fun parseSingleAyahTafsirJson(raw: String): String? {
        return runCatching {
            val obj = JSONObject(raw)
            val text = obj.optString("text", "").ifBlank {
                obj.optJSONObject("ayah")?.optString("text", "") ?: ""
            }
            cleanHtmlText(text).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun readDiskSurahMap(slug: String, surahId: Int): Map<Int, String>? {
        val file = File(cacheDir, "${slug}_$surahId.json")
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText())
            val out = linkedMapOf<Int, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val num = k.toIntOrNull() ?: continue
                val text = obj.optString(k, "")
                if (text.isNotBlank()) out[num] = text
            }
            out.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun writeDiskSurahMap(slug: String, surahId: Int, map: Map<Int, String>) {
        runCatching {
            val file = File(cacheDir, "${slug}_$surahId.json")
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k.toString(), v) }
            file.writeText(obj.toString())
        }
    }

    private fun cleanHtmlText(input: String): String {
        if (input.isBlank()) return ""
        val spaced = input
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
        val decoded = Html.fromHtml(spaced, Html.FROM_HTML_MODE_LEGACY).toString()
        return decoded
            .replace('\u00A0', ' ')
            .replace(Regex("[ \t]+"), " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}
