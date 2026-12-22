package com.example.data.model

enum class TafsirBook(
    val slug: String,
    val titleAr: String,
    val scholarAr: String,
    val subtitleAr: String
) {
    IBN_KATHIR(
        slug = "ar-tafsir-ibn-kathir",
        titleAr = "ابن كثير",
        scholarAr = "الإمام إسماعيل بن كثير",
        subtitleAr = "تفسير القرآن العظيم"
    ),
    SAADI(
        slug = "ar-tafseer-al-saddi",
        titleAr = "السعدي",
        scholarAr = "الشيخ عبد الرحمن السعدي",
        subtitleAr = "تيسير الكريم الرحمن"
    ),
    MUYASSAR(
        slug = "ar-tafsir-muyassar",
        titleAr = "الميسر",
        scholarAr = "مجمع الملك فهد بالمدينة",
        subtitleAr = "التفسير الميسر"
    ),
    QURTUBI(
        slug = "ar-tafseer-al-qurtubi",
        titleAr = "القرطبي",
        scholarAr = "الإمام شمس الدين القرطبي",
        subtitleAr = "الجامع لأحكام القرآن"
    ),
    TABARI(
        slug = "ar-tafseer-al-tabari",
        titleAr = "الطبري",
        scholarAr = "الإمام ابن جرير الطبري",
        subtitleAr = "جامع البيان عن تأويل آي القرآن"
    ),
    BAGHAWI(
        slug = "ar-tafsir-al-baghawi",
        titleAr = "البغوي",
        scholarAr = "الإمام الحسين البغوي",
        subtitleAr = "معالم التنزيل"
    )
}

data class AyahTafsirResult(
    val book: TafsirBook,
    val surahId: Int,
    val ayahNumber: Int,
    val text: String,
    val isFromCache: Boolean = false
)

data class AyahReciter(
    val id: String,
    val nameAr: String,
    val everyAyahFolder: String,
    val alQuranCloudEdition: String,
    val mp3QuranReadId: Int = 0,
    val mp3QuranServerBase: String = ""
) {
    fun buildPrimaryUrl(surahId: Int, ayahNumber: Int): String? {
        if (everyAyahFolder.isBlank()) return null
        val s = surahId.toString().padStart(3, '0')
        val a = ayahNumber.toString().padStart(3, '0')
        return "https://everyayah.com/data/$everyAyahFolder/$s$a.mp3"
    }

    fun buildBackupUrl(globalAyahNumber: Int): String? {
        if (alQuranCloudEdition.isBlank()) return null
        return "https://cdn.islamic.network/quran/audio/128/$alQuranCloudEdition/$globalAyahNumber.mp3"
    }

    fun buildSurahStreamUrl(surahId: Int): String? {
        if (mp3QuranServerBase.isBlank()) return null
        val padded = surahId.coerceIn(1, 114).toString().padStart(3, '0')
        return "$mp3QuranServerBase/$padded.mp3"
    }
}

val AYAH_RECITERS: List<AyahReciter> by lazy {
    OFFLINE_RECITERS.map { it.toAyahReciter() }
}
