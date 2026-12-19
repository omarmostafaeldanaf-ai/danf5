package com.example.data.model

enum class DhikrReminderCategory(
    val id: String,
    val labelAr: String
) {
    ALL("all", "الكل"),
    SALAWAT("salawat", "الصلاة على النبي ﷺ"),
    ISTIGHFAR("istighfar", "الاستغفار"),
    TASBEEH_TAHLIL("tasbeeh", "التسبيح والتهليل"),
    HAWQALA_TAWAKKUL("hawqala", "الحوقلة والتفويض"),
    DUA_JAWAMI("jawami", "جوامع الدعاء"),
    CUSTOM("custom", "أذكاري الخاصة")
}

enum class DhikrReminderMode(
    val id: String,
    val labelAr: String,
    val descriptionAr: String
) {
    SINGLE(
        id = "single",
        labelAr = "ذكر واحد ثابت",
        descriptionAr = "يكرر نفس الذكر المختار في كل مدة"
    ),
    SEQUENCE(
        id = "sequence",
        labelAr = "تناوب متسلسل",
        descriptionAr = "أول مدة يذكرك بالذكر الأول، ثم الثاني في المدة التالية، وهكذا بالتتابع"
    );

    companion object {
        fun fromId(id: String?): DhikrReminderMode =
            entries.firstOrNull { it.id == id } ?: SINGLE
    }
}

data class DhikrReminderPhrase(
    val id: String,
    val category: DhikrReminderCategory,
    val shortTitleAr: String,
    val textAr: String,
    val virtueAr: String = "",
    val isCustom: Boolean = false,
    val audioReciterAr: String = "",
    val audioUrls: List<String> = emptyList(),
    val bundledRawName: String? = null
) {
    val hasSheikhAudio: Boolean
        get() = bundledRawName != null || audioUrls.isNotEmpty()
}

private const val RECITER_DURAIHIM = "الشيخ حمد بن محمد الدريهم"
private const val RECITER_AFASY = "الشيخ مشاري راشد العفاسي"

private fun hisnUrls(trackId: Int): List<String> = listOf(
    "https://www.hisnmuslim.com/audio/ar/$trackId.mp3",
    "https://raw.githubusercontent.com/rn0x/Adhkar-json/main/audio/$trackId.mp3"
)

private fun afasyAyahUrls(surahAyahCode: String, hisnBackupId: Int? = null): List<String> = buildList {
    add("https://everyayah.com/data/Alafasy_128kbps/$surahAyahCode.mp3")
    if (hisnBackupId != null) {
        addAll(hisnUrls(hisnBackupId))
    }
}

data class DhikrIntervalPreset(
    val minutes: Int,
    val labelAr: String
)

val DHIKR_INTERVAL_PRESETS = listOf(
    DhikrIntervalPreset(5, "٥ دقائق"),
    DhikrIntervalPreset(10, "١٠ دقائق"),
    DhikrIntervalPreset(15, "١٥ دقيقة (ربع ساعة)"),
    DhikrIntervalPreset(20, "٢٠ دقيقة"),
    DhikrIntervalPreset(30, "٣٠ دقيقة (نصف ساعة)"),
    DhikrIntervalPreset(45, "٤٥ دقيقة"),
    DhikrIntervalPreset(60, "ساعة"),
    DhikrIntervalPreset(120, "ساعتان")
)

val BUILTIN_DHIKR_REMINDER_PHRASES: List<DhikrReminderPhrase> = listOf(
    // الصلاة على النبي ﷺ
    DhikrReminderPhrase(
        id = "salawat_short",
        category = DhikrReminderCategory.SALAWAT,
        shortTitleAr = "الصلاة على النبي ﷺ",
        textAr = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
        virtueAr = "من صلى عليّ صلاة صلى الله عليه بها عشراً",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(98),
        bundledRawName = "dhikr_salawat_short"
    ),
    DhikrReminderPhrase(
        id = "salawat_ibrahimiyyah",
        category = DhikrReminderCategory.SALAWAT,
        shortTitleAr = "الصلاة الإبراهيمية",
        textAr = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
        virtueAr = "أكمل صيغ الصلاة على النبي ﷺ",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(53)
    ),
    DhikrReminderPhrase(
        id = "salawat_azwaj",
        category = DhikrReminderCategory.SALAWAT,
        shortTitleAr = "الصلاة على النبي وأزواجه وذريته",
        textAr = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى أَزْوَاجِهِ وَذُرِّيَّتِهِ كَمَا صَلَّيْتَ عَلَى آلِ إِبْرَاهِيمَ، وَبَارِكْ عَلَى مُحَمَّدٍ وَعَلَى أَزْوَاجِهِ وَذُرِّيَّتِهِ كَمَا بَارَكْتَ عَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
        virtueAr = "صيغة نبوية صحيحة في الصلاة على النبي ﷺ",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(54)
    ),
    DhikrReminderPhrase(
        id = "salawat_full",
        category = DhikrReminderCategory.SALAWAT,
        shortTitleAr = "اللهم صل وسلم وبارك عليه",
        textAr = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ",
        virtueAr = "تُفرّج بها الهموم وتُغفر الذنوب"
    ),

    // الاستغفار
    DhikrReminderPhrase(
        id = "istighfar_azim",
        category = DhikrReminderCategory.ISTIGHFAR,
        shortTitleAr = "أستغفر الله العظيم",
        textAr = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلَهَ إِلَّا هُوَ الْحَيَّ الْقَيُّومَ وَأَتُوبُ إِلَيْهِ",
        virtueAr = "غُفرت ذنوبه وإن كان قد فر من الزحف",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(250),
        bundledRawName = "dhikr_istighfar_azim"
    ),
    DhikrReminderPhrase(
        id = "istighfar_short",
        category = DhikrReminderCategory.ISTIGHFAR,
        shortTitleAr = "أستغفر الله وأتوب إليه",
        textAr = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
        virtueAr = "كان النبي ﷺ يستغفر في اليوم أكثر من سبعين مرة",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(96),
        bundledRawName = "dhikr_istighfar_short"
    ),
    DhikrReminderPhrase(
        id = "istighfar_sayyid",
        category = DhikrReminderCategory.ISTIGHFAR,
        shortTitleAr = "سيد الاستغفار",
        textAr = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
        virtueAr = "أفضل صيغ الاستغفار المأثورة",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(79)
    ),
    DhikrReminderPhrase(
        id = "istighfar_rabbi",
        category = DhikrReminderCategory.ISTIGHFAR,
        shortTitleAr = "رب اغفر لي وتب عليّ",
        textAr = "رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ",
        virtueAr = "دعاء التوبة والمغفرة الثابت",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(195)
    ),

    // الحوقلة والتفويض
    DhikrReminderPhrase(
        id = "hawqala",
        category = DhikrReminderCategory.HAWQALA_TAWAKKUL,
        shortTitleAr = "الحوقلة",
        textAr = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ",
        virtueAr = "كنز من كنوز الجنة وتفويض القوة لله",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(260),
        bundledRawName = "dhikr_hawqala"
    ),
    DhikrReminderPhrase(
        id = "tawakkul_bismillah",
        category = DhikrReminderCategory.HAWQALA_TAWAKKUL,
        shortTitleAr = "بسم الله توكلت على الله",
        textAr = "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        virtueAr = "يُقال له هُديتَ وكُفيتَ ووُقيتَ",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(16)
    ),
    DhikrReminderPhrase(
        id = "hasbunallah",
        category = DhikrReminderCategory.HAWQALA_TAWAKKUL,
        shortTitleAr = "حسبنا الله ونعم الوكيل",
        textAr = "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
        virtueAr = "ذكر التوكل والسكينة عند الشدائد",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(128)
    ),
    DhikrReminderPhrase(
        id = "hasbi_allahu",
        category = DhikrReminderCategory.HAWQALA_TAWAKKUL,
        shortTitleAr = "حسبي الله لا إله إلا هو",
        textAr = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
        virtueAr = "كفاه الله ما أهمه من أمر الدنيا والآخرة",
        audioReciterAr = RECITER_AFASY,
        audioUrls = afasyAyahUrls("009129", hisnBackupId = 83)
    ),
    DhikrReminderPhrase(
        id = "hayy_qayyum",
        category = DhikrReminderCategory.HAWQALA_TAWAKKUL,
        shortTitleAr = "يا حي يا قيوم برحمتك أستغيث",
        textAr = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
        virtueAr = "تفويض الشأن كله إلى الله",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(88)
    ),
    DhikrReminderPhrase(
        id = "bismillah_ladhi",
        category = DhikrReminderCategory.HAWQALA_TAWAKKUL,
        shortTitleAr = "بسم الله الذي لا يضر",
        textAr = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
        virtueAr = "حفظ من كل ضر بإذن الله",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(86)
    ),

    // التسبيح والتهليل
    DhikrReminderPhrase(
        id = "subhan_bihamdihi",
        category = DhikrReminderCategory.TASBEEH_TAHLIL,
        shortTitleAr = "سبحان الله وبحمده",
        textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
        virtueAr = "حطّت خطاياه وإن كانت مثل زبد البحر",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(91),
        bundledRawName = "dhikr_subhan_bihamdihi"
    ),
    DhikrReminderPhrase(
        id = "subhan_bihamdihi_azim",
        category = DhikrReminderCategory.TASBEEH_TAHLIL,
        shortTitleAr = "سبحان الله وبحمده سبحان الله العظيم",
        textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
        virtueAr = "كلمتان خفيفتان على اللسان ثقيلتان في الميزان",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(256),
        bundledRawName = "dhikr_subhan_bihamdihi_azim"
    ),
    DhikrReminderPhrase(
        id = "baqiyat_salihat",
        category = DhikrReminderCategory.TASBEEH_TAHLIL,
        shortTitleAr = "الباقيات الصالحات",
        textAr = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ",
        virtueAr = "أحب الكلام إلى الله وأثقل ما في الميزان",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(261),
        bundledRawName = "dhikr_baqiyat_salihat"
    ),
    DhikrReminderPhrase(
        id = "tahlil_full",
        category = DhikrReminderCategory.TASBEEH_TAHLIL,
        shortTitleAr = "لا إله إلا الله وحده لا شريك له",
        textAr = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
        virtueAr = "خير ما قلت أنا والنبيون من قبلي",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(92)
    ),
    DhikrReminderPhrase(
        id = "subhan_adada",
        category = DhikrReminderCategory.TASBEEH_TAHLIL,
        shortTitleAr = "سبحان الله وبحمده عدد خلقه",
        textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ",
        virtueAr = "أربع كلمات تزن التسبيح الطويل",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(94)
    ),
    DhikrReminderPhrase(
        id = "subhan_almalik",
        category = DhikrReminderCategory.TASBEEH_TAHLIL,
        shortTitleAr = "سبحان الملك القدوس",
        textAr = "سُبْحَانَ الْمَلِكِ الْقُدُّوسِ، رَبِّ الْمَلَائِكَةِ وَالرُّوحِ",
        virtueAr = "تنزيه وتعظيم لله جل جلاله",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(119)
    ),
    DhikrReminderPhrase(
        id = "dhikr_karb",
        category = DhikrReminderCategory.TASBEEH_TAHLIL,
        shortTitleAr = "دعاء ذي النون",
        textAr = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
        virtueAr = "ما دعا بها مسلم في شيء قط إلا استجاب الله له",
        audioReciterAr = RECITER_AFASY,
        audioUrls = afasyAyahUrls("021087", hisnBackupId = 124),
        bundledRawName = "dhikr_karb_afasy"
    ),

    // جوامع الدعاء
    DhikrReminderPhrase(
        id = "raditu_billah",
        category = DhikrReminderCategory.DUA_JAWAMI,
        shortTitleAr = "رضيت بالله رباً",
        textAr = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
        virtueAr = "كان حقاً على الله أن يرضيه يوم القيامة",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(87)
    ),
    DhikrReminderPhrase(
        id = "dua_aini",
        category = DhikrReminderCategory.DUA_JAWAMI,
        shortTitleAr = "الإعانة على الذكر والشكر",
        textAr = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
        virtueAr = "وصية النبي ﷺ لمعاذ بن جبل",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(59)
    ),
    DhikrReminderPhrase(
        id = "dua_afuw",
        category = DhikrReminderCategory.DUA_JAWAMI,
        shortTitleAr = "اللهم إنك عفو",
        textAr = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
        virtueAr = "من أجمع الأدعية في طلب العفو"
    ),
    DhikrReminderPhrase(
        id = "dua_muqallib",
        category = DhikrReminderCategory.DUA_JAWAMI,
        shortTitleAr = "ثبات القلب على الدين",
        textAr = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
        virtueAr = "أكثر دعاء النبي ﷺ"
    ),
    DhikrReminderPhrase(
        id = "dua_rabbana_atina",
        category = DhikrReminderCategory.DUA_JAWAMI,
        shortTitleAr = "ربنا آتنا في الدنيا حسنة",
        textAr = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
        virtueAr = "جامع لخير الدنيا والآخرة",
        audioReciterAr = RECITER_AFASY,
        audioUrls = afasyAyahUrls("002201", hisnBackupId = 235)
    ),
    DhikrReminderPhrase(
        id = "dua_aafiyah",
        category = DhikrReminderCategory.DUA_JAWAMI,
        shortTitleAr = "سؤال العفو والعافية",
        textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ",
        virtueAr = "لم يُعط أحد بعد اليقين خيراً من العافية",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(84)
    ),
    DhikrReminderPhrase(
        id = "dua_walidayn",
        category = DhikrReminderCategory.DUA_JAWAMI,
        shortTitleAr = "الدعاء للوالدين",
        textAr = "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
        virtueAr = "بر الوالدين بالدعاء في كل وقت",
        audioReciterAr = RECITER_AFASY,
        audioUrls = afasyAyahUrls("014041")
    ),
    DhikrReminderPhrase(
        id = "dua_rizq",
        category = DhikrReminderCategory.DUA_JAWAMI,
        shortTitleAr = "سعة الرزق والغنى بالحلال",
        textAr = "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ",
        virtueAr = "دعاء قضاء الدين وكفاية الرزق",
        audioReciterAr = RECITER_DURAIHIM,
        audioUrls = hisnUrls(136)
    )
)

data class DhikrReminderConfig(
    val isEnabled: Boolean = false,
    val intervalMinutes: Int = 15,
    val mode: DhikrReminderMode = DhikrReminderMode.SINGLE,
    val singleDhikrId: String = "salawat_short",
    val sequenceDhikrIds: List<String> = listOf("salawat_short", "istighfar_azim", "hawqala"),
    val nextStepIndex: Int = 0,
    val nextTriggerAtMillis: Long = 0L,
    val customPhrases: List<DhikrReminderPhrase> = emptyList(),
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 5
) {
    val safeIntervalMinutes: Int
        get() = intervalMinutes.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)

    fun allAvailablePhrases(): List<DhikrReminderPhrase> =
        customPhrases + BUILTIN_DHIKR_REMINDER_PHRASES

    fun findPhraseById(id: String): DhikrReminderPhrase? =
        allAvailablePhrases().firstOrNull { it.id == id }

    fun resolvedSequencePhrases(): List<DhikrReminderPhrase> {
        val all = allAvailablePhrases().associateBy { it.id }
        val resolved = sequenceDhikrIds.mapNotNull { all[it] }
        return if (resolved.isNotEmpty()) {
            resolved
        } else {
            listOf(all[singleDhikrId] ?: BUILTIN_DHIKR_REMINDER_PHRASES.first())
        }
    }

    fun resolvedSinglePhrase(): DhikrReminderPhrase {
        val all = allAvailablePhrases().associateBy { it.id }
        return all[singleDhikrId] ?: BUILTIN_DHIKR_REMINDER_PHRASES.first()
    }

    fun currentDueStepAndPhrase(): Pair<Int, DhikrReminderPhrase> {
        return if (mode == DhikrReminderMode.SINGLE) {
            0 to resolvedSinglePhrase()
        } else {
            val queue = resolvedSequencePhrases()
            val safeIdx = ((nextStepIndex % queue.size) + queue.size) % queue.size
            safeIdx to queue[safeIdx]
        }
    }

    companion object {
        const val MIN_INTERVAL_MINUTES = 1
        const val MAX_INTERVAL_MINUTES = 720
    }
}

data class DhikrAdvanceResult(
    val phraseToDisplay: DhikrReminderPhrase,
    val displayedStepIndex: Int,
    val totalStepsInMode: Int,
    val updatedConfig: DhikrReminderConfig
)

object DhikrReminderEngine {

    fun formatIntervalAr(totalMinutes: Int): String {
        val mins = totalMinutes.coerceIn(
            DhikrReminderConfig.MIN_INTERVAL_MINUTES,
            DhikrReminderConfig.MAX_INTERVAL_MINUTES
        )
        val hours = mins / 60
        val rem = mins % 60
        return when {
            hours == 0 -> when (rem) {
                1 -> "كل دقيقة"
                2 -> "كل دقيقتين"
                in 3..10 -> "كل ${rem.toArabicDigits()} دقائق"
                else -> "كل ${rem.toArabicDigits()} دقيقة"
            }
            rem == 0 -> when (hours) {
                1 -> "كل ساعة"
                2 -> "كل ساعتين"
                in 3..10 -> "كل ${hours.toArabicDigits()} ساعات"
                else -> "كل ${hours.toArabicDigits()} ساعة"
            }
            else -> {
                val hourPart = when (hours) {
                    1 -> "ساعة"
                    2 -> "ساعتين"
                    else -> "${hours.toArabicDigits()} ساعات"
                }
                val minPart = if (rem in 2..10) "${rem.toArabicDigits()} دقائق" else "${rem.toArabicDigits()} دقيقة"
                "كل $hourPart و $minPart"
            }
        }
    }

    fun formatRelativeCountdownAr(targetMillis: Long, nowMillis: Long): String {
        if (targetMillis <= 0L) return ""
        val diff = targetMillis - nowMillis
        if (diff <= 45_000L) return "خلال أقل من دقيقة"
        val mins = ((diff + 30_000L) / 60_000L).toInt().coerceAtLeast(1)
        val hours = mins / 60
        val rem = mins % 60
        return when {
            hours == 0 -> "بعد ${mins.toArabicDigits()} د"
            rem == 0 -> "بعد ${hours.toArabicDigits()} س"
            else -> "بعد ${hours.toArabicDigits()} س و ${rem.toArabicDigits()} د"
        }
    }

    fun computeNextTriggerMillis(config: DhikrReminderConfig, nowMillis: Long): Long {
        val intervalMs = config.safeIntervalMinutes * 60_000L
        return nowMillis + intervalMs
    }

    fun isInQuietHours(hourOfDay24: Int, startHour: Int, endHour: Int): Boolean {
        val h = ((hourOfDay24 % 24) + 24) % 24
        val s = ((startHour % 24) + 24) % 24
        val e = ((endHour % 24) + 24) % 24
        return when {
            s == e -> false
            s < e -> h in s until e
            else -> h >= s || h < e
        }
    }

    /**
     * Resolves which Dhikr should be shown for the current reminder firing,
     * advances the rotation cursor if in [DhikrReminderMode.SEQUENCE],
     * and computes the next trigger timestamp.
     */
    fun fireAndAdvance(
        config: DhikrReminderConfig,
        nowMillis: Long
    ): DhikrAdvanceResult {
        val nextTrigger = computeNextTriggerMillis(config, nowMillis)
        return if (config.mode == DhikrReminderMode.SINGLE) {
            val phrase = config.resolvedSinglePhrase()
            DhikrAdvanceResult(
                phraseToDisplay = phrase,
                displayedStepIndex = 0,
                totalStepsInMode = 1,
                updatedConfig = config.copy(
                    nextStepIndex = 0,
                    nextTriggerAtMillis = nextTrigger
                )
            )
        } else {
            val queue = config.resolvedSequencePhrases()
            val currentIdx = ((config.nextStepIndex % queue.size) + queue.size) % queue.size
            val nextIdx = (currentIdx + 1) % queue.size
            DhikrAdvanceResult(
                phraseToDisplay = queue[currentIdx],
                displayedStepIndex = currentIdx,
                totalStepsInMode = queue.size,
                updatedConfig = config.copy(
                    nextStepIndex = nextIdx,
                    nextTriggerAtMillis = nextTrigger
                )
            )
        }
    }
}
