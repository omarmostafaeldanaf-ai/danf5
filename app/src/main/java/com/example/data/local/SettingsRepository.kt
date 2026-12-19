package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeStyle
import com.example.data.model.BookmarkSlot
import com.example.data.model.CalculationMethod
import com.example.data.model.KhatmahPlan
import com.example.data.model.Madhab
import com.example.data.model.MultiBookmarksState
import com.example.data.model.OFFLINE_RECITERS
import com.example.data.model.PRESET_CITIES
import com.example.data.model.QuranBookmark
import com.example.data.model.QuranFontWeight
import com.example.data.model.QuranReadMode
import com.example.data.model.UserLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aldanaf_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val APP_THEME_STYLE = stringPreferencesKey("app_theme_style")
        val QURAN_READ_MODE = stringPreferencesKey("quran_read_mode")
        val QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")
        val QURAN_FONT_WEIGHT = stringPreferencesKey("quran_font_weight")
        val SELECTED_SHEIKH_ID = stringPreferencesKey("selected_sheikh_id")
        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val MADHAB = stringPreferencesKey("madhab")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val CITY_NAME = stringPreferencesKey("city_name")
        val IS_GPS_RESOLVED = booleanPreferencesKey("is_gps_resolved")
        val TIME_ZONE_ID = stringPreferencesKey("time_zone_id")
        val ENABLED_ADHAN_PRAYERS = stringSetPreferencesKey("enabled_adhan_prayers")
        val FULL_SCREEN_ADHAN = booleanPreferencesKey("full_screen_adhan")

        val BM_SURAH_ID = intPreferencesKey("bm_surah_id")
        val BM_SURAH_NAME = stringPreferencesKey("bm_surah_name")
        val BM_AYAH_NUMBER = intPreferencesKey("bm_ayah_number")
        val BM_PAGE = intPreferencesKey("bm_page")
        val BM_JUZ = intPreferencesKey("bm_juz")
        val BM_HIZB_QUARTER = intPreferencesKey("bm_hizb_quarter")
        val BM_SNIPPET = stringPreferencesKey("bm_snippet")

        val ADHKAR_PROGRESS_DAY = stringPreferencesKey("adhkar_progress_day")
        val ADHKAR_COUNTS_SERIALIZED = stringPreferencesKey("adhkar_counts_serialized")
        val TASBEEH_PHRASE_ID = stringPreferencesKey("tasbeeh_phrase_id")
        val TASBEEH_COUNT = intPreferencesKey("tasbeeh_count")
        val TASBEEH_TOTAL = intPreferencesKey("tasbeeh_total")
        val FAVORITE_RADIO_IDS = stringSetPreferencesKey("favorite_radio_ids")
        val HIJRI_DAY_OFFSET = intPreferencesKey("hijri_day_offset")

        val BM_WIRD_JSON = stringPreferencesKey("bm_wird_json")
        val BM_MEMO_JSON = stringPreferencesKey("bm_memo_json")

        val KHATMAH_ACTIVE = booleanPreferencesKey("khatmah_active")
        val KHATMAH_TARGET_DAYS = intPreferencesKey("khatmah_target_days")
        val KHATMAH_CURRENT_PAGE = intPreferencesKey("khatmah_current_page")
        val KHATMAH_COMPLETED_DAYS = intPreferencesKey("khatmah_completed_days")
        val KHATMAH_LAST_DAY_KEY = stringPreferencesKey("khatmah_last_day_key")
        val KHATMAH_IS_COMPLETED = booleanPreferencesKey("khatmah_is_completed")

        val OFFLINE_RECITER_ID = stringPreferencesKey("offline_reciter_id")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        mapPreferences(prefs)
    }

    val adhkarProgressFlow: Flow<Map<String, Int>> = context.dataStore.data.map { prefs ->
        val todayKey = currentDayKey()
        if (prefs[Keys.ADHKAR_PROGRESS_DAY] == todayKey) {
            decodeCounts(prefs[Keys.ADHKAR_COUNTS_SERIALIZED].orEmpty())
        } else {
            emptyMap()
        }
    }

    val tasbeehStateFlow: Flow<Triple<String, Int, Int>> = context.dataStore.data.map { prefs ->
        Triple(
            prefs[Keys.TASBEEH_PHRASE_ID] ?: "subhanallah",
            prefs[Keys.TASBEEH_COUNT] ?: 0,
            prefs[Keys.TASBEEH_TOTAL] ?: 0
        )
    }

    val multiBookmarksFlow: Flow<MultiBookmarksState> = context.dataStore.data.map { prefs ->
        val defaultBm = QuranBookmark()
        val reading = QuranBookmark(
            surahId = prefs[Keys.BM_SURAH_ID] ?: defaultBm.surahId,
            surahName = prefs[Keys.BM_SURAH_NAME] ?: defaultBm.surahName,
            ayahNumberInSurah = prefs[Keys.BM_AYAH_NUMBER] ?: defaultBm.ayahNumberInSurah,
            page = prefs[Keys.BM_PAGE] ?: defaultBm.page,
            juz = prefs[Keys.BM_JUZ] ?: defaultBm.juz,
            hizbQuarter = prefs[Keys.BM_HIZB_QUARTER] ?: defaultBm.hizbQuarter,
            snippet = prefs[Keys.BM_SNIPPET] ?: defaultBm.snippet
        )
        MultiBookmarksState(
            reading = reading,
            wird = decodeBookmarkJson(prefs[Keys.BM_WIRD_JSON]),
            memorization = decodeBookmarkJson(prefs[Keys.BM_MEMO_JSON])
        )
    }

    val khatmahPlanFlow: Flow<KhatmahPlan> = context.dataStore.data.map { prefs ->
        KhatmahPlan(
            isActive = prefs[Keys.KHATMAH_ACTIVE] ?: false,
            targetDays = (prefs[Keys.KHATMAH_TARGET_DAYS] ?: 30).coerceIn(3, 365),
            currentPage = (prefs[Keys.KHATMAH_CURRENT_PAGE] ?: 1).coerceIn(1, 604),
            completedDaysCount = (prefs[Keys.KHATMAH_COMPLETED_DAYS] ?: 0).coerceAtLeast(0),
            lastCompletedDayKey = prefs[Keys.KHATMAH_LAST_DAY_KEY].orEmpty(),
            isCompleted = prefs[Keys.KHATMAH_IS_COMPLETED] ?: false
        )
    }

    val selectedOfflineReciterIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.OFFLINE_RECITER_ID] ?: OFFLINE_RECITERS.first().id
    }

    suspend fun getSettingsSnapshot(): AppSettings = mapPreferences(context.dataStore.data.first())

    private fun mapPreferences(prefs: Preferences): AppSettings {
        val defaultBm = QuranBookmark()
        val rawDark = prefs[Keys.IS_DARK_MODE] ?: false
        val savedStyle = AppThemeStyle.fromId(prefs[Keys.APP_THEME_STYLE])
            ?: if (rawDark) AppThemeStyle.BLACK_EMERALD else AppThemeStyle.BEIGE_OLIVE
        return AppSettings(
            isDarkMode = savedStyle.isDark,
            themeStyle = savedStyle,
            quranReadMode = QuranReadMode.fromId(prefs[Keys.QURAN_READ_MODE] ?: QuranReadMode.MUSHAF.id),
            quranFontSizeSp = (prefs[Keys.QURAN_FONT_SIZE] ?: 22f).coerceIn(16f, 34f),
            quranFontWeight = QuranFontWeight.fromId(prefs[Keys.QURAN_FONT_WEIGHT]),
            selectedSheikhId = prefs[Keys.SELECTED_SHEIKH_ID] ?: "mulla",
            calculationMethod = CalculationMethod.fromId(prefs[Keys.CALCULATION_METHOD] ?: CalculationMethod.EGYPTIAN.id),
            madhab = Madhab.fromId(prefs[Keys.MADHAB] ?: Madhab.SHAFI.id),
            location = run {
                val cityName = prefs[Keys.CITY_NAME] ?: "القاهرة، مصر"
                val savedTz = prefs[Keys.TIME_ZONE_ID]
                val resolvedTz = savedTz?.takeIf { it.isNotBlank() }
                    ?: PRESET_CITIES.firstOrNull { it.nameAr == cityName }?.timeZoneId
                    ?: java.util.TimeZone.getDefault().id
                UserLocation(
                    latitude = prefs[Keys.LATITUDE] ?: 30.0444,
                    longitude = prefs[Keys.LONGITUDE] ?: 31.2357,
                    cityName = cityName,
                    isGpsResolved = prefs[Keys.IS_GPS_RESOLVED] ?: false,
                    timeZoneId = resolvedTz
                )
            },
            enabledAdhanPrayers = prefs[Keys.ENABLED_ADHAN_PRAYERS]
                ?: setOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
            fullScreenAdhanEnabled = prefs[Keys.FULL_SCREEN_ADHAN] ?: true,
            bookmark = QuranBookmark(
                surahId = prefs[Keys.BM_SURAH_ID] ?: defaultBm.surahId,
                surahName = prefs[Keys.BM_SURAH_NAME] ?: defaultBm.surahName,
                ayahNumberInSurah = prefs[Keys.BM_AYAH_NUMBER] ?: defaultBm.ayahNumberInSurah,
                page = prefs[Keys.BM_PAGE] ?: defaultBm.page,
                juz = prefs[Keys.BM_JUZ] ?: defaultBm.juz,
                hizbQuarter = prefs[Keys.BM_HIZB_QUARTER] ?: defaultBm.hizbQuarter,
                snippet = prefs[Keys.BM_SNIPPET] ?: defaultBm.snippet
            ),
            favoriteRadioIds = prefs[Keys.FAVORITE_RADIO_IDS] ?: emptySet(),
            hijriDayOffset = (prefs[Keys.HIJRI_DAY_OFFSET] ?: 0).coerceIn(-2, 2)
        )
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        context.dataStore.edit {
            it[Keys.APP_THEME_STYLE] = style.id
            it[Keys.IS_DARK_MODE] = style.isDark
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val currentStyle = AppThemeStyle.fromId(prefs[Keys.APP_THEME_STYLE])
                ?: if (prefs[Keys.IS_DARK_MODE] == true) AppThemeStyle.BLACK_EMERALD else AppThemeStyle.BEIGE_OLIVE
            val targetStyle = if (enabled) {
                if (currentStyle.isDark) currentStyle else AppThemeStyle.BLACK_EMERALD
            } else {
                if (!currentStyle.isDark) currentStyle else AppThemeStyle.BEIGE_OLIVE
            }
            prefs[Keys.IS_DARK_MODE] = enabled
            prefs[Keys.APP_THEME_STYLE] = targetStyle.id
        }
    }

    suspend fun setQuranReadMode(mode: QuranReadMode) {
        context.dataStore.edit { it[Keys.QURAN_READ_MODE] = mode.id }
    }

    suspend fun setQuranFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.QURAN_FONT_SIZE] = sizeSp.coerceIn(16f, 34f) }
    }

    suspend fun setQuranFontWeight(weight: QuranFontWeight) {
        context.dataStore.edit { it[Keys.QURAN_FONT_WEIGHT] = weight.id }
    }

    suspend fun resetExactMushafLayout() {
        context.dataStore.edit {
            it[Keys.QURAN_READ_MODE] = QuranReadMode.MUSHAF.id
            it[Keys.QURAN_FONT_SIZE] = com.example.data.model.EXACT_MUSHAF_FONT_SIZE_SP
        }
    }

    suspend fun setSelectedSheikh(sheikhId: String) {
        syncSelectedSheikhId(context, sheikhId)
        context.dataStore.edit { it[Keys.SELECTED_SHEIKH_ID] = sheikhId }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.dataStore.edit { it[Keys.CALCULATION_METHOD] = method.id }
    }

    suspend fun setMadhab(madhab: Madhab) {
        context.dataStore.edit { it[Keys.MADHAB] = madhab.id }
    }

    suspend fun setLocation(location: UserLocation) {
        context.dataStore.edit {
            it[Keys.LATITUDE] = location.latitude
            it[Keys.LONGITUDE] = location.longitude
            it[Keys.CITY_NAME] = location.cityName
            it[Keys.IS_GPS_RESOLVED] = location.isGpsResolved
            it[Keys.TIME_ZONE_ID] = location.timeZoneId
        }
    }

    suspend fun togglePrayerAdhan(prayerId: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_ADHAN_PRAYERS]
                ?: setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
            prefs[Keys.ENABLED_ADHAN_PRAYERS] = if (enabled) current + prayerId else current - prayerId
        }
    }

    suspend fun setFullScreenAdhan(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FULL_SCREEN_ADHAN] = enabled }
    }

    suspend fun saveBookmark(bookmark: QuranBookmark) {
        context.dataStore.edit {
            it[Keys.BM_SURAH_ID] = bookmark.surahId
            it[Keys.BM_SURAH_NAME] = bookmark.surahName
            it[Keys.BM_AYAH_NUMBER] = bookmark.ayahNumberInSurah
            it[Keys.BM_PAGE] = bookmark.page
            it[Keys.BM_JUZ] = bookmark.juz
            it[Keys.BM_HIZB_QUARTER] = bookmark.hizbQuarter
            it[Keys.BM_SNIPPET] = bookmark.snippet
        }
    }

    suspend fun toggleFavoriteRadio(stationId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_RADIO_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_RADIO_IDS] = if (stationId in current) {
                current - stationId
            } else {
                current + stationId
            }
        }
    }

    suspend fun setHijriDayOffset(offset: Int) {
        context.dataStore.edit { it[Keys.HIJRI_DAY_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun incrementDhikrCount(dhikrId: String, targetCount: Int) {
        context.dataStore.edit { prefs ->
            val today = currentDayKey()
            val map = if (prefs[Keys.ADHKAR_PROGRESS_DAY] == today) {
                decodeCounts(prefs[Keys.ADHKAR_COUNTS_SERIALIZED].orEmpty()).toMutableMap()
            } else {
                mutableMapOf()
            }
            val current = map[dhikrId] ?: 0
            if (current < targetCount) {
                map[dhikrId] = current + 1
            }
            prefs[Keys.ADHKAR_PROGRESS_DAY] = today
            prefs[Keys.ADHKAR_COUNTS_SERIALIZED] = encodeCounts(map)
        }
    }

    suspend fun resetDhikrCount(dhikrId: String) {
        context.dataStore.edit { prefs ->
            val today = currentDayKey()
            if (prefs[Keys.ADHKAR_PROGRESS_DAY] != today) return@edit
            val map = decodeCounts(prefs[Keys.ADHKAR_COUNTS_SERIALIZED].orEmpty()).toMutableMap()
            map.remove(dhikrId)
            prefs[Keys.ADHKAR_COUNTS_SERIALIZED] = encodeCounts(map)
        }
    }

    suspend fun resetDhikrCategory(dhikrIds: List<String>) {
        context.dataStore.edit { prefs ->
            val today = currentDayKey()
            if (prefs[Keys.ADHKAR_PROGRESS_DAY] != today) return@edit
            val map = decodeCounts(prefs[Keys.ADHKAR_COUNTS_SERIALIZED].orEmpty()).toMutableMap()
            dhikrIds.forEach { map.remove(it) }
            prefs[Keys.ADHKAR_COUNTS_SERIALIZED] = encodeCounts(map)
        }
    }

    suspend fun selectTasbeehPhrase(phraseId: String) {
        context.dataStore.edit {
            it[Keys.TASBEEH_PHRASE_ID] = phraseId
            it[Keys.TASBEEH_COUNT] = 0
        }
    }

    suspend fun incrementTasbeeh() {
        context.dataStore.edit { prefs ->
            prefs[Keys.TASBEEH_COUNT] = (prefs[Keys.TASBEEH_COUNT] ?: 0) + 1
            prefs[Keys.TASBEEH_TOTAL] = (prefs[Keys.TASBEEH_TOTAL] ?: 0) + 1
        }
    }

    suspend fun resetCurrentTasbeeh() {
        context.dataStore.edit { it[Keys.TASBEEH_COUNT] = 0 }
    }

    suspend fun saveBookmarkForSlot(slot: BookmarkSlot, bookmark: QuranBookmark) {
        when (slot) {
            BookmarkSlot.READING -> saveBookmark(bookmark)
            BookmarkSlot.WIRD -> context.dataStore.edit {
                it[Keys.BM_WIRD_JSON] = encodeBookmarkJson(bookmark)
            }
            BookmarkSlot.MEMORIZATION -> context.dataStore.edit {
                it[Keys.BM_MEMO_JSON] = encodeBookmarkJson(bookmark)
            }
        }
    }

    suspend fun clearBookmarkSlot(slot: BookmarkSlot) {
        when (slot) {
            BookmarkSlot.READING -> saveBookmark(QuranBookmark())
            BookmarkSlot.WIRD -> context.dataStore.edit { it.remove(Keys.BM_WIRD_JSON) }
            BookmarkSlot.MEMORIZATION -> context.dataStore.edit { it.remove(Keys.BM_MEMO_JSON) }
        }
    }

    suspend fun startKhatmahPlan(targetDays: Int, startPage: Int = 1) {
        val safeDays = targetDays.coerceIn(3, 365)
        val safePage = startPage.coerceIn(1, 604)
        context.dataStore.edit {
            it[Keys.KHATMAH_ACTIVE] = true
            it[Keys.KHATMAH_TARGET_DAYS] = safeDays
            it[Keys.KHATMAH_CURRENT_PAGE] = safePage
            it[Keys.KHATMAH_COMPLETED_DAYS] = 0
            it[Keys.KHATMAH_LAST_DAY_KEY] = ""
            it[Keys.KHATMAH_IS_COMPLETED] = false
        }
    }

    suspend fun updateKhatmahTargetDays(targetDays: Int) {
        context.dataStore.edit {
            it[Keys.KHATMAH_ACTIVE] = true
            it[Keys.KHATMAH_TARGET_DAYS] = targetDays.coerceIn(3, 365)
        }
    }

    suspend fun advanceKhatmahProgress(nextPage: Int, markTodayCompleted: Boolean) {
        val todayKey = todayDayKey()
        context.dataStore.edit { prefs ->
            prefs[Keys.KHATMAH_ACTIVE] = true
            val reachedEnd = nextPage > 604
            prefs[Keys.KHATMAH_CURRENT_PAGE] = nextPage.coerceIn(1, 604)
            prefs[Keys.KHATMAH_IS_COMPLETED] = reachedEnd
            if (markTodayCompleted) {
                val prevKey = prefs[Keys.KHATMAH_LAST_DAY_KEY].orEmpty()
                if (prevKey != todayKey) {
                    prefs[Keys.KHATMAH_COMPLETED_DAYS] = (prefs[Keys.KHATMAH_COMPLETED_DAYS] ?: 0) + 1
                    prefs[Keys.KHATMAH_LAST_DAY_KEY] = todayKey
                }
            }
        }
    }

    suspend fun resetKhatmahPlan() {
        context.dataStore.edit {
            it[Keys.KHATMAH_ACTIVE] = false
            it[Keys.KHATMAH_CURRENT_PAGE] = 1
            it[Keys.KHATMAH_COMPLETED_DAYS] = 0
            it[Keys.KHATMAH_LAST_DAY_KEY] = ""
            it[Keys.KHATMAH_IS_COMPLETED] = false
        }
    }

    suspend fun setSelectedOfflineReciter(reciterId: String) {
        context.dataStore.edit { it[Keys.OFFLINE_RECITER_ID] = reciterId }
    }

    fun todayDayKey(): String = currentDayKey()

    private fun currentDayKey(): String {
        val cal = java.util.Calendar.getInstance()
        return "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.MONTH) + 1}-${cal.get(java.util.Calendar.DAY_OF_MONTH)}"
    }

    private fun decodeCounts(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val count = parts[1].toIntOrNull()
                if (count != null) parts[0] to count else null
            } else {
                null
            }
        }.toMap()
    }

    private fun encodeCounts(map: Map<String, Int>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value}" }

    private fun encodeBookmarkJson(bm: QuranBookmark): String {
        return JSONObject().apply {
            put("surahId", bm.surahId)
            put("surahName", bm.surahName)
            put("ayahNumberInSurah", bm.ayahNumberInSurah)
            put("page", bm.page)
            put("juz", bm.juz)
            put("hizbQuarter", bm.hizbQuarter)
            put("snippet", bm.snippet)
        }.toString()
    }

    private fun decodeBookmarkJson(raw: String?): QuranBookmark? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            QuranBookmark(
                surahId = obj.optInt("surahId", 1),
                surahName = obj.optString("surahName", "سُورَةُ ٱلْفَاتِحَةِ"),
                ayahNumberInSurah = obj.optInt("ayahNumberInSurah", 1),
                page = obj.optInt("page", 1),
                juz = obj.optInt("juz", 1),
                hizbQuarter = obj.optInt("hizbQuarter", 1),
                snippet = obj.optString("snippet", "")
            )
        }.getOrNull()
    }

    companion object {
        private const val ADHAN_SYNC_PREFS = "aldanaf_adhan_sync"
        private const val KEY_SYNC_SHEIKH_ID = "sync_selected_sheikh_id"

        fun syncSelectedSheikhId(context: Context, sheikhId: String) {
            runCatching {
                context.applicationContext
                    .getSharedPreferences(ADHAN_SYNC_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_SYNC_SHEIKH_ID, sheikhId)
                    .apply()
            }
        }

        fun getSyncedSheikhIdOrNull(context: Context): String? {
            return runCatching {
                context.applicationContext
                    .getSharedPreferences(ADHAN_SYNC_PREFS, Context.MODE_PRIVATE)
                    .getString(KEY_SYNC_SHEIKH_ID, null)
            }.getOrNull()
        }
    }
}
