package com.example.data.model

import kotlin.math.ceil
import kotlin.math.roundToInt

enum class BookmarkSlot(
    val id: String,
    val labelAr: String,
    val shortLabelAr: String,
    val descriptionAr: String
) {
    WIRD(
        id = "wird",
        labelAr = "علامة الورد",
        shortLabelAr = "الورد",
        descriptionAr = "موضع ورد الختمة اليومي"
    ),
    READING(
        id = "reading",
        labelAr = "علامة القراءة",
        shortLabelAr = "القراءة",
        descriptionAr = "آخر موضع تلاوة عامة"
    ),
    MEMORIZATION(
        id = "memorization",
        labelAr = "علامة المراجعة",
        shortLabelAr = "المراجعة",
        descriptionAr = "موضع الحفظ والمراجعة"
    );

    companion object {
        fun fromId(id: String): BookmarkSlot = entries.firstOrNull { it.id == id } ?: READING
    }
}

data class MultiBookmarksState(
    val reading: QuranBookmark = QuranBookmark(),
    val wird: QuranBookmark? = null,
    val memorization: QuranBookmark? = null
) {
    fun get(slot: BookmarkSlot): QuranBookmark? = when (slot) {
        BookmarkSlot.READING -> reading
        BookmarkSlot.WIRD -> wird
        BookmarkSlot.MEMORIZATION -> memorization
    }
}

data class KhatmahPlan(
    val isActive: Boolean = false,
    val targetDays: Int = 30,
    val currentPage: Int = 1,
    val completedDaysCount: Int = 0,
    val lastCompletedDayKey: String = "",
    val isCompleted: Boolean = false
)

data class KhatmahDailyTarget(
    val targetDays: Int,
    val currentPage: Int,
    val todayFromPage: Int,
    val todayToPage: Int,
    val dailyPagesCount: Int,
    val dailyQuartersCount: Int,
    val remainingPages: Int,
    val remainingDaysEstimate: Int,
    val progressFraction: Float,
    val progressPercent: Int,
    val isTodayDone: Boolean,
    val isCompleted: Boolean
)

data class KhatmahWirdAyahSpan(
    val fromPage: Int,
    val toPage: Int,
    val startSurahId: Int,
    val startSurahName: String,
    val startAyahNumber: Int,
    val endSurahId: Int,
    val endSurahName: String,
    val endAyahNumber: Int,
    val totalAyahsCount: Int
) {
    fun formattedRangeAr(): String {
        return if (startSurahId == endSurahId) {
            "$startSurahName • من آية ${startAyahNumber.toArabicDigits()} إلى ${endAyahNumber.toArabicDigits()}"
        } else {
            "من $startSurahName آية ${startAyahNumber.toArabicDigits()} ← $endSurahName آية ${endAyahNumber.toArabicDigits()}"
        }
    }

    fun isAyahInWird(surahId: Int, ayahNumber: Int, ayahPage: Int): Boolean {
        return ayahPage in fromPage..toPage
    }

    fun isWirdStartAyah(surahId: Int, ayahNumber: Int): Boolean {
        return surahId == startSurahId && ayahNumber == startAyahNumber
    }

    fun isWirdEndAyah(surahId: Int, ayahNumber: Int): Boolean {
        return surahId == endSurahId && ayahNumber == endAyahNumber
    }
}

object KhatmahCalculator {
    const val TOTAL_MUSHAF_PAGES = 604
    const val TOTAL_HIZB_QUARTERS = 240

    fun computeDailyTarget(plan: KhatmahPlan, todayKey: String): KhatmahDailyTarget {
        val safeDays = plan.targetDays.coerceIn(3, 365)
        val safeCurrent = plan.currentPage.coerceIn(1, TOTAL_MUSHAF_PAGES)
        val isTodayDone = plan.lastCompletedDayKey == todayKey && todayKey.isNotBlank()

        val completedPages = if (plan.isCompleted) {
            TOTAL_MUSHAF_PAGES
        } else {
            (safeCurrent - 1).coerceIn(0, TOTAL_MUSHAF_PAGES)
        }
        val remainingPages = (TOTAL_MUSHAF_PAGES - completedPages).coerceAtLeast(0)

        val baseDailyPages = ceil(TOTAL_MUSHAF_PAGES.toDouble() / safeDays.toDouble()).toInt().coerceAtLeast(1)
        val remainingDaysEstimate = if (remainingPages == 0) {
            0
        } else {
            ceil(remainingPages.toDouble() / baseDailyPages.toDouble()).toInt().coerceAtLeast(1)
        }

        val dailyQuarters = ((TOTAL_HIZB_QUARTERS.toDouble() / safeDays.toDouble()).roundToInt()).coerceAtLeast(1)
        val todayFrom = safeCurrent
        val todayTo = (todayFrom + baseDailyPages - 1).coerceAtMost(TOTAL_MUSHAF_PAGES)

        val progressFraction = if (plan.isCompleted) {
            1f
        } else {
            (completedPages.toFloat() / TOTAL_MUSHAF_PAGES.toFloat()).coerceIn(0f, 1f)
        }
        val progressPercent = (progressFraction * 100f).roundToInt().coerceIn(0, 100)

        return KhatmahDailyTarget(
            targetDays = safeDays,
            currentPage = safeCurrent,
            todayFromPage = todayFrom,
            todayToPage = todayTo,
            dailyPagesCount = (todayTo - todayFrom + 1).coerceAtLeast(1),
            dailyQuartersCount = dailyQuarters,
            remainingPages = remainingPages,
            remainingDaysEstimate = remainingDaysEstimate,
            progressFraction = progressFraction,
            progressPercent = progressPercent,
            isTodayDone = isTodayDone,
            isCompleted = plan.isCompleted
        )
    }

    fun formatQuartersLabelAr(quarters: Int): String {
        val q = quarters.coerceAtLeast(1)
        val hizb = q / 4
        val remQ = q % 4
        return when {
            hizb > 0 && remQ == 0 -> when (hizb) {
                1 -> "حزب واحد (٤ أرباع)"
                2 -> "جزء كامل (٨ أرباع)"
                else -> "${hizb.toArabicDigits()} أحزاب (${q.toArabicDigits()} أرباع)"
            }
            q == 1 -> "ربع حزب واحد"
            q == 2 -> "نصف حزب (ربعان)"
            else -> "${q.toArabicDigits()} أرباع يومياً"
        }
    }
}

data class OfflineReciter(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val mp3QuranReadId: Int,
    val mp3QuranServerBase: String,
    val everyAyahFolder: String = "",
    val alQuranCloudEdition: String = ""
) {
    fun buildSurahStreamUrl(surahId: Int): String {
        val padded = surahId.coerceIn(1, 114).toString().padStart(3, '0')
        return "$mp3QuranServerBase/$padded.mp3"
    }

    fun buildSurahDownloadUrls(surahId: Int): List<String> {
        val padded = surahId.coerceIn(1, 114).toString().padStart(3, '0')
        return buildList {
            add("$mp3QuranServerBase/$padded.mp3")
            if (alQuranCloudEdition.isNotBlank()) {
                add("https://cdn.islamic.network/quran/audio-surah/128/$alQuranCloudEdition/$surahId.mp3")
            }
        }.distinct()
    }

    fun toAyahReciter(): AyahReciter = AyahReciter(
        id = id,
        nameAr = nameAr,
        everyAyahFolder = everyAyahFolder,
        alQuranCloudEdition = alQuranCloudEdition,
        mp3QuranReadId = mp3QuranReadId,
        mp3QuranServerBase = mp3QuranServerBase
    )
}

val OFFLINE_RECITERS = listOf(
    OfflineReciter(
        id = "alafasy",
        nameAr = "مشاري راشد العفاسي",
        styleAr = "مرتل • جودة عالية",
        mp3QuranReadId = 123,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/mishary-alafasy/r1",
        everyAyahFolder = "Alafasy_128kbps",
        alQuranCloudEdition = "ar.alafasy"
    ),
    OfflineReciter(
        id = "husary",
        nameAr = "محمود خليل الحصري",
        styleAr = "مرتل • المصحف المعلم",
        mp3QuranReadId = 118,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/mahmoud-husary/r1",
        everyAyahFolder = "Husary_128kbps",
        alQuranCloudEdition = "ar.husary"
    ),
    OfflineReciter(
        id = "minshawi",
        nameAr = "محمد صديق المنشاوي",
        styleAr = "مرتل • خاشع",
        mp3QuranReadId = 112,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/muhammad-minshawi/r1",
        everyAyahFolder = "Minshawy_Murattal_128kbps",
        alQuranCloudEdition = "ar.minshawi"
    ),
    OfflineReciter(
        id = "abdulbasit",
        nameAr = "عبد الباسط عبد الصمد",
        styleAr = "مرتل • التلاوة المصرية",
        mp3QuranReadId = 53,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/abdulbasit-abdulsamad/r3",
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
        alQuranCloudEdition = "ar.abdulbasitmurattal"
    ),
    OfflineReciter(
        id = "dosari",
        nameAr = "ياسر الدوسري",
        styleAr = "مرتل • المسجد الحرام",
        mp3QuranReadId = 92,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/yasser-dosari/r1",
        everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
        alQuranCloudEdition = ""
    ),
    OfflineReciter(
        id = "qatami",
        nameAr = "ناصر القطامي",
        styleAr = "مرتل • تلاوة ندية",
        mp3QuranReadId = 86,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/nasser-qatami/r1",
        everyAyahFolder = "Nasser_Alqatami_128kbps",
        alQuranCloudEdition = ""
    ),
    OfflineReciter(
        id = "ajmy",
        nameAr = "أحمد بن علي العجمي",
        styleAr = "مرتل • حفص عن عاصم",
        mp3QuranReadId = 5,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/ahmad-ajmi/r1",
        everyAyahFolder = "ahmed_ibn_ali_al_ajamy_128kbps",
        alQuranCloudEdition = ""
    ),
    OfflineReciter(
        id = "hatem_waer",
        nameAr = "حاتم فريد الواعر",
        styleAr = "مرتل • حفص عن عاصم",
        mp3QuranReadId = 163,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/hatem-waer/r1",
        everyAyahFolder = "",
        alQuranCloudEdition = ""
    ),
    OfflineReciter(
        id = "hassan_saleh",
        nameAr = "حسن صالح",
        styleAr = "مرتل • حفص عن عاصم",
        mp3QuranReadId = 299,
        mp3QuranServerBase = "https://cdn.mp3quran.net/audio/hassan-saleh/r1",
        everyAyahFolder = "",
        alQuranCloudEdition = ""
    )
)

sealed interface SurahDownloadStatus {
    data object NotDownloaded : SurahDownloadStatus
    data class Downloading(
        val progress: Float,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : SurahDownloadStatus
    data class Downloaded(
        val filePath: String,
        val fileSizeBytes: Long
    ) : SurahDownloadStatus
    data class Error(val messageAr: String) : SurahDownloadStatus
}

data class HijriDateInfo(
    val year: Int,
    val month: Int,
    val day: Int,
    val monthNameAr: String
)

enum class IslamicEventCategory(val labelAr: String) {
    MAJOR_EID("أعياد ومناسبات كبرى"),
    FASTING_VIRTUE("أيام الصيام والفضل"),
    HISTORICAL("سيرة ومناسبات إسلامية")
}

data class IslamicEvent(
    val hijriMonth: Int,
    val hijriDay: Int,
    val titleAr: String,
    val descriptionAr: String,
    val category: IslamicEventCategory,
    val highlightInCountdown: Boolean = true
)

data class HijriCalendarDayCell(
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriDay: Int,
    val gregorianYear: Int,
    val gregorianMonth: Int,
    val gregorianDay: Int,
    val dayOfWeekIndex: Int, // 0 = Saturday .. 6 = Friday
    val isToday: Boolean,
    val isWhiteDay: Boolean,
    val isSunnahFastingDay: Boolean, // Monday / Thursday
    val isFriday: Boolean,
    val event: IslamicEvent?
)

data class HijriMonthModel(
    val hijriYear: Int,
    val hijriMonth: Int,
    val monthNameAr: String,
    val gregorianSpanLabelAr: String,
    val leadingEmptyCells: Int,
    val days: List<HijriCalendarDayCell>,
    val monthEvents: List<IslamicEvent>
)

data class UpcomingIslamicEvent(
    val event: IslamicEvent,
    val hijriYear: Int,
    val hijriDateLabelAr: String,
    val gregorianDateLabelAr: String,
    val daysRemaining: Int
)

enum class ShareCardTheme(
    val id: String,
    val titleAr: String,
    val bgTopHex: Long,
    val bgBottomHex: Long,
    val cardHex: Long,
    val accentHex: Long,
    val textHex: Long,
    val mutedHex: Long
) {
    HERITAGE_BEIGE(
        id = "heritage_beige",
        titleAr = "بيج وزيتي",
        bgTopHex = 0xFFF7F2E4,
        bgBottomHex = 0xFFE9DFC7,
        cardHex = 0xFFFFFCF3,
        accentHex = 0xFF4B5E26,
        textHex = 0xFF1F2316,
        mutedHex = 0xFF6B7058
    ),
    ROYAL_EMERALD(
        id = "royal_emerald",
        titleAr = "زمردي ليلي",
        bgTopHex = 0xFF061A0D,
        bgBottomHex = 0xFF0E2C18,
        cardHex = 0xFF0B2213,
        accentHex = 0xFF34D399,
        textHex = 0xFFECFDF5,
        mutedHex = 0xFF9AC5AC
    ),
    GOLD_NIGHT(
        id = "gold_night",
        titleAr = "أسود مذهّب",
        bgTopHex = 0xFF12100B,
        bgBottomHex = 0xFF211B10,
        cardHex = 0xFF19150D,
        accentHex = 0xFFD4AF37,
        textHex = 0xFFFAF4E4,
        mutedHex = 0xFFC4B68E
    ),
    ANDALUS_TEAL(
        id = "andalus_teal",
        titleAr = "فيروز أندلسي",
        bgTopHex = 0xFFECF6F4,
        bgBottomHex = 0xFFD8EBE7,
        cardHex = 0xFFFBFDFC,
        accentHex = 0xFF0E6B64,
        textHex = 0xFF102422,
        mutedHex = 0xFF47605D
    ),
    ROYAL_NAVY(
        id = "royal_navy",
        titleAr = "كحلي ملكي",
        bgTopHex = 0xFF060C1A,
        bgBottomHex = 0xFF0F1D3A,
        cardHex = 0xFF0C1528,
        accentHex = 0xFFE5BD52,
        textHex = 0xFFF0F4FC,
        mutedHex = 0xFF9FB0CE
    )
}

sealed interface ShareCardPayload {
    data class AyahCard(
        val surahName: String,
        val ayahNumber: Int,
        val ayahText: String,
        val juz: Int,
        val page: Int,
        val tafsirBookName: String? = null,
        val tafsirText: String? = null
    ) : ShareCardPayload

    data class HadithCard(
        val titleAr: String,
        val matnAr: String,
        val narratorAr: String,
        val bookAr: String,
        val rulingAr: String,
        val explanationAr: String? = null
    ) : ShareCardPayload
}

data class DailyInspirationItem(
    val isQuran: Boolean,
    val titleAr: String,
    val mainTextAr: String,
    val sourceAr: String,
    val subNoteAr: String,
    val surahId: Int = 1,
    val ayahNumber: Int = 1,
    val pageNumber: Int = 1
)

val DAILY_INSPIRATIONS = listOf(
    DailyInspirationItem(
        isQuran = true,
        titleAr = "إشراقة قرآنية",
        mainTextAr = "أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ",
        sourceAr = "سورة الرعد • آية ٢٨",
        subNoteAr = "طمأنينة القلب وسكونه لا تكون إلا بالذكر وتلاوة كتاب الله",
        surahId = 13,
        ayahNumber = 28,
        pageNumber = 252
    ),
    DailyInspirationItem(
        isQuran = false,
        titleAr = "هدي نبوي",
        mainTextAr = "أَحَبُّ الأعمالِ إلى اللهِ أدْوَمُها وإن قَلَّ",
        sourceAr = "متفق عليه • البخاري ومسلم",
        subNoteAr = "قليل دائم في الورد والذكر خير من كثير منقطع"
    ),
    DailyInspirationItem(
        isQuran = true,
        titleAr = "إشراقة قرآنية",
        mainTextAr = "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
        sourceAr = "سورة الشرح • آية ٥ - ٦",
        subNoteAr = "لن يغلب عسرٌ يسرين؛ فثق بوعد الله وفرجه القريب",
        surahId = 94,
        ayahNumber = 5,
        pageNumber = 596
    ),
    DailyInspirationItem(
        isQuran = false,
        titleAr = "هدي نبوي",
        mainTextAr = "مَن سَلَكَ طَرِيقًا يَلْتَمِسُ فيه عِلْمًا، سَهَّلَ اللَّهُ له به طَرِيقًا إلى الجَنَّةِ",
        sourceAr = "رواه مسلم • عن أبي هريرة",
        subNoteAr = "طلب العلم الشرعي وقراءة التفاسير والحديث من أعظم القربات"
    ),
    DailyInspirationItem(
        isQuran = true,
        titleAr = "إشراقة قرآنية",
        mainTextAr = "وَمَن يَتَوَكَّلْ عَلَى ٱللَّهِ فَهُوَ حَسْبُهُۥٓ",
        sourceAr = "سورة الطلاق • آية ٣",
        subNoteAr = "من اعتمد بقلبه على الله كفاه همّ الدنيا والآخرة",
        surahId = 65,
        ayahNumber = 3,
        pageNumber = 558
    ),
    DailyInspirationItem(
        isQuran = false,
        titleAr = "هدي نبوي",
        mainTextAr = "الكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ",
        sourceAr = "متفق عليه • البخاري ومسلم",
        subNoteAr = "أجمل الصدقات ما كان قريباً من القلب: ذكرٌ ودعاءٌ وبسمة"
    ),
    DailyInspirationItem(
        isQuran = true,
        titleAr = "إشراقة قرآنية",
        mainTextAr = "فَٱذْكُرُونِىٓ أَذْكُرْكُمْ وَٱشْكُرُوا۟ لِى وَلَا تَكْفُرُونِ",
        sourceAr = "سورة البقرة • آية ١٥٢",
        subNoteAr = "أعظم شرف للعبد أن يذكره ربه في الملأ الأعلى",
        surahId = 2,
        ayahNumber = 152,
        pageNumber = 23
    )
)
