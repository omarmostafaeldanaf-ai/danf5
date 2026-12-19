package com.example.data.local

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface as ComposeTypeface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

data class QcfWord(
    val surahId: Int,
    val ayahNumber: Int,
    val lineNumber: Int,
    val codeV2: String,
    val textUthmani: String,
    val isVerseEnd: Boolean
)

data class QcfSurahHeader(
    val surahId: Int,
    val headerLine: Int,
    val basmalahLine: Int?
)

data class QcfMushafPageData(
    val pageNumber: Int,
    val lines: Map<Int, List<QcfWord>>,
    val surahHeaders: List<QcfSurahHeader>,
    val fontFamily: FontFamily?,
    val androidTypeface: Typeface? = null
)

data class MushafFontDownloadState(
    val downloadedCount: Int = 0,
    val totalCount: Int = MushafPageCacheManager.TOTAL_REMOTE_PAGES,
    val isDownloading: Boolean = false,
    val isPaused: Boolean = false,
    val isComplete: Boolean = false,
    val isInitialized: Boolean = false,
    val failedPagesCount: Int = 0,
    val errorMessageAr: String? = null
) {
    val progress: Float
        get() = if (totalCount <= 0) 0f else (downloadedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    val percent: Int
        get() = (progress * 100f).toInt().coerceIn(0, 100)
}

class MushafPageCacheManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cacheDir = File(context.filesDir, "mushaf_cache").apply { mkdirs() }
    private val memoryCache = ConcurrentHashMap<Int, QcfMushafPageData>()
    private val inFlightMutexes = ConcurrentHashMap<Int, Mutex>()
    private val indexMutex = Mutex()
    private val bulkDownloadMutex = Mutex()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(8, 30, TimeUnit.SECONDS))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var pagesRootJson: JSONObject? = null

    @Volatile
    private var cachedBasmalahFont: FontFamily? = null

    @Volatile
    private var cachedBasmalahTypeface: Typeface? = null

    @Volatile
    private var cancelBulkRequested: Boolean = false

    private val _downloadState = MutableStateFlow(MushafFontDownloadState())
    val downloadState: StateFlow<MushafFontDownloadState> = _downloadState.asStateFlow()

    init {
        refreshCompletionSnapshotFast()
    }

    /**
     * Fast synchronous check used at app launch so completed installs enter Home immediately
     * without scanning all 603 files on the main thread.
     */
    private fun refreshCompletionSnapshotFast() {
        val markedDone = prefs.getBoolean(KEY_ALL_FONTS_DOWNLOADED, false)
        val spotCheckOk = markedDone &&
            isValidTtfFile(File(cacheDir, "p2.ttf")) &&
            isValidTtfFile(File(cacheDir, "p120.ttf")) &&
            isValidTtfFile(File(cacheDir, "p302.ttf")) &&
            isValidTtfFile(File(cacheDir, "p533.ttf")) &&
            isValidTtfFile(File(cacheDir, "p570.ttf")) &&
            isValidTtfFile(File(cacheDir, "p604.ttf"))
        if (markedDone && !spotCheckOk) {
            prefs.edit().putBoolean(KEY_ALL_FONTS_DOWNLOADED, false).apply()
        }
        val persistedCount = prefs.getInt(KEY_DOWNLOADED_COUNT, 0).coerceIn(0, TOTAL_REMOTE_PAGES)
        _downloadState.value = MushafFontDownloadState(
            downloadedCount = if (spotCheckOk) TOTAL_REMOTE_PAGES else persistedCount,
            totalCount = TOTAL_REMOTE_PAGES,
            isComplete = spotCheckOk,
            isInitialized = true
        )
    }

    fun areAllFontsReady(): Boolean {
        return _downloadState.value.isComplete
    }

    suspend fun refreshDownloadedCountFromDisk(): Int = withContext(Dispatchers.IO) {
        var count = 0
        for (page in 2..604) {
            if (isValidTtfFile(File(cacheDir, "p$page.ttf"))) {
                count++
            }
        }
        val complete = count >= TOTAL_REMOTE_PAGES
        prefs.edit()
            .putInt(KEY_DOWNLOADED_COUNT, count)
            .putBoolean(KEY_ALL_FONTS_DOWNLOADED, complete)
            .apply()
        _downloadState.value = _downloadState.value.copy(
            downloadedCount = count,
            isComplete = complete,
            isInitialized = true
        )
        count
    }

    fun requestPauseDownload() {
        cancelBulkRequested = true
    }

    suspend fun downloadAllFonts(maxConcurrency: Int = 4) = bulkDownloadMutex.withLock {
        withContext(Dispatchers.IO) {
            cancelBulkRequested = false
            ensurePagesIndexLoaded()

            val missingPages = ArrayList<Int>(TOTAL_REMOTE_PAGES)
            var alreadyDone = 0
            for (page in 2..604) {
                val target = File(cacheDir, "p$page.ttf")
                if (isValidTtfFile(target)) {
                    alreadyDone++
                } else {
                    if (target.exists()) runCatching { target.delete() }
                    missingPages.add(page)
                }
            }

            if (missingPages.isEmpty()) {
                prefs.edit()
                    .putInt(KEY_DOWNLOADED_COUNT, TOTAL_REMOTE_PAGES)
                    .putBoolean(KEY_ALL_FONTS_DOWNLOADED, true)
                    .apply()
                _downloadState.value = MushafFontDownloadState(
                    downloadedCount = TOTAL_REMOTE_PAGES,
                    totalCount = TOTAL_REMOTE_PAGES,
                    isDownloading = false,
                    isPaused = false,
                    isComplete = true,
                    isInitialized = true
                )
                return@withContext
            }

            val completedCounter = AtomicInteger(alreadyDone)
            val newSuccessCounter = AtomicInteger(0)
            val failedCounter = AtomicInteger(0)
            val consecutiveFailures = AtomicInteger(0)

            _downloadState.value = MushafFontDownloadState(
                downloadedCount = alreadyDone,
                totalCount = TOTAL_REMOTE_PAGES,
                isDownloading = true,
                isPaused = false,
                isComplete = false,
                isInitialized = true,
                failedPagesCount = 0,
                errorMessageAr = null
            )

            val semaphore = Semaphore(maxConcurrency.coerceIn(1, 6))
            val retryList = java.util.Collections.synchronizedList(mutableListOf<Int>())

            try {
                // Pass 1: primary CDN with conservative concurrency to avoid CDN drops/throttling
                coroutineScope {
                    missingPages.forEach { page ->
                        launch {
                            semaphore.withPermit {
                                if (cancelBulkRequested || consecutiveFailures.get() >= OFFLINE_ABORT_THRESHOLD) {
                                    return@withPermit
                                }
                                val ok = downloadPageFontWithRetry(page)
                                if (ok) {
                                    consecutiveFailures.set(0)
                                    newSuccessCounter.incrementAndGet()
                                    val done = completedCounter.incrementAndGet()
                                    if (done % 5 == 0 || done == TOTAL_REMOTE_PAGES) {
                                        prefs.edit().putInt(KEY_DOWNLOADED_COUNT, done).apply()
                                    }
                                    _downloadState.value = _downloadState.value.copy(
                                        downloadedCount = done,
                                        isDownloading = true,
                                        errorMessageAr = null
                                    )
                                } else {
                                    retryList.add(page)
                                    consecutiveFailures.incrementAndGet()
                                }
                            }
                        }
                    }
                }

                // Pass 2: retry any transiently failed pages cleanly one-by-one from backup CDN
                if (!cancelBulkRequested && consecutiveFailures.get() < OFFLINE_ABORT_THRESHOLD && retryList.isNotEmpty()) {
                    for (page in retryList.toList()) {
                        if (cancelBulkRequested) break
                        if (downloadPageFontOnce(page, BACKUP_FONT_CDN_BASE) ||
                            downloadPageFontOnce(page, PRIMARY_FONT_CDN_BASE)
                        ) {
                            newSuccessCounter.incrementAndGet()
                            val done = completedCounter.incrementAndGet()
                            prefs.edit().putInt(KEY_DOWNLOADED_COUNT, done).apply()
                            _downloadState.value = _downloadState.value.copy(
                                downloadedCount = done,
                                isDownloading = true,
                                errorMessageAr = null
                            )
                        } else {
                            failedCounter.incrementAndGet()
                        }
                    }
                } else {
                    failedCounter.addAndGet(retryList.size)
                }
            } catch (ce: CancellationException) {
                cancelBulkRequested = true
                throw ce
            } finally {
                val finalDone = completedCounter.get().coerceIn(0, TOTAL_REMOTE_PAGES)
                val complete = finalDone >= TOTAL_REMOTE_PAGES
                val wasAbortedOffline = !cancelBulkRequested &&
                    consecutiveFailures.get() >= OFFLINE_ABORT_THRESHOLD &&
                    !complete
                val failedCount = failedCounter.get()

                prefs.edit()
                    .putInt(KEY_DOWNLOADED_COUNT, finalDone)
                    .putBoolean(KEY_ALL_FONTS_DOWNLOADED, complete)
                    .apply()

                val errorMsg = when {
                    complete -> null
                    cancelBulkRequested -> null
                    wasAbortedOffline && newSuccessCounter.get() == 0 ->
                        "لا يوجد اتصال بالإنترنت حالياً. تأكد من الاتصال ثم اضغط إعادة المحاولة."
                    wasAbortedOffline ->
                        "انقطع الاتصال بالإنترنت. تم حفظ $finalDone صفحة، اضغط استكمال التحميل عند عودة الشبكة."
                    failedCount > 0 ->
                        "تعذر تحميل $failedCount صفحة مؤقتاً. اضغط إعادة المحاولة لاستكمال النواقص."
                    else -> null
                }

                _downloadState.value = MushafFontDownloadState(
                    downloadedCount = finalDone,
                    totalCount = TOTAL_REMOTE_PAGES,
                    isDownloading = false,
                    isPaused = cancelBulkRequested && !complete,
                    isComplete = complete,
                    isInitialized = true,
                    failedPagesCount = failedCount,
                    errorMessageAr = errorMsg
                )
            }
        }
    }

    fun getBasmalahQcfFont(): FontFamily? {
        cachedBasmalahFont?.let { return it }
        val loaded = loadDirectAssetFont("p1.ttf")
        if (loaded != null) {
            cachedBasmalahFont = loaded.first
            cachedBasmalahTypeface = loaded.second
        }
        return loaded?.first
    }

    fun getBasmalahQcfTypeface(): Typeface? {
        cachedBasmalahTypeface?.let { return it }
        val loaded = loadDirectAssetFont("p1.ttf")
        if (loaded != null) {
            cachedBasmalahFont = loaded.first
            cachedBasmalahTypeface = loaded.second
        }
        return loaded?.second
    }

    fun getCachedPage(pageNumber: Int): QcfMushafPageData? {
        val page = pageNumber.coerceIn(1, 604)
        return memoryCache[page]?.takeIf { it.fontFamily != null }
    }

    suspend fun getOrLoadPage(pageNumber: Int): QcfMushafPageData? {
        val page = pageNumber.coerceIn(1, 604)
        memoryCache[page]?.let { cached ->
            if (cached.fontFamily != null) return cached
        }

        val mutex = inFlightMutexes.getOrPut(page) { Mutex() }
        return mutex.withLock {
            memoryCache[page]?.let { cached ->
                if (cached.fontFamily != null) return@withLock cached
            }

            withContext(Dispatchers.IO) {
                val root = ensurePagesIndexLoaded() ?: return@withContext null
                val pageVerses = root.optJSONArray(page.toString()) ?: return@withContext null
                val loadedFont = loadOrFetchPageFont(page) ?: return@withContext null
                val parsed = parseCompactPageJson(page, pageVerses, loadedFont.first, loadedFont.second)
                if (parsed != null) {
                    memoryCache[page] = parsed
                    if (page == 1 && cachedBasmalahFont == null) {
                        cachedBasmalahFont = loadedFont.first
                        cachedBasmalahTypeface = loadedFont.second
                    }
                    trimMemoryCacheIfNeeded(centerPage = page)
                }
                parsed
            }
        }
    }

    private fun trimMemoryCacheIfNeeded(centerPage: Int) {
        if (memoryCache.size <= 45) return
        val keysToRemove = memoryCache.keys
            .sortedByDescending { abs(it - centerPage) }
            .take(memoryCache.size - 35)
        keysToRemove.forEach { memoryCache.remove(it) }
    }

    suspend fun prefetchAround(pageNumber: Int) {
        val targets = listOf(
            pageNumber,
            pageNumber + 1,
            pageNumber - 1,
            pageNumber + 2,
            pageNumber - 2,
            pageNumber + 3
        ).distinct().filter { it in 1..604 }

        coroutineScope {
            targets.forEach { p ->
                if (getCachedPage(p) == null && (p == 1 || isValidTtfFile(File(cacheDir, "p$p.ttf")))) {
                    launch {
                        runCatching { getOrLoadPage(p) }
                    }
                }
            }
        }
    }

    suspend fun warmupAllFontsInBackground() {
        withContext(Dispatchers.IO) {
            ensurePagesIndexLoaded()
            getBasmalahQcfFont()
        }
    }

    private suspend fun ensurePagesIndexLoaded(): JSONObject? {
        pagesRootJson?.let { return it }
        return indexMutex.withLock {
            pagesRootJson?.let { return@withLock it }
            val text = runCatching {
                context.assets.open("qcf_pages.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
            }.getOrNull() ?: return@withLock null
            val parsed = runCatching { JSONObject(text) }.getOrNull()
            pagesRootJson = parsed
            parsed
        }
    }

    private fun loadOrFetchPageFont(page: Int): Pair<FontFamily, Typeface>? {
        if (page == 1) {
            loadDirectAssetFont("p1.ttf")?.let { return it }
        }

        val fontFile = File(cacheDir, "p$page.ttf")
        if (isValidTtfFile(fontFile)) {
            createComposeFontFamilyFromFile(fontFile)?.let { return it }
        } else if (fontFile.exists()) {
            runCatching { fontFile.delete() }
        }

        // On-demand single page fallback when user skipped initial download but is online
        if (downloadPageFontOnce(page, PRIMARY_FONT_CDN_BASE) ||
            downloadPageFontOnce(page, BACKUP_FONT_CDN_BASE)
        ) {
            if (isValidTtfFile(fontFile)) {
                return createComposeFontFamilyFromFile(fontFile)
            }
        }
        return null
    }

    private fun downloadPageFontWithRetry(page: Int): Boolean {
        val fontFile = File(cacheDir, "p$page.ttf")
        if (isValidTtfFile(fontFile)) return true
        if (downloadPageFontOnce(page, PRIMARY_FONT_CDN_BASE)) return true
        if (cancelBulkRequested) return false
        return downloadPageFontOnce(page, BACKUP_FONT_CDN_BASE)
    }

    private fun downloadPageFontOnce(page: Int, baseUrl: String): Boolean {
        val target = File(cacheDir, "p$page.ttf")
        val tmp = File(cacheDir, "p$page.ttf.tmp")
        val url = fontUrlForPage(page, baseUrl)

        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "font/ttf,application/octet-stream,*/*")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val body = response.body ?: return@use false
                val expectedLength = body.contentLength()
                if (tmp.exists()) tmp.delete()
                var bytesWritten = 0L
                body.byteStream().use { input ->
                    tmp.outputStream().use { output ->
                        val buffer = ByteArray(16_384)
                        var read = input.read(buffer)
                        while (read != -1) {
                            output.write(buffer, 0, read)
                            bytesWritten += read
                            read = input.read(buffer)
                        }
                        output.flush()
                    }
                }
                val lengthMatches = expectedLength <= 0L || bytesWritten == expectedLength
                if (lengthMatches && isValidTtfFile(tmp) && canCreateTypefaceFromFile(tmp)) {
                    if (target.exists()) target.delete()
                    val renamed = tmp.renameTo(target)
                    if (renamed) {
                        memoryCache.remove(page)
                    }
                    renamed
                } else {
                    tmp.delete()
                    false
                }
            }
        }.getOrElse {
            runCatching { if (tmp.exists()) tmp.delete() }
            false
        }
    }

    private fun loadDirectAssetFont(assetName: String): Pair<FontFamily, Typeface>? {
        return runCatching {
            val tf = Typeface.createFromAsset(context.assets, assetName)
            if (tf == null || tf == Typeface.DEFAULT) return null
            FontFamily(ComposeTypeface(tf)) to tf
        }.getOrNull()
    }

    private fun createComposeFontFamilyFromFile(file: File): Pair<FontFamily, Typeface>? {
        return runCatching {
            val tf = Typeface.createFromFile(file)
            if (tf == null || tf == Typeface.DEFAULT) return null
            FontFamily(ComposeTypeface(tf)) to tf
        }.getOrNull()
    }

    private fun canCreateTypefaceFromFile(file: File): Boolean {
        return runCatching {
            val tf = Typeface.createFromFile(file)
            tf != null && tf != Typeface.DEFAULT
        }.getOrDefault(false)
    }

    /**
     * Validates SFNT header, full table directory bounds, and cmap table presence
     * so truncated or corrupted downloads can never be cached or treated as complete.
     */
    private fun isValidTtfFile(file: File): Boolean {
        if (!file.exists()) return false
        val fileLen = file.length()
        if (fileLen < 20_000L) return false
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(12)
                if (input.read(header) < 12) return false
                if (!isValidTtfHeader(header)) return false
                val numTables = ((header[4].toInt() and 0xFF) shl 8) or (header[5].toInt() and 0xFF)
                if (numTables !in 1..64) return false
                val dirSize = numTables * 16
                if (12L + dirSize > fileLen) return false
                val dir = ByteArray(dirSize)
                var dirRead = 0
                while (dirRead < dirSize) {
                    val r = input.read(dir, dirRead, dirSize - dirRead)
                    if (r <= 0) return false
                    dirRead += r
                }
                var hasCmap = false
                for (i in 0 until numTables) {
                    val base = i * 16
                    val isCmap = dir[base] == 'c'.code.toByte() &&
                        dir[base + 1] == 'm'.code.toByte() &&
                        dir[base + 2] == 'a'.code.toByte() &&
                        dir[base + 3] == 'p'.code.toByte()
                    val offset = readUInt32BE(dir, base + 8)
                    val length = readUInt32BE(dir, base + 12)
                    if (offset < 0L || length < 0L || offset + length > fileLen) {
                        return false
                    }
                    if (isCmap && length > 4L) {
                        hasCmap = true
                    }
                }
                hasCmap
            }
        }.getOrDefault(false)
    }

    private fun readUInt32BE(buf: ByteArray, offset: Int): Long {
        return ((buf[offset].toLong() and 0xFFL) shl 24) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 8) or
            (buf[offset + 3].toLong() and 0xFFL)
    }

    private fun isValidTtfHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        val isTrueType = b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00
        val isOpenType = b0 == 0x4F && b1 == 0x54 && b2 == 0x54 && b3 == 0x4F
        val isTrueTag = b0 == 0x74 && b1 == 0x72 && b2 == 0x75 && b3 == 0x65
        return isTrueType || isOpenType || isTrueTag
    }

    private fun parseCompactPageJson(
        pageNumber: Int,
        versesArr: JSONArray,
        fontFamily: FontFamily,
        androidTypeface: Typeface
    ): QcfMushafPageData? {
        return runCatching {
            val lineMap = HashMap<Int, MutableList<QcfWord>>(15)
            val surahHeaders = mutableListOf<QcfSurahHeader>()

            for (i in 0 until versesArr.length()) {
                val vArr = versesArr.getJSONArray(i)
                val surahId = vArr.getInt(0)
                val ayahNum = vArr.getInt(1)
                val wordsArr = vArr.getJSONArray(2)

                var firstWordLine = 1
                for (j in 0 until wordsArr.length()) {
                    val wArr = wordsArr.getJSONArray(j)
                    val lineNum = wArr.optInt(0, 1).coerceIn(1, 15)
                    if (j == 0) firstWordLine = lineNum
                    val isEnd = wArr.optInt(1, 0) == 1
                    val codeV2 = wArr.optString(2, "")
                    if (codeV2.isNotBlank()) {
                        lineMap.getOrPut(lineNum) { mutableListOf() }.add(
                            QcfWord(
                                surahId = surahId,
                                ayahNumber = ayahNum,
                                lineNumber = lineNum,
                                codeV2 = codeV2,
                                textUthmani = "",
                                isVerseEnd = isEnd
                            )
                        )
                    }
                }

                if (ayahNum == 1) {
                    val hasBasmalah = surahId != 1 && surahId != 9
                    val (headerLine, basmalahLine) = if (hasBasmalah) {
                        when {
                            firstWordLine >= 3 -> (firstWordLine - 2) to (firstWordLine - 1)
                            firstWordLine == 2 -> 0 to 1
                            else -> 0 to 0
                        }
                    } else {
                        val hLine = (firstWordLine - 1).coerceAtLeast(0)
                        hLine to null
                    }
                    surahHeaders.add(
                        QcfSurahHeader(
                            surahId = surahId,
                            headerLine = headerLine,
                            basmalahLine = basmalahLine
                        )
                    )
                }
            }

            QcfMushafPageData(
                pageNumber = pageNumber,
                lines = lineMap,
                surahHeaders = surahHeaders,
                fontFamily = fontFamily,
                androidTypeface = androidTypeface
            )
        }.getOrNull()
    }

    companion object {
        const val TOTAL_REMOTE_PAGES = 603
        const val PRIMARY_FONT_CDN_BASE = "https://verses.quran.foundation/fonts/quran/hafs/v2/ttf"
        const val BACKUP_FONT_CDN_BASE = "https://quran.com/fonts/quran/hafs/v2/ttf"
        private const val PREFS_NAME = "mushaf_fonts_prefs"
        private const val KEY_ALL_FONTS_DOWNLOADED = "all_downloaded_v3"
        private const val KEY_DOWNLOADED_COUNT = "downloaded_count_v3"
        private const val OFFLINE_ABORT_THRESHOLD = 10

        internal fun fontUrlForPage(page: Int, baseUrl: String = PRIMARY_FONT_CDN_BASE): String {
            return "$baseUrl/p$page.ttf"
        }
    }
}
