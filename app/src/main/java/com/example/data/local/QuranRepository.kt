package com.example.data.local

import android.content.Context
import com.example.data.model.Ayah
import com.example.data.model.JUZ_NAMES_AR
import com.example.data.model.JuzInfo
import com.example.data.model.KhatmahWirdAyahSpan
import com.example.data.model.MushafPage
import com.example.data.model.Surah
import com.example.data.model.normalizeArabicForSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class QuranSearchResults(
    val surahs: List<Surah>,
    val ayahs: List<Ayah>
)

class QuranRepository(private val context: Context) {

    private val loadMutex = Mutex()
    @Volatile
    private var cachedSurahs: List<Surah> = emptyList()
    @Volatile
    private var cachedPages: Map<Int, MushafPage> = emptyMap()
    @Volatile
    private var cachedJuzList: List<JuzInfo> = emptyList()
    @Volatile
    private var cachedAllAyahs: List<Ayah> = emptyList()

    suspend fun ensureLoaded() {
        if (cachedSurahs.isNotEmpty()) return
        loadMutex.withLock {
            if (cachedSurahs.isNotEmpty()) return@withLock
            withContext(Dispatchers.IO) {
                val jsonText = context.assets.open("quran_uthmani.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val root = JSONObject(jsonText)
                val surahsArr = root.getJSONArray("surahs")

                val surahsList = ArrayList<Surah>(114)
                val allAyahsList = ArrayList<Ayah>(6236)
                val pageMap = HashMap<Int, MutableList<Ayah>>(604)
                val juzFirstAyahMap = HashMap<Int, Ayah>(30)

                for (i in 0 until surahsArr.length()) {
                    val sObj = surahsArr.getJSONObject(i)
                    val sId = sObj.getInt("id")
                    val sName = sObj.getString("name")
                    val sEn = sObj.getString("en")
                    val sType = sObj.getString("type")
                    val ayahsArr = sObj.getJSONArray("ayahs")
                    val sAyahs = ArrayList<Ayah>(ayahsArr.length())

                    for (j in 0 until ayahsArr.length()) {
                        val aObj = ayahsArr.getJSONObject(j)
                        val text = aObj.getString("t")
                        val page = aObj.getInt("p")
                        val juz = aObj.getInt("j")
                        val ayah = Ayah(
                            globalNumber = aObj.getInt("g"),
                            numberInSurah = aObj.getInt("n"),
                            surahId = sId,
                            surahName = sName,
                            text = text,
                            normalizedText = normalizeArabicForSearch(text),
                            page = page,
                            juz = juz,
                            hizbQuarter = aObj.getInt("h"),
                            hasSajda = aObj.getBoolean("s"),
                            showBasmalahBefore = aObj.getBoolean("b")
                        )
                        sAyahs.add(ayah)
                        allAyahsList.add(ayah)
                        pageMap.getOrPut(page) { ArrayList() }.add(ayah)
                        if (!juzFirstAyahMap.containsKey(juz)) {
                            juzFirstAyahMap[juz] = ayah
                        }
                    }
                    surahsList.add(
                        Surah(
                            id = sId,
                            name = sName,
                            englishName = sEn,
                            revelationTypeAr = sType,
                            startPage = sAyahs.firstOrNull()?.page ?: 1,
                            ayahs = sAyahs
                        )
                    )
                }

                val pagesOut = HashMap<Int, MushafPage>(604)
                for ((pageNum, ayahsOnPage) in pageMap) {
                    val first = ayahsOnPage.first()
                    pagesOut[pageNum] = MushafPage(
                        pageNumber = pageNum,
                        ayahs = ayahsOnPage,
                        primarySurahName = first.surahName,
                        primarySurahId = first.surahId,
                        juz = first.juz,
                        hizbQuarter = first.hizbQuarter
                    )
                }

                val juzOut = (1..30).map { juzNum ->
                    val first = juzFirstAyahMap[juzNum]
                    JuzInfo(
                        number = juzNum,
                        nameAr = JUZ_NAMES_AR.getOrElse(juzNum - 1) { "الجزء $juzNum" },
                        startPage = first?.page ?: 1,
                        startSurahName = first?.surahName ?: "",
                        startAyahNumber = first?.numberInSurah ?: 1
                    )
                }

                cachedSurahs = surahsList
                cachedAllAyahs = allAyahsList
                cachedPages = pagesOut
                cachedJuzList = juzOut
            }
        }
    }

    fun getAllSurahs(): List<Surah> = cachedSurahs
    fun getAllAyahs(): List<Ayah> = cachedAllAyahs
    fun getJuzList(): List<JuzInfo> = cachedJuzList
    fun getPage(pageNumber: Int): MushafPage? = cachedPages[pageNumber.coerceIn(1, 604)]
    fun getSurah(surahId: Int): Surah? = cachedSurahs.firstOrNull { it.id == surahId }
    fun getAyah(surahId: Int, ayahNumber: Int): Ayah? =
        cachedSurahs.firstOrNull { it.id == surahId }?.ayahs?.firstOrNull { it.numberInSurah == ayahNumber }

    fun resolveWirdAyahSpan(fromPage: Int, toPage: Int): KhatmahWirdAyahSpan? {
        if (cachedPages.isEmpty()) return null
        val safeFrom = fromPage.coerceIn(1, 604)
        val safeTo = toPage.coerceIn(safeFrom, 604)
        val firstAyah = cachedPages[safeFrom]?.ayahs?.firstOrNull() ?: return null
        val lastAyah = cachedPages[safeTo]?.ayahs?.lastOrNull() ?: firstAyah
        var totalAyahs = 0
        for (p in safeFrom..safeTo) {
            totalAyahs += cachedPages[p]?.ayahs?.size ?: 0
        }
        return KhatmahWirdAyahSpan(
            fromPage = safeFrom,
            toPage = safeTo,
            startSurahId = firstAyah.surahId,
            startSurahName = firstAyah.surahName,
            startAyahNumber = firstAyah.numberInSurah,
            endSurahId = lastAyah.surahId,
            endSurahName = lastAyah.surahName,
            endAyahNumber = lastAyah.numberInSurah,
            totalAyahsCount = totalAyahs.coerceAtLeast(1)
        )
    }

    fun search(query: String): QuranSearchResults {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return QuranSearchResults(surahs = cachedSurahs, ayahs = emptyList())
        }
        val normalizedQuery = normalizeArabicForSearch(trimmed)
        val matchedSurahs = cachedSurahs.filter { surah ->
            normalizeArabicForSearch(surah.name).contains(normalizedQuery, ignoreCase = true) ||
                surah.englishName.contains(trimmed, ignoreCase = true) ||
                surah.id.toString() == trimmed
        }
        val matchedAyahs = if (normalizedQuery.length >= 2) {
            cachedAllAyahs.asSequence()
                .filter { it.normalizedText.contains(normalizedQuery) }
                .take(80)
                .toList()
        } else {
            emptyList()
        }
        return QuranSearchResults(surahs = matchedSurahs, ayahs = matchedAyahs)
    }
}
