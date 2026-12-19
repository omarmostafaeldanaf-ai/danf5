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
    val alQuranCloudEdition: String
) {
    fun buildPrimaryUrl(surahId: Int, ayahNumber: Int): String {
        val s = surahId.toString().padStart(3, '0')
        val a = ayahNumber.toString().padStart(3, '0')
        return "https://everyayah.com/data/$everyAyahFolder/$s$a.mp3"
    }

    fun buildBackupUrl(globalAyahNumber: Int): String {
        return "https://cdn.islamic.network/quran/audio/128/$alQuranCloudEdition/$globalAyahNumber.mp3"
    }
}

val AYAH_RECITERS = listOf(
    AyahReciter(
        id = "alafasy",
        nameAr = "مشاري العفاسي",
        everyAyahFolder = "Alafasy_128kbps",
        alQuranCloudEdition = "ar.alafasy"
    ),
    AyahReciter(
        id = "husary",
        nameAr = "محمود خليل الحصري",
        everyAyahFolder = "Husary_128kbps",
        alQuranCloudEdition = "ar.husary"
    ),
    AyahReciter(
        id = "minshawi",
        nameAr = "محمد صديق المنشاوي",
        everyAyahFolder = "Minshawy_Murattal_128kbps",
        alQuranCloudEdition = "ar.minshawi"
    ),
    AyahReciter(
        id = "abdulbasit",
        nameAr = "عبد الباسط عبد الصمد",
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
        alQuranCloudEdition = "ar.abdulbasitmurattal"
    )
)
