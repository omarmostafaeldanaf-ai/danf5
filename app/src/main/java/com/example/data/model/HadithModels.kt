package com.example.data.model

enum class HadithCollection(
    val id: String,
    val titleAr: String,
    val compilerAr: String,
    val cdnEditionSlug: String? = null
) {
    ALL(
        id = "all",
        titleAr = "الكل",
        compilerAr = "جميع المحدثين والكتب"
    ),
    BUKHARI(
        id = "bukhari",
        titleAr = "صحيح البخاري",
        compilerAr = "الإمام محمد بن إسماعيل البخاري",
        cdnEditionSlug = "ara-bukhari"
    ),
    MUSLIM(
        id = "muslim",
        titleAr = "صحيح مسلم",
        compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
        cdnEditionSlug = "ara-muslim"
    ),
    ABU_DAWUD(
        id = "abudawud",
        titleAr = "سنن أبي داود",
        compilerAr = "الإمام أبو داود السجستاني",
        cdnEditionSlug = "ara-abudawud"
    ),
    TIRMIDHI(
        id = "tirmidhi",
        titleAr = "جامع الترمذي",
        compilerAr = "الإمام أبو عيسى الترمذي",
        cdnEditionSlug = "ara-tirmidhi"
    ),
    NASAI(
        id = "nasai",
        titleAr = "سنن النسائي",
        compilerAr = "الإمام أحمد بن شعيب النسائي",
        cdnEditionSlug = "ara-nasai"
    ),
    IBN_MAJAH(
        id = "ibnmajah",
        titleAr = "سنن ابن ماجه",
        compilerAr = "الإمام ابن ماجه القزويني",
        cdnEditionSlug = "ara-ibnmajah"
    ),
    MALIK(
        id = "malik",
        titleAr = "موطأ مالك",
        compilerAr = "الإمام مالك بن أنس",
        cdnEditionSlug = "ara-malik"
    ),
    AHMAD(
        id = "ahmad",
        titleAr = "مسند أحمد",
        compilerAr = "الإمام أحمد بن حنبل"
    ),
    NAWAWI(
        id = "nawawi",
        titleAr = "الأربعون النووية",
        compilerAr = "الإمام يحيى بن شرف النووي",
        cdnEditionSlug = "ara-nawawi"
    ),
    QUDSI(
        id = "qudsi",
        titleAr = "الأحاديث القدسية",
        compilerAr = "جمع من الصحاح والسنن",
        cdnEditionSlug = "ara-qudsi"
    ),
    HADEETH_ENC(
        id = "hadeethenc",
        titleAr = "موسوعة الشروح",
        compilerAr = "موسوعة الأحاديث النبوية"
    )
}

enum class HadithAuthenticity {
    SAHIH,
    HASAN,
    DAIF,
    UNKNOWN
}

data class HadithNarration(
    val id: String,
    val collectionId: String,
    val bookNameAr: String,
    val compilerAr: String,
    val chapterTitleAr: String = "",
    val hadithNumber: String = "",
    val companionNarratorAr: String = "",
    val isnadChainAr: String = "",
    val matnAr: String,
    val rulingAr: String = "",
    val rulingScholarAr: String = "",
    val authenticity: HadithAuthenticity = HadithAuthenticity.UNKNOWN,
    val explanationAr: String = "",
    val benefitsAr: List<String> = emptyList(),
    val wordMeaningsAr: List<Pair<String, String>> = emptyList(),
    val externalDetailId: String? = null
)

data class HadithCluster(
    val id: String,
    val titleAr: String,
    val coreMatnAr: String,
    val topicAr: String,
    val explanationAr: String,
    val benefitsAr: List<String> = emptyList(),
    val wordMeaningsAr: List<Pair<String, String>> = emptyList(),
    val narrations: List<HadithNarration>,
    val externalHadeethEncId: String? = null
) {
    val normalizedSearchText: String by lazy {
        buildString {
            append(normalizeArabicForSearch(titleAr)).append(' ')
            append(normalizeArabicForSearch(coreMatnAr)).append(' ')
            append(normalizeArabicForSearch(topicAr)).append(' ')
            append(normalizeArabicForSearch(explanationAr)).append(' ')
            narrations.forEach { n ->
                append(normalizeArabicForSearch(n.bookNameAr)).append(' ')
                append(normalizeArabicForSearch(n.compilerAr)).append(' ')
                append(normalizeArabicForSearch(n.companionNarratorAr)).append(' ')
                append(normalizeArabicForSearch(n.isnadChainAr)).append(' ')
                append(normalizeArabicForSearch(n.matnAr)).append(' ')
                append(normalizeArabicForSearch(n.rulingAr)).append(' ')
                append(normalizeArabicForSearch(n.rulingScholarAr)).append(' ')
                append(n.hadithNumber).append(' ')
            }
        }
    }
}

fun classifyHadithAuthenticity(rulingText: String): HadithAuthenticity {
    val norm = normalizeArabicForSearch(rulingText).lowercase()
    return when {
        norm.contains("صحيح") || norm.contains("متفق عليه") || norm.contains("sahih") -> HadithAuthenticity.SAHIH
        norm.contains("حسن") || norm.contains("hasan") -> HadithAuthenticity.HASAN
        norm.contains("ضعيف") || norm.contains("منكر") || norm.contains("موضوع") || norm.contains("daif") || norm.contains("da'if") -> HadithAuthenticity.DAIF
        else -> HadithAuthenticity.UNKNOWN
    }
}

fun splitSanadAndMatn(rawText: String): Pair<String, String> {
    val clean = rawText
        .replace("‏", "")
        .replace("\\\"", "\"")
        .trim()
    val quoteIndex = clean.indexOfAny(charArrayOf('«', '"'))
    if (quoteIndex > 12) {
        val sanad = clean.substring(0, quoteIndex).trim()
        val matn = clean.substring(quoteIndex).trim().trim('"', '«', '»')
        if (matn.length > 10) return sanad to matn
    }
    val markers = listOf(
        "يَقُولُ ", "يقول ",
        "قَالَ ", "قال ",
        "صلى الله عليه وسلم "
    )
    for (marker in markers) {
        val idx = clean.lastIndexOf(marker)
        if (idx in 15 until (clean.length - 18)) {
            val splitAt = idx + marker.length
            val sanad = clean.substring(0, splitAt).trim()
            val matn = clean.substring(splitAt).trim().trim('"', '«', '»')
            if (matn.length > 12) return sanad to matn
        }
    }
    return "" to clean
}
