package com.example.data.model

import androidx.annotation.RawRes
import com.example.R

enum class AppThemeStyle(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val isDark: Boolean
) {
    BEIGE_OLIVE(
        id = "beige_olive",
        titleAr = "الورق الزيتي",
        subtitleAr = "بيج دافئ وزيتي كلاسيكي",
        isDark = false
    ),
    ANDALUS_TEAL(
        id = "andalus_teal",
        titleAr = "الفيروز الأندلسي",
        subtitleAr = "عاجي ناعم وفيروزي هادئ",
        isDark = false
    ),
    MECCA_BURGUNDY(
        id = "mecca_burgundy",
        titleAr = "العنّابي المكي",
        subtitleAr = "لؤلؤي دافئ وعنّابي مذهّب",
        isDark = false
    ),
    BLACK_EMERALD(
        id = "black_emerald",
        titleAr = "الليلي الزمردي",
        subtitleAr = "أسود مريح وأخضر زمردي",
        isDark = true
    ),
    ROYAL_NAVY_GOLD(
        id = "royal_navy_gold",
        titleAr = "الكحلي الملكي",
        subtitleAr = "أزرق ليلي عميق وذهبي",
        isDark = true
    ),
    HARAM_FOREST(
        id = "haram_forest",
        titleAr = "سجاد الروضة",
        subtitleAr = "أخضر مسجدي عميق وذهبي",
        isDark = true
    );

    companion object {
        fun fromId(id: String?): AppThemeStyle? =
            entries.firstOrNull { it.id == id }
    }
}

enum class PrayerType(
    val id: String,
    val nameAr: String,
    val isAdhanPrayer: Boolean
) {
    FAJR("fajr", "الفجر", true),
    SUNRISE("sunrise", "الشروق", false),
    DHUHR("dhuhr", "الظهر", true),
    ASR("asr", "العصر", true),
    MAGHRIB("maghrib", "المغرب", true),
    ISHA("isha", "العشاء", true);

    companion object {
        fun fromId(id: String): PrayerType =
            entries.firstOrNull { it.id == id } ?: FAJR
    }
}

data class PrayerTimeEntry(
    val type: PrayerType,
    val hour: Int,
    val minute: Int,
    val epochMillis: Long,
    val isNext: Boolean = false
) {
    fun formatted12h(): String {
        val period = if (hour < 12) "ص" else "م"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return "${h12.toArabicDigits()}:${minute.toString().padStart(2, '0').map {
            if (it in '0'..'9') ('٠' + (it - '0')) else it
        }.joinToString("")} $period"
    }
}

enum class CalculationMethod(
    val id: String,
    val nameAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    EGYPTIAN("egypt", "الهيئة المصرية العامة للمساحة", 19.5, 17.5),
    UMM_AL_QURA("makkah", "أم القرى - مكة المكرمة", 18.5, 0.0, 90),
    MWL("mwl", "رابطة العالم الإسلامي", 18.0, 17.0),
    ISNA("isna", "أمريكا الشمالية (ISNA)", 15.0, 15.0),
    KARACHI("karachi", "جامعة العلوم الإسلامية بكراتشي", 18.0, 18.0);

    companion object {
        fun fromId(id: String): CalculationMethod =
            entries.firstOrNull { it.id == id } ?: EGYPTIAN
    }
}

enum class Madhab(val id: String, val nameAr: String, val shadowFactor: Int) {
    SHAFI("shafi", "الجمهور (الشافعي / المالكي / الحنبلي)", 1),
    HANAFI("hanafi", "الحنفي", 2);

    companion object {
        fun fromId(id: String): Madhab =
            entries.firstOrNull { it.id == id } ?: SHAFI
    }
}

data class SheikhMuezzin(
    val id: String,
    val nameAr: String,
    val subtitleAr: String,
    val audioUrl: String,
    val backupAudioUrl: String,
    @RawRes val localRawResId: Int = R.raw.adhan_fallback
)

val FAMOUS_SHEIKHS = listOf(
    SheikhMuezzin(
        id = "mulla",
        nameAr = "الشيخ علي أحمد ملا",
        subtitleAr = "مؤذن المسجد الحرام - مكة المكرمة",
        audioUrl = "https://www.islamcan.com/audio/adhan/azan1.mp3",
        backupAudioUrl = "https://cdn.aladhan.com/audio/adhans/a1.mp3",
        localRawResId = R.raw.adhan_mulla
    ),
    SheikhMuezzin(
        id = "afasy",
        nameAr = "الشيخ مشاري راشد العفاسي",
        subtitleAr = "أذان عذب بصوت القارئ مشاري العفاسي",
        audioUrl = "https://cdn.aladhan.com/audio/adhans/a4.mp3",
        backupAudioUrl = "https://www.islamcan.com/audio/adhan/azan8.mp3",
        localRawResId = R.raw.adhan_afasy
    ),
    SheikhMuezzin(
        id = "abdulbasit",
        nameAr = "الشيخ عبد الباسط عبد الصمد",
        subtitleAr = "أذان خاشع من تسجيلات الإذاعة المصرية",
        audioUrl = "https://www.islamcan.com/audio/adhan/azan3.mp3",
        backupAudioUrl = "https://www.islamcan.com/audio/adhan/azan5.mp3",
        localRawResId = R.raw.adhan_abdulbasit
    ),
    SheikhMuezzin(
        id = "bukhari",
        nameAr = "الشيخ عصام بخاري",
        subtitleAr = "أذان المسجد النبوي - المدينة المنورة",
        audioUrl = "https://www.islamcan.com/audio/adhan/azan2.mp3",
        backupAudioUrl = "https://www.islamcan.com/audio/adhan/azan4.mp3",
        localRawResId = R.raw.adhan_bukhari
    ),
    SheikhMuezzin(
        id = "nafees",
        nameAr = "الشيخ أحمد النفيس",
        subtitleAr = "نداء الصلاة بصوت الشيخ أحمد النفيس",
        audioUrl = "https://cdn.aladhan.com/audio/adhans/a9.mp3",
        backupAudioUrl = "https://www.islamcan.com/audio/adhan/azan9.mp3",
        localRawResId = R.raw.adhan_nafees
    ),
    SheikhMuezzin(
        id = "qatami",
        nameAr = "الشيخ ناصر القطامي",
        subtitleAr = "أذان هادئ ومؤثر بصوت الشيخ ناصر القطامي",
        audioUrl = "https://cdn.aladhan.com/audio/adhans/a7.mp3",
        backupAudioUrl = "https://www.islamcan.com/audio/adhan/azan6.mp3",
        localRawResId = R.raw.adhan_qatami
    ),
    SheikhMuezzin(
        id = "rifat",
        nameAr = "أذان الأناضول والجامع الأزرق",
        subtitleAr = "أذان تراثي بصوت القارئ حافظ مصطفى أوزجان",
        audioUrl = "https://cdn.aladhan.com/audio/adhans/a2.mp3",
        backupAudioUrl = "https://www.islamcan.com/audio/adhan/azan7.mp3",
        localRawResId = R.raw.adhan_rifat
    )
)

data class CityPreset(
    val nameAr: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

val PRESET_CITIES = listOf(
    CityPreset("القاهرة، مصر", 30.0444, 31.2357, "Africa/Cairo"),
    CityPreset("الإسكندرية، مصر", 31.2001, 29.9187, "Africa/Cairo"),
    CityPreset("مكة المكرمة، السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
    CityPreset("المدينة المنورة، السعودية", 24.4672, 39.6111, "Asia/Riyadh"),
    CityPreset("الرياض، السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
    CityPreset("دبي، الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
    CityPreset("عمّان، الأردن", 31.9454, 35.9284, "Asia/Amman"),
    CityPreset("القدس، فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
    CityPreset("دمشق، سوريا", 33.5138, 36.2765, "Asia/Damascus"),
    CityPreset("بيروت، لبنان", 33.8938, 35.5018, "Asia/Beirut"),
    CityPreset("الدوحة، قطر", 25.2854, 51.5310, "Asia/Qatar"),
    CityPreset("الكويت، الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
    CityPreset("المنامة، البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
    CityPreset("مسقط، عُمان", 23.5880, 58.3829, "Asia/Muscat"),
    CityPreset("بغداد، العراق", 33.3152, 44.3661, "Asia/Baghdad"),
    CityPreset("صنعاء، اليمن", 15.3694, 44.1910, "Asia/Aden"),
    CityPreset("الخرطوم، السودان", 15.5007, 32.5599, "Africa/Khartoum"),
    CityPreset("طرابلس، ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
    CityPreset("تونس، تونس", 36.8065, 10.1815, "Africa/Tunis"),
    CityPreset("الجزائر، الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
    CityPreset("الرباط، المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
    CityPreset("إسطنبول، تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
    CityPreset("لندن، المملكة المتحدة", 51.5074, -0.1278, "Europe/London"),
    CityPreset("باريس، فرنسا", 48.8566, 2.3522, "Europe/Paris"),
    CityPreset("برلين، ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
    CityPreset("كوالالمبور، ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
    CityPreset("جاكرتا، إندونيسيا", -6.2088, 106.8456, "Asia/Jakarta"),
    CityPreset("نيويورك، أمريكا", 40.7128, -74.0060, "America/New_York")
)

data class UserLocation(
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val cityName: String = "القاهرة، مصر",
    val isGpsResolved: Boolean = false,
    val timeZoneId: String = "Africa/Cairo"
)

data class AppSettings(
    val isDarkMode: Boolean = false,
    val themeStyle: AppThemeStyle = AppThemeStyle.BEIGE_OLIVE,
    val quranReadMode: QuranReadMode = QuranReadMode.MUSHAF,
    val quranFontSizeSp: Float = 22f,
    val quranFontWeight: QuranFontWeight = QuranFontWeight.NORMAL,
    val selectedSheikhId: String = "mulla",
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPTIAN,
    val madhab: Madhab = Madhab.SHAFI,
    val location: UserLocation = UserLocation(),
    val enabledAdhanPrayers: Set<String> = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
    val fullScreenAdhanEnabled: Boolean = true,
    val bookmark: QuranBookmark = QuranBookmark(),
    val favoriteRadioIds: Set<String> = emptySet(),
    val hijriDayOffset: Int = 0
) {
    val selectedSheikh: SheikhMuezzin
        get() = FAMOUS_SHEIKHS.firstOrNull { it.id == selectedSheikhId } ?: FAMOUS_SHEIKHS.first()
}
