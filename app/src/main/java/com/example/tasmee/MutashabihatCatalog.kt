package com.example.tasmee

import com.example.data.model.Ayah
import com.example.data.model.normalizeArabicForSearch

/**
 * Curated Quranic Mutashabihat groups mapped strictly by (surahId, ayahNumber).
 * Displayed verse text is always resolved directly from QuranRepository (quran_uthmani.json)
 * so every single letter and diacritic remains 100% authentic.
 *
 * For verses not listed in a curated group, dynamic normalized n-gram similarity
 * automatically finds genuinely similar verses across the entire Quran.
 */
object MutashabihatCatalog {

    val curatedGroups: List<MutashabihatGroup> = listOf(
        MutashabihatGroup(
            id = "alhamdulillah",
            titleAr = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
            tipAr = "ترد في فاتحة الكتاب وفي خواتيم سور الصافات والزمر وغافر — راقب السياق قبلها.",
            refs = listOf(
                MutashabihatRef(1, 2),
                MutashabihatRef(37, 182),
                MutashabihatRef(39, 75),
                MutashabihatRef(40, 65)
            )
        ),
        MutashabihatGroup(
            id = "sajud_adam",
            titleAr = "وَإِذْ قُلْنَا لِلْمَلَائِكَةِ اسْجُدُوا لِآدَمَ",
            tipAr = "تتشابه في البقرة والأعراف والإسراء والكهف وطه؛ انتبه لما بعد «إلا إبليس» في كل سورة.",
            refs = listOf(
                MutashabihatRef(2, 34),
                MutashabihatRef(7, 11),
                MutashabihatRef(17, 61),
                MutashabihatRef(18, 50),
                MutashabihatRef(20, 116)
            )
        ),
        MutashabihatGroup(
            id = "la_khawf",
            titleAr = "لَا خَوْفٌ عَلَيْهِمْ وَلَا هُمْ يَحْزَنُونَ",
            tipAr = "انتبه: في يونس والأحقاف والزخرف تختلف أداة النفي أو الترتيب حسب موضعها.",
            refs = listOf(
                MutashabihatRef(2, 38),
                MutashabihatRef(2, 62),
                MutashabihatRef(2, 112),
                MutashabihatRef(2, 262),
                MutashabihatRef(2, 274),
                MutashabihatRef(2, 277),
                MutashabihatRef(5, 69),
                MutashabihatRef(6, 48),
                MutashabihatRef(7, 35),
                MutashabihatRef(10, 62),
                MutashabihatRef(46, 13)
            )
        ),
        MutashabihatGroup(
            id = "mulk_samawat",
            titleAr = "وَلِلَّهِ مُلْكُ السَّمَاوَاتِ وَالْأَرْضِ",
            tipAr = "فرق بين خواتيمها: «على كل شيء قدير» في آل عمران والمائدة، و«وإليه المصير» في المائدة ١٨.",
            refs = listOf(
                MutashabihatRef(3, 189),
                MutashabihatRef(5, 17),
                MutashabihatRef(5, 18),
                MutashabihatRef(5, 120),
                MutashabihatRef(42, 49),
                MutashabihatRef(48, 14),
                MutashabihatRef(57, 2),
                MutashabihatRef(57, 5)
            )
        ),
        MutashabihatGroup(
            id = "alam_talam",
            titleAr = "أَلَمْ تَعْلَمْ أَنَّ اللَّهَ...",
            tipAr = "في البقرة ١٠٦ «على كل شيء قدير»، وفي البقرة ١٠٧ «له ملك السماوات والأرض»، وفي المائدة ٤٠ «يعذب من يشاء».",
            refs = listOf(
                MutashabihatRef(2, 106),
                MutashabihatRef(2, 107),
                MutashabihatRef(5, 40)
            )
        ),
        MutashabihatGroup(
            id = "aqimu_salah",
            titleAr = "وَأَقِيمُوا الصَّلَاةَ وَآتُوا الزَّكَاةَ",
            tipAr = "راجع ختام كل آية: «مع الراكعين» في ٤٣، «وقولوا للناس حسنا» في ٨٣، «وما تقدموا لأنفسكم» في ١١٠.",
            refs = listOf(
                MutashabihatRef(2, 43),
                MutashabihatRef(2, 83),
                MutashabihatRef(2, 110),
                MutashabihatRef(22, 78),
                MutashabihatRef(24, 56)
            )
        ),
        MutashabihatGroup(
            id = "tanzil_kitab",
            titleAr = "تَنزِيلُ الْكِتَابِ مِنَ اللَّهِ...",
            tipAr = "الحواميم تتشابه في الفواتح؛ انتبه إلى صفات الله تعالى بعد «العزيز»: «العليم» أو «الحكيم».",
            refs = listOf(
                MutashabihatRef(39, 1),
                MutashabihatRef(40, 2),
                MutashabihatRef(41, 2),
                MutashabihatRef(45, 2),
                MutashabihatRef(46, 2)
            )
        ),
        MutashabihatGroup(
            id = "sabbaha_lillah",
            titleAr = "سَبَّحَ لِلَّهِ / يُسَبِّحُ لِلَّهِ",
            tipAr = "المسبِّحات: الحديد والحشر والصف بالماضي «سَبَّحَ»، والجمعة والتغابن بالمضارع «يُسَبِّحُ».",
            refs = listOf(
                MutashabihatRef(57, 1),
                MutashabihatRef(59, 1),
                MutashabihatRef(61, 1),
                MutashabihatRef(62, 1),
                MutashabihatRef(64, 1)
            )
        ),
        MutashabihatGroup(
            id = "tilka_ayat",
            titleAr = "تِلْكَ آيَاتُ الْكِتَابِ / ذَٰلِكَ الْكِتَابُ",
            tipAr = "انتبه لاسم الإشارة ووصف الكتاب: «الحكيم» أو «المبين» أو «لا ريب فيه».",
            refs = listOf(
                MutashabihatRef(2, 2),
                MutashabihatRef(10, 1),
                MutashabihatRef(12, 1),
                MutashabihatRef(15, 1),
                MutashabihatRef(26, 2),
                MutashabihatRef(27, 1),
                MutashabihatRef(28, 2),
                MutashabihatRef(31, 2)
            )
        ),
        MutashabihatGroup(
            id = "qad_aflaha",
            titleAr = "قَدْ أَفْلَحَ...",
            tipAr = "المؤمنون «المؤمنون»، الأعلى «من تزكى»، الشمس «من زكاها».",
            refs = listOf(
                MutashabihatRef(23, 1),
                MutashabihatRef(87, 14),
                MutashabihatRef(91, 9)
            )
        ),
        MutashabihatGroup(
            id = "kalla_idha",
            titleAr = "كَلَّا إِذَا...",
            tipAr = "القيامة ٢٦ «بلغت التراقي»، والفجر ٢١ «دكت الأرض دكا دكا».",
            refs = listOf(
                MutashabihatRef(75, 26),
                MutashabihatRef(89, 21)
            )
        ),
        MutashabihatGroup(
            id = "innalladhina_amanu",
            titleAr = "إِنَّ الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ",
            tipAr = "تكررت كثيراً في جزء عم وفي السور الطوال: انتبه هل تبدأ بـ «إِنَّ» أم «إِلَّا».",
            refs = listOf(
                MutashabihatRef(2, 25),
                MutashabihatRef(2, 82),
                MutashabihatRef(2, 277),
                MutashabihatRef(18, 107),
                MutashabihatRef(95, 6),
                MutashabihatRef(98, 7),
                MutashabihatRef(103, 3)
            )
        ),
        MutashabihatGroup(
            id = "fala_yahzunka",
            titleAr = "وَلَا يَحْزُنكَ قَوْلُهُمْ",
            tipAr = "في يونس ٦٥ «وَلَا يَحْزُنكَ»، وفي يس ٧٦ «فَلَا يَحْزُنكَ» بالفاء.",
            refs = listOf(
                MutashabihatRef(10, 65),
                MutashabihatRef(36, 76)
            )
        ),
        MutashabihatGroup(
            id = "qamar_yassarna",
            titleAr = "وَلَقَدْ يَسَّرْنَا الْقُرْآنَ لِلذِّكْرِ",
            tipAr = "تكررت أربع مرات في سورة القمر بعد قصص نوح وعاد وثمود ولوط.",
            refs = listOf(
                MutashabihatRef(54, 17),
                MutashabihatRef(54, 22),
                MutashabihatRef(54, 32),
                MutashabihatRef(54, 40)
            )
        ),
        MutashabihatGroup(
            id = "qamar_adhab",
            titleAr = "فَكَيْفَ كَانَ عَذَابِي وَنُذُرِ",
            tipAr = "في القمر ٣٩ تأتي بلفظ «فَذُوقُوا عَذَابِي وَنُذُرِ» فانتبه لها.",
            refs = listOf(
                MutashabihatRef(54, 16),
                MutashabihatRef(54, 18),
                MutashabihatRef(54, 21),
                MutashabihatRef(54, 30),
                MutashabihatRef(54, 39)
            )
        ),
        MutashabihatGroup(
            id = "shuara_ayah",
            titleAr = "إِنَّ فِي ذَٰلِكَ لَآيَةً ۖ وَمَا كَانَ أَكْثَرُهُم مُّؤْمِنِينَ",
            tipAr = "تكررت في سورة الشعراء في ختام كل قصة من قصص الأنبياء عليهم السلام.",
            refs = listOf(
                MutashabihatRef(26, 8),
                MutashabihatRef(26, 67),
                MutashabihatRef(26, 103),
                MutashabihatRef(26, 121),
                MutashabihatRef(26, 139),
                MutashabihatRef(26, 158),
                MutashabihatRef(26, 174),
                MutashabihatRef(26, 190)
            )
        ),
        MutashabihatGroup(
            id = "saffat_ibadina",
            titleAr = "إِنَّهُ مِنْ عِبَادِنَا الْمُؤْمِنِينَ",
            tipAr = "انتبه للتثنية في موسى وهارون (الصافات ١٢٢): «إِنَّهُمَا مِنْ عِبَادِنَا الْمُؤْمِنِينَ».",
            refs = listOf(
                MutashabihatRef(37, 81),
                MutashabihatRef(37, 111),
                MutashabihatRef(37, 122),
                MutashabihatRef(37, 132)
            )
        ),
        MutashabihatGroup(
            id = "fasabbih",
            titleAr = "فَسَبِّحْ بِاسْمِ رَبِّكَ الْعَظِيمِ",
            tipAr = "مرتان في سورة الواقعة ومرة في ختام سورة الحاقة.",
            refs = listOf(
                MutashabihatRef(56, 74),
                MutashabihatRef(56, 96),
                MutashabihatRef(69, 52)
            )
        ),
        MutashabihatGroup(
            id = "haqqul_yaqin",
            titleAr = "حَقُّ الْيَقِينِ",
            tipAr = "الواقعة ٩٥ «إِنَّ هَٰذَا لَهُوَ حَقُّ الْيَقِينِ»، والحاقة ٥١ «وَإِنَّهُ لَحَقُّ الْيَقِينِ».",
            refs = listOf(
                MutashabihatRef(56, 95),
                MutashabihatRef(69, 51)
            )
        ),
        MutashabihatGroup(
            id = "awhayna_musa",
            titleAr = "وَأَوْحَيْنَا إِلَىٰ مُوسَىٰ",
            tipAr = "راقب الفاء والواو والفعل التالي: «أن ألق» أو «أن أسر» أو «أن اضرب».",
            refs = listOf(
                MutashabihatRef(7, 117),
                MutashabihatRef(10, 87),
                MutashabihatRef(20, 77),
                MutashabihatRef(26, 52),
                MutashabihatRef(26, 63)
            )
        ),
        MutashabihatGroup(
            id = "kayfa_tahkumun",
            titleAr = "مَا لَكُمْ كَيْفَ تَحْكُمُونَ",
            tipAr = "متطابقة في الصافات ١٥٤ والقلم ٣٦.",
            refs = listOf(
                MutashabihatRef(37, 154),
                MutashabihatRef(68, 36)
            )
        ),
        MutashabihatGroup(
            id = "inna_anzalnahu",
            titleAr = "إِنَّا أَنزَلْنَاهُ فِي لَيْلَةٍ...",
            tipAr = "الدخان ٣ «مباركة»، والقدر ١ «ليلة القدر».",
            refs = listOf(
                MutashabihatRef(44, 3),
                MutashabihatRef(97, 1)
            )
        ),
        MutashabihatGroup(
            id = "yuti_allah",
            titleAr = "وَمَن يُطِعِ اللَّهَ وَرَسُولَهُ",
            tipAr = "ترد في النساء والنور والأحزاب والفتح — انتبه للفعل والجائزة بعدها.",
            refs = listOf(
                MutashabihatRef(4, 13),
                MutashabihatRef(4, 69),
                MutashabihatRef(24, 52),
                MutashabihatRef(33, 71),
                MutashabihatRef(48, 17)
            )
        ),
        MutashabihatGroup(
            id = "qul_audhu",
            titleAr = "قُلْ أَعُوذُ بِرَبِّ...",
            tipAr = "المعوذتان: الفلق ثم الناس.",
            refs = listOf(
                MutashabihatRef(113, 1),
                MutashabihatRef(114, 1)
            )
        ),
        MutashabihatGroup(
            id = "wa_min_annas",
            titleAr = "وَمِنَ النَّاسِ مَن يَقُولُ آمَنَّا بِاللَّهِ",
            tipAr = "البقرة ٨ «وباليوم الآخر»، والعنكبوت ١٠ «فإذا أوذي في الله».",
            refs = listOf(
                MutashabihatRef(2, 8),
                MutashabihatRef(29, 10)
            )
        )
    )

    private val refToGroup: Map<Pair<Int, Int>, List<MutashabihatGroup>> by lazy {
        val map = HashMap<Pair<Int, Int>, MutableList<MutashabihatGroup>>()
        for (group in curatedGroups) {
            for (ref in group.refs) {
                map.getOrPut(ref.surahId to ref.ayahNumber) { ArrayList() }.add(group)
            }
        }
        map
    }

    /**
     * Returns verified Mutashabihat entries for the given (surahId, ayahNumber).
     * First checks curated classical groups; if none match, runs real normalized
     * bigram/trigram overlap across the full Quran to surface genuinely similar verses.
     */
    fun findForAyah(
        surahId: Int,
        ayahNumber: Int,
        allAyahs: List<Ayah>,
        maxDynamicResults: Int = 5
    ): List<MutashabihatEntry> {
        if (allAyahs.isEmpty()) return emptyList()
        val lookup = HashMap<Pair<Int, Int>, Ayah>(allAyahs.size)
        for (a in allAyahs) lookup[a.surahId to a.numberInSurah] = a
        val currentAyah = lookup[surahId to ayahNumber] ?: return emptyList()

        val groups = refToGroup[surahId to ayahNumber].orEmpty()
        if (groups.isNotEmpty()) {
            val out = ArrayList<MutashabihatEntry>()
            val seen = HashSet<Pair<Int, Int>>()
            for (group in groups) {
                for (ref in group.refs) {
                    val key = ref.surahId to ref.ayahNumber
                    if (!seen.add(key)) continue
                    val target = lookup[key] ?: continue
                    out.add(
                        MutashabihatEntry(
                            ayah = target,
                            groupTitleAr = group.titleAr,
                            tipAr = group.tipAr,
                            isCurrent = (key == (surahId to ayahNumber))
                        )
                    )
                }
            }
            if (out.size >= 2) return out
        }

        // Fallback: real dynamic similarity via shared Arabic word bigrams/trigrams
        val currentTokens = tokenizeForSimilarity(currentAyah.text)
        if (currentTokens.size < 3) return emptyList()
        val currentGrams = buildWordNGrams(currentTokens, n = 3)
            .ifEmpty { buildWordNGrams(currentTokens, n = 2) }
        if (currentGrams.isEmpty()) return emptyList()

        val scored = ArrayList<Pair<Ayah, Int>>()
        for (candidate in allAyahs) {
            if (candidate.surahId == surahId && candidate.numberInSurah == ayahNumber) continue
            val candTokens = tokenizeForSimilarity(candidate.text)
            if (candTokens.size < 3) continue
            val candGrams = buildWordNGrams(candTokens, n = 3)
            var overlap = 0
            for (g in currentGrams) {
                if (g in candGrams) overlap++
            }
            if (overlap >= 1) {
                scored.add(candidate to overlap)
            }
        }
        if (scored.isEmpty()) return emptyList()

        val topMatches = scored
            .sortedWith(compareByDescending<Pair<Ayah, Int>> { it.second }.thenBy { it.first.surahId })
            .take(maxDynamicResults)

        return buildList {
            add(
                MutashabihatEntry(
                    ayah = currentAyah,
                    groupTitleAr = "آيات متشابهة لفظياً",
                    tipAr = "تتشارك هذه الآيات نفس العبارة القرآنية؛ راجع السورة والفاصلة في كل موضع.",
                    isCurrent = true
                )
            )
            topMatches.forEach { (ayah, _) ->
                add(
                    MutashabihatEntry(
                        ayah = ayah,
                        groupTitleAr = "آيات متشابهة لفظياً",
                        tipAr = "تشترك مع موضعك الحالي في جزء من اللفظ القرآني.",
                        isCurrent = false
                    )
                )
            }
        }
    }

    private fun tokenizeForSimilarity(text: String): List<String> =
        normalizeArabicForSearch(text)
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.length >= 2 }

    private fun buildWordNGrams(tokens: List<String>, n: Int): Set<String> {
        if (tokens.size < n) return emptySet()
        val set = HashSet<String>(tokens.size - n + 1)
        for (i in 0..tokens.size - n) {
            set.add(tokens.subList(i, i + n).joinToString(" "))
        }
        return set
    }
}
