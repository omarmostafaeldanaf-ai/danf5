package com.example.data.model

enum class RadioCategory(val id: String, val labelAr: String) {
    ALL("all", "الكل"),
    FAVORITES("favorites", "المفضلين"),
    GENERAL("general", "إذاعات مباشرة"),
    RECITERS("reciters", "كبار القراء")
}

data class RadioStation(
    val id: String,
    val nameAr: String,
    val subtitleAr: String,
    val streamUrl: String,
    val backupUrl: String = "",
    val extraBackupUrls: List<String> = emptyList(),
    val playlistBaseUrl: String = "",
    val category: RadioCategory = RadioCategory.RECITERS,
    val isFeatured: Boolean = false
)

val BUILTIN_RADIO_STATIONS = listOf(
    RadioStation(
        id = "cairo_quran",
        nameAr = "إذاعة القرآن الكريم - القاهرة",
        subtitleAr = "البث المباشر لإذاعة القرآن الكريم من القاهرة ٩٨.٢ FM",
        streamUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
        backupUrl = "https://n0a.radiojar.com/8s5u5tpdtwzuv",
        extraBackupUrls = listOf(
            "https://n12.radiojar.com/8s5u5tpdtwzuv",
            "https://n0b.radiojar.com/8s5u5tpdtwzuv",
            "http://stream.radiojar.com/8s5u5tpdtwzuv"
        ),
        category = RadioCategory.GENERAL,
        isFeatured = true
    ),
    RadioStation(
        id = "saudi_quran",
        nameAr = "إذاعة القرآن الكريم - السعودية",
        subtitleAr = "البث المباشر لإذاعة القرآن الكريم من المملكة العربية السعودية",
        streamUrl = "https://stream.radiojar.com/0tpy1h0kxtzuv",
        backupUrl = "https://n03.radiojar.com/0tpy1h0kxtzuv",
        extraBackupUrls = listOf("http://stream.radiojar.com/0tpy1h0kxtzuv"),
        category = RadioCategory.GENERAL,
        isFeatured = true
    ),
    RadioStation(
        id = "tarateel_live",
        nameAr = "إذاعة تراتيل قصيرة متميزة",
        subtitleAr = "تلاوات مختارة خاشعة على مدار الساعة",
        streamUrl = "https://qurango.net/radio/tarateel",
        backupUrl = "https://backup.qurango.net/radio/tarateel",
        category = RadioCategory.GENERAL,
        isFeatured = true
    ),
    RadioStation(
        id = "radio_hassan_saleh",
        nameAr = "إذاعة الشيخ حسن صالح",
        subtitleAr = "المصحف المرتل المتواصل بصوت القارئ حسن صالح",
        streamUrl = "https://cdn.mp3quran.net/audio/hassan-saleh/r1/001.mp3",
        backupUrl = "https://cdn.mp3quran.net/audio/hassan-saleh/r1/002.mp3",
        playlistBaseUrl = "https://cdn.mp3quran.net/audio/hassan-saleh/r1/",
        category = RadioCategory.RECITERS,
        isFeatured = true
    ),
    RadioStation(
        id = "radio_hatem_farid",
        nameAr = "إذاعة الشيخ حاتم فريد الواعر",
        subtitleAr = "تلاوات خاشعة بصوت القارئ حاتم فريد الواعر",
        streamUrl = "https://qurango.net/radio/hatem_fareed_alwaer",
        backupUrl = "https://backup.qurango.net/radio/hatem_fareed_alwaer",
        category = RadioCategory.RECITERS,
        isFeatured = true
    ),
    RadioStation(
        id = "radio_abdulbasit",
        nameAr = "إذاعة الشيخ عبد الباسط عبد الصمد",
        subtitleAr = "تلاوات مرتلة ومجودة متواصلة",
        streamUrl = "https://qurango.net/radio/abdulbasit_abdulsamad_mojawwad",
        backupUrl = "https://backup.qurango.net/radio/abdulbasit_abdulsamad_mojawwad",
        category = RadioCategory.RECITERS
    ),
    RadioStation(
        id = "radio_minshawi",
        nameAr = "إذاعة الشيخ محمد صديق المنشاوي",
        subtitleAr = "المصحف المجود والمرتل بصوت خاشع",
        streamUrl = "https://qurango.net/radio/mohammed_siddiq_alminshawi_mojawwad",
        backupUrl = "https://backup.qurango.net/radio/mohammed_siddiq_alminshawi_mojawwad",
        category = RadioCategory.RECITERS
    ),
    RadioStation(
        id = "radio_hussary",
        nameAr = "إذاعة الشيخ محمود خليل الحصري",
        subtitleAr = "المصحف المرتل المتواصل برواية حفص عن عاصم",
        streamUrl = "https://qurango.net/radio/mahmoud_khalil_alhussary",
        backupUrl = "https://backup.qurango.net/radio/mahmoud_khalil_alhussary",
        category = RadioCategory.RECITERS
    ),
    RadioStation(
        id = "radio_afasy",
        nameAr = "إذاعة الشيخ مشاري راشد العفاسي",
        subtitleAr = "بث مباشر لتلاوات القارئ مشاري العفاسي",
        streamUrl = "https://qurango.net/radio/mishary_alafasi",
        backupUrl = "https://backup.qurango.net/radio/mishary_alafasi",
        category = RadioCategory.RECITERS
    ),
    RadioStation(
        id = "radio_ajmi",
        nameAr = "إذاعة الشيخ أحمد بن علي العجمي",
        subtitleAr = "تلاوات متواصلة بصوت القارئ أحمد العجمي",
        streamUrl = "https://qurango.net/radio/ahmad_alajmy",
        backupUrl = "https://backup.qurango.net/radio/ahmad_alajmy",
        category = RadioCategory.RECITERS
    ),
    RadioStation(
        id = "radio_alijaber",
        nameAr = "إذاعة الشيخ علي جابر",
        subtitleAr = "تسجيلات الحرم المكي بصوت الشيخ علي جابر",
        streamUrl = "https://qurango.net/radio/ali_jaber",
        backupUrl = "https://backup.qurango.net/radio/ali_jaber",
        category = RadioCategory.RECITERS
    ),
    RadioStation(
        id = "radio_maher",
        nameAr = "إذاعة الشيخ ماهر المعيقلي",
        subtitleAr = "بث متواصل لتلاوات إمام المسجد الحرام",
        streamUrl = "https://qurango.net/radio/maher",
        backupUrl = "https://backup.qurango.net/radio/maher",
        category = RadioCategory.RECITERS
    ),
    RadioStation(
        id = "radio_shatri",
        nameAr = "إذاعة الشيخ أبو بكر الشاطري",
        subtitleAr = "تلاوات مرتلة على مدار ٢٤ ساعة",
        streamUrl = "https://qurango.net/radio/shaik_abu_bakr_al_shatri",
        backupUrl = "https://backup.qurango.net/radio/shaik_abu_bakr_al_shatri",
        category = RadioCategory.RECITERS
    )
)
