package com.example.data.model

enum class AdhkarCategory(
    val id: String,
    val titleAr: String,
    val subtitleAr: String
) {
    MORNING("morning", "أذكار الصباح", "من طلوع الفجر حتى الظهر"),
    EVENING("evening", "أذكار المساء", "من العصر حتى مغيب الشفق"),
    SLEEP("sleep", "أذكار قبل النوم", "التحصين والسكينة عند المبيت"),
    WAKE_UP("wakeup", "أذكار الاستيقاظ", "عند القيام من النوم"),
    AFTER_PRAYER("after_prayer", "أذكار بعد الصلاة", "الأذكار عقب الصلوات المفروضة"),
    MOSQUE_HOME("mosque_home", "المسجد والمنزل", "الدخول والخروج والطهارة"),
    COMPREHENSIVE_DUA("dua", "جوامع الدعاء", "أدعية قرآنية ونبوية مأثورة"),
    TRAVEL_RELIEF("travel_relief", "الهم والسفر والرزق", "أذكار الكرب والسفر والشفاء")
}

data class DhikrItem(
    val id: String,
    val category: AdhkarCategory,
    val titleAr: String,
    val textAr: String,
    val targetCount: Int,
    val sourceAr: String
)

data class TasbeehPhrase(
    val id: String,
    val textAr: String,
    val defaultTarget: Int
)

val TASBEEH_PHRASES = listOf(
    TasbeehPhrase("subhanallah", "سُبْحَانَ اللَّهِ", 33),
    TasbeehPhrase("alhamdulillah", "الْحَمْدُ لِلَّهِ", 33),
    TasbeehPhrase("allahuakbar", "اللَّهُ أَكْبَرُ", 34),
    TasbeehPhrase("lailaha", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", 100),
    TasbeehPhrase("istighfar", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ", 100),
    TasbeehPhrase("salawat", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", 100),
    TasbeehPhrase("hawqala", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", 33),
    TasbeehPhrase("bihamdihi", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", 100)
)

object AdhkarCatalog {
    val allItems: List<DhikrItem> = listOf(
        // ================= أذكار الصباح =================
        DhikrItem(
            id = "m_kursi",
            category = AdhkarCategory.MORNING,
            titleAr = "آية الكرسي",
            textAr = "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ وَلَا يَئُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            targetCount = 1,
            sourceAr = "سورة البقرة: ٢٥٥ — حرز من الشيطان حتى يمسي"
        ),
        DhikrItem(
            id = "m_ikhlas",
            category = AdhkarCategory.MORNING,
            titleAr = "سورة الإخلاص",
            textAr = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ • قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ",
            targetCount = 3,
            sourceAr = "تكفي من كل شيء مع المعوذتين ثلاثاً"
        ),
        DhikrItem(
            id = "m_falaq",
            category = AdhkarCategory.MORNING,
            titleAr = "سورة الفلق",
            textAr = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ • قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِنْ شَرِّ مَا خَلَقَ ۝ وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ",
            targetCount = 3,
            sourceAr = "تحفظ العبد من الشرور والحسد"
        ),
        DhikrItem(
            id = "m_nas",
            category = AdhkarCategory.MORNING,
            titleAr = "سورة الناس",
            textAr = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ • قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",
            targetCount = 3,
            sourceAr = "ثلاث مرات صباحاً"
        ),
        DhikrItem(
            id = "m_asbahna",
            category = AdhkarCategory.MORNING,
            titleAr = "أصبحنا وأصبح الملك لله",
            textAr = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ",
            targetCount = 1,
            sourceAr = "ذكر الصباح المأثور في صحيح مسلم"
        ),
        DhikrItem(
            id = "m_sayyid",
            category = AdhkarCategory.MORNING,
            titleAr = "سيد الاستغفار",
            textAr = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            targetCount = 1,
            sourceAr = "من قالها موقناً بها حين يصبح ومات دخل الجنة"
        ),
        DhikrItem(
            id = "m_bismillah",
            category = AdhkarCategory.MORNING,
            titleAr = "بسم الله الذي لا يضر",
            textAr = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            targetCount = 3,
            sourceAr = "لم يضره شيء في يومه"
        ),
        DhikrItem(
            id = "m_radeet",
            category = AdhkarCategory.MORNING,
            titleAr = "الرضا بالله رباً",
            textAr = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
            targetCount = 3,
            sourceAr = "حق على الله أن يرضيه يوم القيامة"
        ),
        DhikrItem(
            id = "m_hasbi",
            category = AdhkarCategory.MORNING,
            titleAr = "حسبي الله لا إله إلا هو",
            textAr = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            targetCount = 7,
            sourceAr = "كفاه الله ما أهمه من أمر الدنيا والآخرة"
        ),
        DhikrItem(
            id = "m_aafini",
            category = AdhkarCategory.MORNING,
            titleAr = "دعاء العافية",
            textAr = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ",
            targetCount = 3,
            sourceAr = "ثلاث مرات صباحاً"
        ),
        DhikrItem(
            id = "m_hayy",
            category = AdhkarCategory.MORNING,
            titleAr = "التفويض واللجوء إلى الله",
            textAr = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
            targetCount = 1,
            sourceAr = "مرة واحدة صباحاً"
        ),
        DhikrItem(
            id = "m_subhan",
            category = AdhkarCategory.MORNING,
            titleAr = "التسبيح والتحميد",
            textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            targetCount = 100,
            sourceAr = "حُطت خطاياه وإن كانت مثل زبد البحر"
        ),

        // ================= أذكار المساء =================
        DhikrItem(
            id = "e_kursi",
            category = AdhkarCategory.EVENING,
            titleAr = "آية الكرسي",
            textAr = "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ وَلَا يَئُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            targetCount = 1,
            sourceAr = "حفظ من الشيطان حتى يصبح"
        ),
        DhikrItem(
            id = "e_muawwidhat",
            category = AdhkarCategory.EVENING,
            titleAr = "الإخلاص والفلق والناس",
            textAr = "قراءة سورة الإخلاص وسورة الفلق وسورة الناس ثلاث مرات في المساء",
            targetCount = 3,
            sourceAr = "تكفيك من كل شيء"
        ),
        DhikrItem(
            id = "e_amsayna",
            category = AdhkarCategory.EVENING,
            titleAr = "أمسينا وأمسى الملك لله",
            textAr = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا",
            targetCount = 1,
            sourceAr = "ذكر المساء الثابت"
        ),
        DhikrItem(
            id = "e_sayyid",
            category = AdhkarCategory.EVENING,
            titleAr = "سيد الاستغفار",
            textAr = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            targetCount = 1,
            sourceAr = "مرة واحدة في المساء"
        ),
        DhikrItem(
            id = "e_kalimat",
            category = AdhkarCategory.EVENING,
            titleAr = "الاستعاذة بكلمات الله التامات",
            textAr = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            targetCount = 3,
            sourceAr = "تحفظ من الأذى والهوام في الليل"
        ),
        DhikrItem(
            id = "e_bismillah",
            category = AdhkarCategory.EVENING,
            titleAr = "بسم الله الذي لا يضر",
            textAr = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            targetCount = 3,
            sourceAr = "ثلاث مرات مساءً"
        ),
        DhikrItem(
            id = "e_radeet",
            category = AdhkarCategory.EVENING,
            titleAr = "الرضا بالله رباً",
            textAr = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
            targetCount = 3,
            sourceAr = "ثلاث مرات مساءً"
        ),
        DhikrItem(
            id = "e_hasbi",
            category = AdhkarCategory.EVENING,
            titleAr = "حسبي الله لا إله إلا هو",
            textAr = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            targetCount = 7,
            sourceAr = "سبع مرات مساءً"
        ),
        DhikrItem(
            id = "e_bika_amsayna",
            category = AdhkarCategory.EVENING,
            titleAr = "التوكل في المساء",
            textAr = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
            targetCount = 1,
            sourceAr = "مرة واحدة مساءً"
        ),
        DhikrItem(
            id = "e_salawat",
            category = AdhkarCategory.EVENING,
            titleAr = "الصلاة على النبي ﷺ",
            textAr = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            targetCount = 10,
            sourceAr = "أدركته شفاعة النبي يوم القيامة"
        ),

        // ================= أذكار قبل النوم =================
        DhikrItem(
            id = "s_bismika",
            category = AdhkarCategory.SLEEP,
            titleAr = "باسمك ربي وضعت جنبي",
            textAr = "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ",
            targetCount = 1,
            sourceAr = "يُقال عند الاضطجاع على الشق الأيمن"
        ),
        DhikrItem(
            id = "s_kursi",
            category = AdhkarCategory.SLEEP,
            titleAr = "آية الكرسي عند النوم",
            textAr = "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ وَلَا يَئُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            targetCount = 1,
            sourceAr = "لا يزال عليك من الله حافظ ولا يقربك شيطان"
        ),
        DhikrItem(
            id = "s_qini",
            category = AdhkarCategory.SLEEP,
            titleAr = "دعاء وضع اليد تحت الخد",
            textAr = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
            targetCount = 3,
            sourceAr = "ثلاث مرات عند النوم"
        ),
        DhikrItem(
            id = "s_bismika_amoot",
            category = AdhkarCategory.SLEEP,
            titleAr = "باسمك اللهم أموت وأحيا",
            textAr = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            targetCount = 1,
            sourceAr = "الذكر الثابت في الصحيحين"
        ),
        DhikrItem(
            id = "s_aslamtu",
            category = AdhkarCategory.SLEEP,
            titleAr = "دعاء تسليم النفس إلى الله",
            textAr = "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ",
            targetCount = 1,
            sourceAr = "إن مات من ليلته مات على الفطرة"
        ),
        DhikrItem(
            id = "s_tasbeeh",
            category = AdhkarCategory.SLEEP,
            titleAr = "التسبيح قبل المنام",
            textAr = "سُبْحَانَ اللَّهِ (٣٣) • الْحَمْدُ لِلَّهِ (٣٣) • اللَّهُ أَكْبَرُ (٣٤)",
            targetCount = 33,
            sourceAr = "خير لكما من خادم"
        ),
        DhikrItem(
            id = "s_atamana",
            category = AdhkarCategory.SLEEP,
            titleAr = "حمد الله على الكفاية",
            textAr = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا، وَكَفَانَا وَآوَانَا، فَكَمْ مِمَّنْ لَا كَافِيَ لَهُ وَلَا مُؤْوِيَ",
            targetCount = 1,
            sourceAr = "رواه مسلم عند أخذ المضجع"
        ),

        // ================= أذكار الاستيقاظ =================
        DhikrItem(
            id = "w_ahyana",
            category = AdhkarCategory.WAKE_UP,
            titleAr = "الذكر عند الاستيقاظ",
            textAr = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            targetCount = 1,
            sourceAr = "أول ما ينطق به المسلم حين يستيقظ"
        ),
        DhikrItem(
            id = "w_aafani",
            category = AdhkarCategory.WAKE_UP,
            titleAr = "حمد الله على العافية",
            textAr = "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ",
            targetCount = 1,
            sourceAr = "دعاء شكر النعمة عند القيام"
        ),
        DhikrItem(
            id = "w_taarr",
            category = AdhkarCategory.WAKE_UP,
            titleAr = "ذكر التعار من الليل",
            textAr = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، الْحَمْدُ لِلَّهِ، وَسُبْحَانَ اللَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            targetCount = 1,
            sourceAr = "من قالها ثم دعا استُجيب له"
        ),

        // ================= أذكار بعد الصلاة =================
        DhikrItem(
            id = "p_istighfar",
            category = AdhkarCategory.AFTER_PRAYER,
            titleAr = "الاستغفار ودعاء السلام",
            textAr = "أَسْتَغْفِرُ اللَّهَ (ثلاثاً) • اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            targetCount = 3,
            sourceAr = "عقب التسليم من الصلاة مباشرة"
        ),
        DhikrItem(
            id = "p_tahlil",
            category = AdhkarCategory.AFTER_PRAYER,
            titleAr = "التهليل عقب الصلاة",
            textAr = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ وَلَا مُعْطِيَ لِمَا مَنَعْتَ وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ",
            targetCount = 1,
            sourceAr = "متفق عليه"
        ),
        DhikrItem(
            id = "p_subhan",
            category = AdhkarCategory.AFTER_PRAYER,
            titleAr = "سُبْحَانَ اللَّهِ",
            textAr = "سُبْحَانَ اللَّهِ",
            targetCount = 33,
            sourceAr = "ثلاثاً وثلاثين دبر كل صلاة"
        ),
        DhikrItem(
            id = "p_hamd",
            category = AdhkarCategory.AFTER_PRAYER,
            titleAr = "الْحَمْدُ لِلَّهِ",
            textAr = "الْحَمْدُ لِلَّهِ",
            targetCount = 33,
            sourceAr = "ثلاثاً وثلاثين دبر كل صلاة"
        ),
        DhikrItem(
            id = "p_akbar",
            category = AdhkarCategory.AFTER_PRAYER,
            titleAr = "اللَّهُ أَكْبَرُ",
            textAr = "اللَّهُ أَكْبَرُ",
            targetCount = 33,
            sourceAr = "ثم تمام المائة بقول لا إله إلا الله وحده لا شريك له"
        ),
        DhikrItem(
            id = "p_aini",
            category = AdhkarCategory.AFTER_PRAYER,
            titleAr = "الإعانة على الطاعة",
            textAr = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            targetCount = 1,
            sourceAr = "وصية النبي لمعاذ بن جبل دبر كل صلاة"
        ),

        // ================= المسجد والمنزل =================
        DhikrItem(
            id = "mh_enter_mosque",
            category = AdhkarCategory.MOSQUE_HOME,
            titleAr = "دعاء دخول المسجد",
            textAr = "أَعُوذُ بِاللَّهِ الْعَظِيمِ وَبِوَجْهِهِ الْكَرِيمِ وَسُلْطَانِهِ الْقَدِيمِ مِنَ الشَّيْطَانِ الرَّجِيمِ • بِسْمِ اللَّهِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
            targetCount = 1,
            sourceAr = "يُقال عند الدخول بالرجل اليمنى"
        ),
        DhikrItem(
            id = "mh_exit_mosque",
            category = AdhkarCategory.MOSQUE_HOME,
            titleAr = "دعاء الخروج من المسجد",
            textAr = "بِسْمِ اللَّهِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
            targetCount = 1,
            sourceAr = "يُقال عند الخروج بالرجل اليسرى"
        ),
        DhikrItem(
            id = "mh_enter_home",
            category = AdhkarCategory.MOSQUE_HOME,
            titleAr = "دعاء دخول المنزل",
            textAr = "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا",
            targetCount = 1,
            sourceAr = "ثم ليسلم على أهله"
        ),
        DhikrItem(
            id = "mh_exit_home",
            category = AdhkarCategory.MOSQUE_HOME,
            titleAr = "دعاء الخروج من المنزل",
            textAr = "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            targetCount = 1,
            sourceAr = "يُقال له هُديت وكُفيت ووُقيت"
        ),
        DhikrItem(
            id = "mh_after_adhan",
            category = AdhkarCategory.MOSQUE_HOME,
            titleAr = "الدعاء بعد سماع الأذان",
            textAr = "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ",
            targetCount = 1,
            sourceAr = "حلت له شفاعة النبي يوم القيامة"
        ),

        // ================= جوامع الدعاء =================
        DhikrItem(
            id = "d_hasana",
            category = AdhkarCategory.COMPREHENSIVE_DUA,
            titleAr = "سؤال خير الدنيا والآخرة",
            textAr = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            targetCount = 1,
            sourceAr = "أكثر دعاء النبي ﷺ"
        ),
        DhikrItem(
            id = "d_afw",
            category = AdhkarCategory.COMPREHENSIVE_DUA,
            titleAr = "سؤال العفو والعافية",
            textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي",
            targetCount = 1,
            sourceAr = "من أدعية التحصين والستر"
        ),
        DhikrItem(
            id = "d_thabat",
            category = AdhkarCategory.COMPREHENSIVE_DUA,
            titleAr = "الثبات على الدين",
            textAr = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
            targetCount = 1,
            sourceAr = "دعاء الثبات والهداية"
        ),
        DhikrItem(
            id = "d_walidayn",
            category = AdhkarCategory.COMPREHENSIVE_DUA,
            titleAr = "الدعاء للوالدين",
            textAr = "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا • رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
            targetCount = 1,
            sourceAr = "من القرآن الكريم"
        ),
        DhikrItem(
            id = "d_huda",
            category = AdhkarCategory.COMPREHENSIVE_DUA,
            titleAr = "الهدى والتقى والعفاف",
            textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى",
            targetCount = 1,
            sourceAr = "رواه مسلم"
        ),

        // ================= الهم والسفر والرزق =================
        DhikrItem(
            id = "t_karb",
            category = AdhkarCategory.TRAVEL_RELIEF,
            titleAr = "دعاء تفريج الهم والكرب",
            textAr = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            targetCount = 3,
            sourceAr = "دعوة ذي النون عند الكرب"
        ),
        DhikrItem(
            id = "t_hamm",
            category = AdhkarCategory.TRAVEL_RELIEF,
            titleAr = "الاستعاذة من الهم والحزن",
            textAr = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ",
            targetCount = 1,
            sourceAr = "صحيح البخاري"
        ),
        DhikrItem(
            id = "t_rizq",
            category = AdhkarCategory.TRAVEL_RELIEF,
            titleAr = "دعاء سعة الرزق وقضاء الدين",
            textAr = "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ",
            targetCount = 3,
            sourceAr = "أدّى الله عنك دَينك"
        ),
        DhikrItem(
            id = "t_safar",
            category = AdhkarCategory.TRAVEL_RELIEF,
            titleAr = "دعاء الركوب والسفر",
            textAr = "اللَّهُ أَكْبَرُ (ثلاثاً) • سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ، اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَذَا وَاطْوِ عَنَّا بُعْدَهُ",
            targetCount = 1,
            sourceAr = "دعاء السفر المأثور"
        ),
        DhikrItem(
            id = "t_shifa",
            category = AdhkarCategory.TRAVEL_RELIEF,
            titleAr = "دعاء طلب الشفاء",
            textAr = "أَذْهِبِ الْبَاسَ رَبَّ النَّاسِ، اشْفِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا",
            targetCount = 3,
            sourceAr = "ثلاث مرات مع وضع اليد على موضع الألم"
        )
    )

    fun byCategory(category: AdhkarCategory): List<DhikrItem> =
        allItems.filter { it.category == category }

    fun search(query: String): List<DhikrItem> {
        val q = query.trim()
        if (q.isEmpty()) return allItems
        return allItems.filter {
            it.titleAr.contains(q) || it.textAr.contains(q) || it.category.titleAr.contains(q)
        }
    }
}
