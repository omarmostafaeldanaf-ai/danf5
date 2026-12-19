package com.example.data.local

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import com.example.data.model.HadithAuthenticity
import com.example.data.model.HadithCluster
import com.example.data.model.HadithCollection
import com.example.data.model.HadithNarration
import com.example.data.model.classifyHadithAuthenticity
import com.example.data.model.normalizeArabicForSearch
import com.example.data.model.splitSanadAndMatn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class HadithSearchState(
    val clusters: List<HadithCluster> = emptyList(),
    val loadedCollectionsCount: Int = 0,
    val totalOnlineMatches: Int = 0,
    val statusNoteAr: String = ""
)

private data class IndexedEditionEntry(
    val narration: HadithNarration,
    val normalizedHaystack: String
)

class HadithRepository(context: Context) {

    private val cacheDir = File(context.applicationContext.cacheDir, "hadith_cache").apply {
        mkdirs()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val editionMemoryCache = ConcurrentHashMap<String, List<IndexedEditionEntry>>()
    private val detailMemoryCache = ConcurrentHashMap<String, HadithCluster>()
    private val dorarQueryCache = ConcurrentHashMap<String, List<HadithNarration>>()

    @Volatile
    private var cachedHadeethEncList: List<HadithCluster>? = null

    fun browseFlow(collection: HadithCollection): Flow<HadithSearchState> = flow {
        val instantState = buildInstantBrowseState(collection)
        emit(instantState)

        when (collection) {
            HadithCollection.ALL -> {
                val encOnline = withTimeoutOrNull(4_000L) { fetchHadeethEncTopList() }.orEmpty()
                if (encOnline.isNotEmpty()) {
                    val merged = mergeClustersFast(instantState.clusters, encOnline).take(MAX_UI_CLUSTERS)
                    emit(
                        HadithSearchState(
                            clusters = merged,
                            loadedCollectionsCount = countCollections(merged),
                            statusNoteAr = "تم تحميل ${merged.size} موضوعاً حديثياً مع الروايات والأسانيد والشروح"
                        )
                    )
                }
            }

            HadithCollection.HADEETH_ENC -> {
                val encOnline = withTimeoutOrNull(5_000L) { fetchHadeethEncTopList(perPage = 40) }.orEmpty()
                if (encOnline.isNotEmpty()) {
                    val merged = mergeClustersFast(instantState.clusters, encOnline).take(MAX_UI_CLUSTERS)
                    emit(
                        HadithSearchState(
                            clusters = merged,
                            loadedCollectionsCount = 1,
                            statusNoteAr = "موسوعة الأحاديث النبوية المشروحة"
                        )
                    )
                }
            }

            else -> {
                val slug = collection.cdnEditionSlug
                if (slug != null) {
                    val entries = withTimeoutOrNull(12_000L) {
                        getOrDownloadSingleEdition(collection)
                    }.orEmpty()
                    if (entries.isNotEmpty()) {
                        val sampleClusters = entries.take(MAX_UI_CLUSTERS).map { it.narration.toStandaloneCluster() }
                        val merged = mergeClustersFast(instantState.clusters, sampleClusters).take(MAX_UI_CLUSTERS)
                        emit(
                            HadithSearchState(
                                clusters = merged,
                                loadedCollectionsCount = 1,
                                totalOnlineMatches = entries.size,
                                statusNoteAr = "${collection.titleAr}: متاح ${entries.size} حديث للبحث والتصفح"
                            )
                        )
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    fun searchInstantLocal(
        rawQuery: String,
        collection: HadithCollection
    ): HadithSearchState {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) {
            return buildInstantBrowseState(collection)
        }

        val tokens = tokenizeArabicQuery(trimmed)
        val seedFiltered = filterSeedByCollection(HadithSeedCatalog.coreClusters, collection)
            .filter { cluster -> tokens.all { t -> cluster.normalizedSearchText.contains(t) } }

        val cachedBookMatches = searchAlreadyCachedEditions(tokens, collection, maxPerBook = 15)
        val encCachedMatches = cachedHadeethEncList.orEmpty()
            .filter { c ->
                (collection == HadithCollection.ALL || collection == HadithCollection.HADEETH_ENC) &&
                    tokens.all { t -> c.normalizedSearchText.contains(t) }
            }
            .take(15)

        val extraClusters = groupNarrationsIntoClusters(cachedBookMatches)
        val merged = mergeClustersFast(seedFiltered, encCachedMatches + extraClusters).take(MAX_UI_CLUSTERS)

        return HadithSearchState(
            clusters = merged,
            loadedCollectionsCount = countCollections(merged),
            totalOnlineMatches = merged.sumOf { it.narrations.size },
            statusNoteAr = if (merged.isEmpty()) {
                "جاري البحث في كتب الحديث والموسوعة..."
            } else {
                "عرض ${merged.size} نتيجة فورية..."
            }
        )
    }

    suspend fun searchRemoteAndCached(
        rawQuery: String,
        collection: HadithCollection
    ): HadithSearchState = withContext(Dispatchers.IO) {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) {
            return@withContext buildInstantBrowseState(collection)
        }

        val tokens = tokenizeArabicQuery(trimmed)
        val seedFiltered = filterSeedByCollection(HadithSeedCatalog.coreClusters, collection)
            .filter { cluster -> tokens.all { t -> cluster.normalizedSearchText.contains(t) } }

        coroutineScope {
            val dorarDeferred = async {
                if (collection == HadithCollection.ALL || collection == HadithCollection.HADEETH_ENC) {
                    withTimeoutOrNull(5_500L) { searchDorarApi(trimmed) }.orEmpty()
                } else {
                    emptyList()
                }
            }

            // IMPORTANT FOR SMOOTHNESS:
            // On ALL search, NEVER download ~60 MB of all 9 full-book CDN dumps!
            // Dorar searches all scholars server-side in <1s, and we also search any editions ALREADY in memory/disk cache.
            // Only download a single book when the user explicitly selects that book tab.
            val singleBookDeferred = async {
                if (collection != HadithCollection.ALL &&
                    collection != HadithCollection.HADEETH_ENC &&
                    collection.cdnEditionSlug != null
                ) {
                    val entries = withTimeoutOrNull(12_000L) {
                        getOrDownloadSingleEdition(collection)
                    }.orEmpty()
                    filterIndexedEntries(entries, tokens, maxMatches = 30)
                } else {
                    searchAlreadyCachedEditions(tokens, collection, maxPerBook = 12)
                }
            }

            val encDeferred = async {
                val list = withTimeoutOrNull(3_800L) { fetchHadeethEncTopList(perPage = 45) }.orEmpty()
                list.filter { c -> tokens.all { t -> c.normalizedSearchText.contains(t) } }.take(15)
            }

            val dorarNarrations = dorarDeferred.await()
            val bookMatches = singleBookDeferred.await()
            val encMatches = encDeferred.await()

            currentCoroutineContext().ensureActive()

            val allExtraNarrations = (dorarNarrations + bookMatches)
                .filter { collection == HadithCollection.ALL || it.collectionId == collection.id }

            val groupedExtraClusters = groupNarrationsIntoClusters(allExtraNarrations)
            val merged = mergeClustersFast(seedFiltered, encMatches + groupedExtraClusters)
                .take(MAX_UI_CLUSTERS)

            HadithSearchState(
                clusters = merged,
                loadedCollectionsCount = countCollections(merged),
                totalOnlineMatches = merged.sumOf { it.narrations.size },
                statusNoteAr = when {
                    merged.isEmpty() -> "لم يتم العثور على حديث مطابق للبحث «$trimmed»"
                    else -> "تم العثور على ${merged.size} حديثاً عبر ${countCollections(merged)} من كتب المحدثين"
                }
            )
        }
    }

    suspend fun searchHadiths(
        rawQuery: String,
        collection: HadithCollection
    ): HadithSearchState = searchRemoteAndCached(rawQuery, collection)

    suspend fun loadCollectionBrowse(collection: HadithCollection): HadithSearchState {
        var latest = buildInstantBrowseState(collection)
        browseFlow(collection).collect { latest = it }
        return latest
    }

    suspend fun enrichClusterDetail(cluster: HadithCluster): HadithCluster = withContext(Dispatchers.IO) {
        val extId = cluster.externalHadeethEncId ?: return@withContext cluster
        detailMemoryCache[extId]?.let { return@withContext it }

        val raw = withTimeoutOrNull(5_000L) {
            executeGet("https://hadeethenc.com/api/v1/hadeeths/one/?language=ar&id=$extId")
        } ?: return@withContext cluster

        val parsed = runCatching {
            val obj = JSONObject(raw)
            val explanation = stripHtmlFast(obj.optString("explanation", "")).ifBlank { cluster.explanationAr }
            val attribution = stripHtmlFast(obj.optString("attribution", ""))
            val grade = stripHtmlFast(obj.optString("grade", ""))
            val hadeethText = stripHtmlFast(obj.optString("hadeeth", "")).ifBlank { cluster.coreMatnAr }

            val hintsList = mutableListOf<String>()
            obj.optJSONArray("hints")?.let { arr ->
                for (i in 0 until arr.length()) {
                    stripHtmlFast(arr.optString(i, "")).takeIf { it.isNotBlank() }?.let { hintsList.add(it) }
                }
            }

            val wordMeanings = mutableListOf<Pair<String, String>>()
            obj.optJSONArray("word_meanings")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val w = stripHtmlFast(item.optString("word", ""))
                    val m = stripHtmlFast(item.optString("meaning", ""))
                    if (w.isNotBlank() && m.isNotBlank()) wordMeanings.add(w to m)
                }
            }

            val updatedNarrations = if (cluster.narrations.isEmpty()) {
                listOf(
                    HadithNarration(
                        id = "enc_$extId",
                        collectionId = HadithCollection.HADEETH_ENC.id,
                        bookNameAr = attribution.ifBlank { "موسوعة الأحاديث النبوية" },
                        compilerAr = "موسوعة الأحاديث النبوية",
                        matnAr = hadeethText,
                        rulingAr = grade.ifBlank { "مخرّج في الموسوعة" },
                        rulingScholarAr = attribution.ifBlank { "أهل الحديث" },
                        authenticity = classifyHadithAuthenticity(grade),
                        explanationAr = explanation,
                        benefitsAr = hintsList,
                        wordMeaningsAr = wordMeanings,
                        externalDetailId = extId
                    )
                )
            } else {
                cluster.narrations.mapIndexed { idx, n ->
                    if (idx == 0) {
                        n.copy(
                            bookNameAr = attribution.ifBlank { n.bookNameAr },
                            rulingAr = grade.ifBlank { n.rulingAr },
                            authenticity = classifyHadithAuthenticity(grade.ifBlank { n.rulingAr }),
                            explanationAr = explanation,
                            benefitsAr = hintsList,
                            wordMeaningsAr = wordMeanings
                        )
                    } else n
                }
            }

            cluster.copy(
                coreMatnAr = hadeethText,
                explanationAr = explanation,
                benefitsAr = hintsList.ifEmpty { cluster.benefitsAr },
                wordMeaningsAr = wordMeanings.ifEmpty { cluster.wordMeaningsAr },
                narrations = updatedNarrations
            )
        }.getOrNull() ?: cluster

        detailMemoryCache[extId] = parsed
        parsed
    }

    private fun buildInstantBrowseState(collection: HadithCollection): HadithSearchState {
        val seedFiltered = filterSeedByCollection(HadithSeedCatalog.coreClusters, collection)
        val cachedEntries = collection.cdnEditionSlug?.let { editionMemoryCache[it] }.orEmpty()
        val combined = if (cachedEntries.isNotEmpty()) {
            mergeClustersFast(
                seedFiltered,
                cachedEntries.take(MAX_UI_CLUSTERS).map { it.narration.toStandaloneCluster() }
            ).take(MAX_UI_CLUSTERS)
        } else {
            seedFiltered
        }

        return HadithSearchState(
            clusters = combined,
            loadedCollectionsCount = countCollections(combined),
            totalOnlineMatches = cachedEntries.size,
            statusNoteAr = when {
                cachedEntries.isNotEmpty() -> "${collection.titleAr}: متاح ${cachedEntries.size} حديث للبحث الفوري"
                collection == HadithCollection.ALL -> "أبرز الأحاديث الجامعة من الأمهات التسع — اكتب كلمة للبحث الشامل"
                else -> "عرض المختارات الموثقة من ${collection.titleAr}"
            }
        )
    }

    private fun searchAlreadyCachedEditions(
        tokens: List<String>,
        collection: HadithCollection,
        maxPerBook: Int
    ): List<HadithNarration> {
        val targets = if (collection == HadithCollection.ALL) {
            editionMemoryCache.values.toList()
        } else {
            val slug = collection.cdnEditionSlug ?: return emptyList()
            listOfNotNull(editionMemoryCache[slug])
        }
        val matches = mutableListOf<HadithNarration>()
        for (entries in targets) {
            matches.addAll(filterIndexedEntries(entries, tokens, maxPerBook))
            if (matches.size >= 45) break
        }
        return matches
    }

    private fun filterIndexedEntries(
        entries: List<IndexedEditionEntry>,
        tokens: List<String>,
        maxMatches: Int
    ): List<HadithNarration> {
        if (entries.isEmpty() || tokens.isEmpty()) return emptyList()
        val out = ArrayList<HadithNarration>(maxMatches)
        for (entry in entries) {
            var allMatched = true
            for (tok in tokens) {
                if (!entry.normalizedHaystack.contains(tok)) {
                    allMatched = false
                    break
                }
            }
            if (allMatched) {
                out.add(entry.narration)
                if (out.size >= maxMatches) break
            }
        }
        return out
    }

    private suspend fun getOrDownloadSingleEdition(collection: HadithCollection): List<IndexedEditionEntry> {
        val slug = collection.cdnEditionSlug ?: return emptyList()
        editionMemoryCache[slug]?.let { return it }

        val cacheFile = File(cacheDir, "$slug.min.json")
        if (!cacheFile.exists() || cacheFile.length() < 100L) {
            val url = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/$slug.min.json"
            val downloaded = downloadToFile(url, cacheFile)
            if (!downloaded) return emptyList()
        }

        val parsed = streamParseCdnEdition(cacheFile, collection)
        if (parsed.isNotEmpty()) {
            editionMemoryCache[slug] = parsed
        }
        return parsed
    }

    private fun downloadToFile(url: String, targetFile: File): Boolean {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "AlDanafIslamicApp/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching false
                val body = resp.body ?: return@runCatching false
                val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
                body.byteStream().use { input ->
                    tmpFile.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                    }
                }
                if (tmpFile.length() > 100L) {
                    tmpFile.renameTo(targetFile)
                } else {
                    tmpFile.delete()
                    false
                }
            }
        }.getOrDefault(false)
    }

    private suspend fun streamParseCdnEdition(
        file: File,
        collection: HadithCollection
    ): List<IndexedEditionEntry> {
        val result = ArrayList<IndexedEditionEntry>(512)
        val sectionsMap = HashMap<Int, String>(128)
        runCatching {
            JsonReader(BufferedReader(InputStreamReader(file.inputStream(), Charsets.UTF_8), 32 * 1024)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    currentCoroutineContext().ensureActive()
                    when (reader.nextName()) {
                        "metadata" -> readSectionsMetadata(reader, sectionsMap)
                        "hadiths" -> readHadithsArray(reader, collection, sectionsMap, result)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
        }
        return result
    }

    private fun readSectionsMetadata(reader: JsonReader, sectionsMap: MutableMap<Int, String>) {
        if (reader.peek() != JsonToken.BEGIN_OBJECT) {
            reader.skipValue()
            return
        }
        reader.beginObject()
        while (reader.hasNext()) {
            if (reader.nextName() == "sections" && reader.peek() == JsonToken.BEGIN_OBJECT) {
                reader.beginObject()
                while (reader.hasNext()) {
                    val key = reader.nextName().toIntOrNull()
                    val valStr = if (reader.peek() == JsonToken.STRING) reader.nextString() else {
                        reader.skipValue()
                        ""
                    }
                    if (key != null && valStr.isNotBlank()) {
                        sectionsMap[key] = cleanPlainTextFast(valStr)
                    }
                }
                reader.endObject()
            } else {
                reader.skipValue()
            }
        }
        reader.endObject()
    }

    private suspend fun readHadithsArray(
        reader: JsonReader,
        collection: HadithCollection,
        sectionsMap: Map<Int, String>,
        out: MutableList<IndexedEditionEntry>
    ) {
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            reader.skipValue()
            return
        }
        reader.beginArray()
        var index = 0
        while (reader.hasNext()) {
            if (index % 250 == 0) {
                currentCoroutineContext().ensureActive()
            }
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                reader.skipValue()
                continue
            }
            var rawText = ""
            var arabicNum = ""
            var hadithNum = ""
            var refBook = 0
            var firstRuling = ""
            var firstScholar = ""

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "text" -> rawText = readScalarAsString(reader)
                    "arabicnumber" -> arabicNum = readScalarAsString(reader)
                    "hadithnumber" -> hadithNum = readScalarAsString(reader)
                    "reference" -> {
                        if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                            reader.beginObject()
                            while (reader.hasNext()) {
                                if (reader.nextName() == "book") {
                                    refBook = readScalarAsString(reader).toIntOrNull() ?: 0
                                } else {
                                    reader.skipValue()
                                }
                            }
                            reader.endObject()
                        } else {
                            reader.skipValue()
                        }
                    }
                    "grades" -> {
                        if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                            reader.beginArray()
                            var grabbed = false
                            while (reader.hasNext()) {
                                if (!grabbed && reader.peek() == JsonToken.BEGIN_OBJECT) {
                                    reader.beginObject()
                                    while (reader.hasNext()) {
                                        when (reader.nextName()) {
                                            "grade" -> firstRuling = readScalarAsString(reader)
                                            "name" -> firstScholar = readScalarAsString(reader)
                                            else -> reader.skipValue()
                                        }
                                    }
                                    reader.endObject()
                                    grabbed = true
                                } else {
                                    reader.skipValue()
                                }
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            val cleanedText = cleanPlainTextFast(rawText)
            if (cleanedText.length >= 8) {
                val (sanad, matn) = splitSanadAndMatn(cleanedText)
                val finalNum = arabicNum.ifBlank { hadithNum }
                val chapterTitle = if (refBook > 0) sectionsMap[refBook].orEmpty() else ""
                val ruling = firstRuling.ifBlank {
                    when (collection) {
                        HadithCollection.BUKHARI, HadithCollection.MUSLIM -> "صحيح"
                        else -> "مخرّج في ${collection.titleAr}"
                    }
                }
                val scholar = firstScholar.ifBlank { collection.compilerAr }
                val companion = extractCompanionFromSanad(sanad.ifBlank { cleanedText })
                val narration = HadithNarration(
                    id = "${collection.id}_${finalNum}_$index",
                    collectionId = collection.id,
                    bookNameAr = collection.titleAr,
                    compilerAr = collection.compilerAr,
                    chapterTitleAr = chapterTitle,
                    hadithNumber = finalNum,
                    companionNarratorAr = companion,
                    isnadChainAr = sanad,
                    matnAr = matn,
                    rulingAr = ruling,
                    rulingScholarAr = scholar,
                    authenticity = classifyHadithAuthenticity(ruling)
                )
                val normHaystack = normalizeArabicForSearch(
                    "$cleanedText $chapterTitle $finalNum"
                )
                out.add(IndexedEditionEntry(narration, normHaystack))
            }
            index++
        }
        reader.endArray()
    }

    private fun readScalarAsString(reader: JsonReader): String {
        return when (reader.peek()) {
            JsonToken.STRING -> reader.nextString()
            JsonToken.NUMBER -> reader.nextString()
            JsonToken.BOOLEAN -> reader.nextBoolean().toString()
            else -> {
                reader.skipValue()
                ""
            }
        }
    }

    private fun fetchHadeethEncTopList(perPage: Int = 24): List<HadithCluster> {
        if (perPage <= 24 && cachedHadeethEncList != null) {
            return cachedHadeethEncList.orEmpty()
        }
        val raw = executeGet(
            "https://hadeethenc.com/api/v1/hadeeths/list/?language=ar&category_id=1&page=1&per_page=$perPage"
        ) ?: return emptyList()

        val clusters = mutableListOf<HadithCluster>()
        runCatching {
            val root = JSONObject(raw)
            val data = root.optJSONArray("data") ?: return@runCatching
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id", "")
                val title = cleanPlainTextFast(item.optString("title", ""))
                if (id.isBlank() || title.isBlank()) continue
                clusters.add(
                    HadithCluster(
                        id = "enc_$id",
                        titleAr = title,
                        coreMatnAr = title,
                        topicAr = "موسوعة الأحاديث النبوية",
                        explanationAr = "اضغط لعرض متن الحديث وتخريجه وشرحه والفوائد المستنبطة منه.",
                        narrations = listOf(
                            HadithNarration(
                                id = "enc_item_$id",
                                collectionId = HadithCollection.HADEETH_ENC.id,
                                bookNameAr = "موسوعة الأحاديث النبوية",
                                compilerAr = "موسوعة الأحاديث النبوية",
                                matnAr = title,
                                rulingAr = "مخرّج ومشروح",
                                rulingScholarAr = "فريق موسوعة الأحاديث",
                                authenticity = HadithAuthenticity.SAHIH,
                                externalDetailId = id
                            )
                        ),
                        externalHadeethEncId = id
                    )
                )
            }
        }
        if (clusters.isNotEmpty() && cachedHadeethEncList == null) {
            cachedHadeethEncList = clusters
        }
        return clusters
    }

    private fun searchDorarApi(query: String): List<HadithNarration> {
        val cacheKey = normalizeArabicForSearch(query)
        dorarQueryCache[cacheKey]?.let { return it }

        val encoded = URLEncoder.encode(query, "UTF-8")
        val raw = executeGet("https://dorar.net/dorar_api.json?skey=$encoded") ?: return emptyList()
        val jsonBody = raw.trim().let { text ->
            if (!text.startsWith("{") && text.contains("(") && text.endsWith(")")) {
                val start = text.indexOf('(')
                val end = text.lastIndexOf(')')
                if (start in 0 until end) text.substring(start + 1, end) else text
            } else text
        }

        val out = mutableListOf<HadithNarration>()
        runCatching {
            val root = JSONObject(jsonBody)
            val ahadithAny = root.opt("ahadith")
            when (ahadithAny) {
                is JSONArray -> {
                    val limit = ahadithAny.length().coerceAtMost(25)
                    for (i in 0 until limit) {
                        val obj = ahadithAny.optJSONObject(i) ?: continue
                        val rawMatn = stripHtmlFast(obj.optString("h", obj.optString("th", "")))
                        if (rawMatn.isBlank()) continue
                        val (sanad, matn) = splitSanadAndMatn(rawMatn)
                        val grade = stripHtmlFast(obj.optString("grade", ""))
                        val book = stripHtmlFast(obj.optString("book", "الدرر السنية"))
                        val rawi = stripHtmlFast(obj.optString("rawi", ""))
                        val mohaddith = stripHtmlFast(obj.optString("mohaddith", "الدرر السنية"))
                        val num = stripHtmlFast(obj.optString("number_or_page", ""))
                        val expl = stripHtmlFast(obj.optString("explanation", ""))
                        out.add(
                            HadithNarration(
                                id = "dorar_arr_$i",
                                collectionId = mapBookNameToCollectionId(book),
                                bookNameAr = book.ifBlank { "الموسوعة الحديثية" },
                                compilerAr = mohaddith.ifBlank { "أهل الحديث" },
                                hadithNumber = num,
                                companionNarratorAr = rawi,
                                isnadChainAr = sanad,
                                matnAr = matn,
                                rulingAr = grade.ifBlank { "مخرّج" },
                                rulingScholarAr = mohaddith,
                                authenticity = classifyHadithAuthenticity(grade),
                                explanationAr = expl
                            )
                        )
                    }
                }
                is JSONObject -> {
                    val htmlResult = ahadithAny.optString("result", "")
                    out.addAll(parseDorarHtmlPayload(htmlResult))
                }
            }
        }
        if (out.isNotEmpty()) {
            dorarQueryCache[cacheKey] = out
        }
        return out
    }

    private fun parseDorarHtmlPayload(html: String): List<HadithNarration> {
        if (html.isBlank()) return emptyList()
        val blocks = html.split(DORAR_HADITH_SPLIT_REGEX).drop(1)
        val out = mutableListOf<HadithNarration>()
        blocks.take(20).forEachIndexed { idx, block ->
            val infoSplit = block.split(DORAR_INFO_SPLIT_REGEX)
            val hadithText = stripHtmlFast(infoSplit.firstOrNull().orEmpty())
                .replace(LEADING_INDEX_REGEX, "")
                .trim()
            if (hadithText.length < 10) return@forEachIndexed

            val infoText = stripHtmlFast(infoSplit.getOrNull(1).orEmpty())
            val rawi = extractField(infoText, "الراوي:", STOP_RAWI)
            val mohaddith = extractField(infoText, "المحدث:", STOP_MOHADDITH)
            val book = extractField(infoText, "المصدر:", STOP_BOOK)
            val number = extractField(infoText, "الصفحة أو الرقم:", STOP_NUMBER)
            val ruling = extractField(infoText, "خلاصة حكم المحدث:", STOP_RULING)
            val (sanad, matn) = splitSanadAndMatn(hadithText)

            out.add(
                HadithNarration(
                    id = "dorar_html_$idx",
                    collectionId = mapBookNameToCollectionId(book),
                    bookNameAr = book.ifBlank { "الموسوعة الحديثية (الدرر السنية)" },
                    compilerAr = mohaddith.ifBlank { "المحدثون" },
                    hadithNumber = number,
                    companionNarratorAr = rawi,
                    isnadChainAr = sanad,
                    matnAr = matn,
                    rulingAr = ruling.ifBlank { "مخرّج" },
                    rulingScholarAr = mohaddith.ifBlank { "الدرر السنية" },
                    authenticity = classifyHadithAuthenticity(ruling)
                )
            )
        }
        return out
    }

    private fun extractField(source: String, startLabel: String, stopLabels: List<String>): String {
        val startIdx = source.indexOf(startLabel)
        if (startIdx < 0) return ""
        val after = source.substring(startIdx + startLabel.length)
        var minStop = after.length
        for (stop in stopLabels) {
            val sIdx = after.indexOf(stop)
            if (sIdx in 0 until minStop) minStop = sIdx
        }
        return after.substring(0, minStop).trim().trim(':', '|', '-', '•')
    }

    private fun groupNarrationsIntoClusters(narrations: List<HadithNarration>): List<HadithCluster> {
        if (narrations.isEmpty()) return emptyList()
        val buckets = linkedMapOf<String, MutableList<HadithNarration>>()
        for (n in narrations) {
            val sig = buildMatnSignature(n.matnAr)
            buckets.getOrPut(sig) { mutableListOf() }.add(n)
        }
        var idx = 0
        return buckets.entries.map { (sig, list) ->
            val primary = list.first()
            val cleanTitle = primary.matnAr
                .replace(MULTI_SPACE_REGEX, " ")
                .trim()
                .take(72)
                .let { if (it.length >= 70) "$it..." else it }
            val distinctNarrations = list.distinctBy { "${it.collectionId}:${it.hadithNumber}:${it.matnAr.take(40)}" }
            HadithCluster(
                id = "dyn_${sig.hashCode()}_${idx++}",
                titleAr = cleanTitle,
                coreMatnAr = primary.matnAr,
                topicAr = primary.chapterTitleAr.ifBlank { primary.bookNameAr },
                explanationAr = distinctNarrations.firstOrNull { it.explanationAr.isNotBlank() }?.explanationAr
                    ?: buildDynamicScholarlySummary(distinctNarrations),
                narrations = distinctNarrations
            )
        }
    }

    private fun buildDynamicScholarlySummary(narrations: List<HadithNarration>): String {
        val primary = narrations.firstOrNull() ?: return ""
        val books = narrations.map { it.bookNameAr }.distinct().joinToString("، ")
        val rawis = narrations.mapNotNull { it.companionNarratorAr.takeIf(String::isNotBlank) }
            .distinct()
            .joinToString("، ")
        return buildString {
            append("حديث نبوي مروي في: ").append(books).append(". ")
            if (rawis.isNotBlank()) {
                append("رواه من الصحابة: ").append(rawis).append(". ")
            }
            if (primary.rulingAr.isNotBlank()) {
                append("درجة الحديث: ").append(primary.rulingAr)
                if (primary.rulingScholarAr.isNotBlank()) {
                    append(" (").append(primary.rulingScholarAr).append(")")
                }
                append(".")
            }
        }
    }

    private fun mergeClustersFast(
        primary: List<HadithCluster>,
        secondary: List<HadithCluster>
    ): List<HadithCluster> {
        if (secondary.isEmpty()) return primary
        val list = ArrayList<HadithCluster>(primary.size + secondary.size)
        val idIndex = HashMap<String, Int>(primary.size * 2 + 8)
        val sigIndex = HashMap<String, Int>(primary.size * 2 + 8)

        fun registerCluster(c: HadithCluster) {
            val pos = list.size
            list.add(c)
            idIndex[c.id] = pos
            val sig = buildMatnSignature(c.coreMatnAr)
            if (sig.length >= 12) sigIndex[sig] = pos
        }

        primary.forEach(::registerCluster)

        for (candidate in secondary) {
            val candSig = buildMatnSignature(candidate.coreMatnAr)
            val matchPos = idIndex[candidate.id]
                ?: (if (candSig.length >= 12) sigIndex[candSig] else null)

            if (matchPos != null) {
                val existing = list[matchPos]
                val combinedNarrations = (existing.narrations + candidate.narrations)
                    .distinctBy { "${it.collectionId}:${it.hadithNumber}:${it.bookNameAr}" }
                list[matchPos] = existing.copy(
                    narrations = combinedNarrations,
                    explanationAr = existing.explanationAr.ifBlank { candidate.explanationAr },
                    externalHadeethEncId = existing.externalHadeethEncId ?: candidate.externalHadeethEncId
                )
            } else {
                registerCluster(candidate)
            }
        }
        return list
    }

    private fun buildMatnSignature(matn: String): String {
        val norm = normalizeArabicForSearch(matn)
            .replace(NON_WORD_AR_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        return norm.split(' ').take(7).joinToString(" ")
    }

    private fun tokenizeArabicQuery(query: String): List<String> {
        val norm = normalizeArabicForSearch(query)
        return norm.split(WHITESPACE_REGEX).filter { it.length >= 2 }.ifEmpty { listOf(norm) }
    }

    private fun filterSeedByCollection(
        clusters: List<HadithCluster>,
        collection: HadithCollection
    ): List<HadithCluster> {
        if (collection == HadithCollection.ALL || collection == HadithCollection.HADEETH_ENC) {
            return clusters
        }
        return clusters.filter { cluster ->
            cluster.narrations.any { it.collectionId == collection.id }
        }
    }

    private fun countCollections(clusters: List<HadithCluster>): Int {
        val ids = HashSet<String>()
        for (c in clusters) {
            for (n in c.narrations) {
                ids.add(n.collectionId)
            }
        }
        return ids.size.coerceAtLeast(1)
    }

    private fun HadithNarration.toStandaloneCluster(): HadithCluster {
        val shortTitle = matnAr.replace(MULTI_SPACE_REGEX, " ").trim().take(72)
        return HadithCluster(
            id = "standalone_$id",
            titleAr = if (shortTitle.length >= 70) "$shortTitle..." else shortTitle,
            coreMatnAr = matnAr,
            topicAr = chapterTitleAr.ifBlank { bookNameAr },
            explanationAr = explanationAr.ifBlank {
                "مخرّج في $bookNameAr ($compilerAr)${if (hadithNumber.isNotBlank()) " برقم $hadithNumber" else ""}، والحكم عليه: $rulingAr."
            },
            narrations = listOf(this)
        )
    }

    private fun extractCompanionFromSanad(sanad: String): String {
        val norm = sanad.trim()
        val m1 = COMPANION_PATTERN_1.find(norm)
        val c1 = m1?.groupValues?.getOrNull(1)?.trim().orEmpty()
        if (c1.length in 4..40) return c1
        val m2 = COMPANION_PATTERN_2.find(norm)
        val c2 = m2?.groupValues?.getOrNull(1)?.trim().orEmpty()
        if (c2.length in 4..40) return c2
        return ""
    }

    private fun mapBookNameToCollectionId(bookName: String): String {
        val n = normalizeArabicForSearch(bookName)
        return when {
            n.contains("البخاري") -> HadithCollection.BUKHARI.id
            n.contains("مسلم") -> HadithCollection.MUSLIM.id
            n.contains("ابو داود") || n.contains("ابي داود") -> HadithCollection.ABU_DAWUD.id
            n.contains("الترمذي") -> HadithCollection.TIRMIDHI.id
            n.contains("النسائي") -> HadithCollection.NASAI.id
            n.contains("ابن ماجه") -> HadithCollection.IBN_MAJAH.id
            n.contains("مالك") || n.contains("الموطا") -> HadithCollection.MALIK.id
            n.contains("احمد") -> HadithCollection.AHMAD.id
            n.contains("النووي") -> HadithCollection.NAWAWI.id
            else -> HadithCollection.HADEETH_ENC.id
        }
    }

    private fun executeGet(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json, text/plain, */*")
                .header("User-Agent", "AlDanafIslamicApp/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    private fun cleanPlainTextFast(input: String): String {
        if (input.isEmpty()) return ""
        return input.replace("\u200F", "").trim()
    }

    private fun stripHtmlFast(input: String): String {
        if (input.isBlank()) return ""
        if (!input.contains('<') && !input.contains('&')) {
            return input.replace('\u00A0', ' ').replace(MULTI_SPACE_REGEX, " ").trim()
        }
        return input
            .replace(BR_TAG_REGEX, "\n")
            .replace(P_CLOSE_TAG_REGEX, "\n")
            .replace(ANY_HTML_TAG_REGEX, " ")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&amp;", "&")
            .replace('\u00A0', ' ')
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
    }

    companion object {
        private const val MAX_UI_CLUSTERS = 45

        private val WHITESPACE_REGEX = Regex("\\s+")
        private val MULTI_SPACE_REGEX = Regex("[ \\t]+")
        private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")
        private val NON_WORD_AR_REGEX = Regex("[^\\p{IsArabic}a-zA-Z0-9\\s]")
        private val DORAR_HADITH_SPLIT_REGEX = Regex("<div[^>]*class=[\"']hadith[\"'][^>]*>", RegexOption.IGNORE_CASE)
        private val DORAR_INFO_SPLIT_REGEX = Regex("<div[^>]*class=[\"']hadith-info[\"'][^>]*>", RegexOption.IGNORE_CASE)
        private val LEADING_INDEX_REGEX = Regex("^\\d+\\s*-\\s*")
        private val BR_TAG_REGEX = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
        private val P_CLOSE_TAG_REGEX = Regex("</p>", RegexOption.IGNORE_CASE)
        private val ANY_HTML_TAG_REGEX = Regex("<[^>]+>")
        private val COMPANION_PATTERN_1 = Regex("(?:عَنْ|عن)\\s+([^،,]+?)\\s+(?:رَضِيَ|رضي|أَنَّ|أن|قَالَ|قال|عَنِ|عن)")
        private val COMPANION_PATTERN_2 = Regex("سَمِعْتُ\\s+([^،,]+?)\\s+(?:عَلَى|يَقُولُ|قَالَ)")

        private val STOP_RAWI = listOf("المحدث:", "المصدر:", "الصفحة")
        private val STOP_MOHADDITH = listOf("المصدر:", "الصفحة", "خلاصة")
        private val STOP_BOOK = listOf("الصفحة", "خلاصة", "التخريج")
        private val STOP_NUMBER = listOf("خلاصة", "التخريج")
        private val STOP_RULING = listOf("التخريج", "شرح")
    }
}
