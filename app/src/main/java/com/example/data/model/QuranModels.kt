package com.example.data.model

import androidx.compose.ui.text.font.FontWeight

enum class QuranReadMode(val id: String, val labelAr: String) {
    MUSHAF("mushaf", "مود المصحف"),
    AYAT_LIST("ayat_list", "مود الآيات تحت بعض");

    companion object {
        fun fromId(id: String): QuranReadMode =
            entries.firstOrNull { it.id == id } ?: MUSHAF
    }
}

enum class QuranFontWeight(
    val id: String,
    val labelAr: String,
    val strokeWidthRatio: Float,
    val composeWeight: FontWeight
) {
    NORMAL("normal", "عادي", 0f, FontWeight.Normal),
    MEDIUM("medium", "متوسط", 0.016f, FontWeight.Medium),
    BOLD("bold", "عريض", 0.030f, FontWeight.SemiBold),
    HEAVY("heavy", "سميك", 0.044f, FontWeight.Bold);

    companion object {
        fun fromId(id: String?): QuranFontWeight =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

data class Ayah(
    val globalNumber: Int,
    val numberInSurah: Int,
    val surahId: Int,
    val surahName: String,
    val text: String,
    val normalizedText: String,
    val page: Int,
    val juz: Int,
    val hizbQuarter: Int,
    val hasSajda: Boolean,
    val showBasmalahBefore: Boolean
)

data class Surah(
    val id: Int,
    val name: String,
    val englishName: String,
    val revelationTypeAr: String,
    val startPage: Int,
    val ayahs: List<Ayah>
)

data class MushafPage(
    val pageNumber: Int,
    val ayahs: List<Ayah>,
    val primarySurahName: String,
    val primarySurahId: Int,
    val juz: Int,
    val hizbQuarter: Int
)

data class JuzInfo(
    val number: Int,
    val nameAr: String,
    val startPage: Int,
    val startSurahName: String,
    val startAyahNumber: Int
)

data class QuranBookmark(
    val surahId: Int = 1,
    val surahName: String = "سُورَةُ ٱلْفَاتِحَةِ",
    val ayahNumberInSurah: Int = 1,
    val page: Int = 1,
    val juz: Int = 1,
    val hizbQuarter: Int = 1,
    val snippet: String = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
)

fun Int.toArabicDigits(): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return this.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

fun formatHizbAndRub(hizbQuarter: Int): Pair<Int, String> {
    val safeQuarter = hizbQuarter.coerceIn(1, 240)
    val hizb = ((safeQuarter - 1) / 4) + 1
    val rubIndex = ((safeQuarter - 1) % 4) + 1
    val rubLabel = when (rubIndex) {
        1 -> "الربع الأول"
        2 -> "النصف (الربع ٢)"
        3 -> "ثلاثة أرباع (الربع ٣)"
        else -> "الربع الرابع"
    }
    return hizb to rubLabel
}

fun formatJuzHizbRubSummary(juz: Int, hizbQuarter: Int): String {
    val (hizb, rubLabel) = formatHizbAndRub(hizbQuarter)
    return "الجزء ${juz.toArabicDigits()}  |  الحزب ${hizb.toArabicDigits()}  |  $rubLabel"
}

fun normalizeArabicForSearch(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '\u0610'..'\u061A',
            in '\u064B'..'\u065F',
            '\u0670',
            in '\u06D6'..'\u06ED',
            '\u0640',
            '\uFEFF' -> Unit
            'ٱ', 'أ', 'إ', 'آ' -> sb.append('ا')
            'ى' -> sb.append('ي')
            'ة' -> sb.append('ه')
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

const val EXACT_MUSHAF_FONT_SIZE_SP = 22f

val JUZ_NAMES_AR = listOf(
    "آلم", "سيقول", "تلك الرسل", "لن تنالوا", "والمحصنات",
    "لا يحب الله", "وإذا سمعوا", "ولو أننا", "قال الملأ", "واعلموا",
    "يعتذرون", "وما من دابة", "وما أبرئ", "ربما", "سبحان الذي",
    "قال ألم", "اقترب", "قد أفلح", "وقال الذين", "أمن خلق",
    "اتل ما أوحي", "ومن يقنت", "وما لي", "فمن أظلم", "إليه يرد",
    "حم", "قال فما خطبكم", "قد سمع الله", "تبارك الذي", "عم يتساءلون"
)

private val JUZ_ORDINALS_AR = listOf(
    "الأول", "الثاني", "الثالث", "الرابع", "الخامس",
    "السادس", "السابع", "الثامن", "التاسع", "العاشر",
    "الحادي عشر", "الثاني عشر", "الثالث عشر", "الرابع عشر", "الخامس عشر",
    "السادس عشر", "السابع عشر", "الثامن عشر", "التاسع عشر", "العشرون",
    "الحادي والعشرون", "الثاني والعشرون", "الثالث والعشرون", "الرابع والعشرون", "الخامس والعشرون",
    "السادس والعشرون", "السابع والعشرون", "الثامن والعشرون", "التاسع والعشرون", "الثلاثون"
)

fun formatJuzOrdinalAr(juz: Int): String {
    val idx = juz.coerceIn(1, 30) - 1
    return "الجزء ${JUZ_ORDINALS_AR[idx]}"
}

fun formatSurahHeaderCornerName(surahName: String): String {
    val trimmed = surahName.trim()
    val prefixes = listOf("سُورَةُ ", "سورة ", "سُورَة ")
    for (prefix in prefixes) {
        if (trimmed.startsWith(prefix)) {
            return trimmed.removePrefix(prefix).trim().ifEmpty { trimmed }
        }
    }
    return trimmed
}

fun surahCalligraphyGlyphs(surahId: Int): Pair<String, String>? {
    if (surahId !in 1..114) return null
    val hundreds = surahId / 100
    val tens = (surahId / 10) % 10
    val ones = surahId % 10
    val codePoint = 0xE000 or (hundreds shl 8) or (tens shl 4) or ones
    return "\uE000" to codePoint.toChar().toString()
}
