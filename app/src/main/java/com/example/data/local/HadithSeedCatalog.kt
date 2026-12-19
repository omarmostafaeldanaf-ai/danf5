package com.example.data.local

import com.example.data.model.HadithAuthenticity
import com.example.data.model.HadithCluster
import com.example.data.model.HadithNarration

object HadithSeedCatalog {

    val coreClusters: List<HadithCluster> = listOf(
        HadithCluster(
            id = "niyyah",
            titleAr = "حديث: إنما الأعمال بالنيات",
            coreMatnAr = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى دُنْيَا يُصِيبُهَا أَوْ إِلَى امْرَأَةٍ يَنْكِحُهَا فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ».",
            topicAr = "الإخلاص والنية",
            explanationAr = "هذا الحديث أصل عظيم من أصول الإسلام؛ يبيّن أن صحة الأعمال وقبولها وثوابها عند الله متوقفة على النية الصالحة وإخلاص القصد لله تعالى، فمن أخلص عمله لله أُجِر، ومن قصد الدنيا لم ينل ثواب الآخرة.",
            benefitsAr = listOf(
                "وجوب إخلاص النية لله تعالى في جميع العبادات والأعمال.",
                "النية الصالحة تقلب المباحات والعادات إلى طاعات مثاب عليها.",
                "تفاوت أجر العاملين في العمل الواحد بحسب تفاوت نياتهم."
            ),
            wordMeaningsAr = listOf(
                "بالنيات" to "جمع نية، وهي القصد والعزم بالقلب على الفعل.",
                "ما نوى" to "ما قصده وأراده بقلبه من خير أو شر."
            ),
            narrations = listOf(
                HadithNarration(
                    id = "niyyah_bukhari_1",
                    collectionId = "bukhari",
                    bookNameAr = "صحيح البخاري",
                    compilerAr = "الإمام محمد بن إسماعيل البخاري",
                    chapterTitleAr = "كتاب بدء الوحي — باب كيف كان بدء الوحي",
                    hadithNumber = "١",
                    companionNarratorAr = "عمر بن الخطاب رضي الله عنه",
                    isnadChainAr = "حدثنا الحميدي عبد الله بن الزبير، قال: حدثنا سفيان، قال: حدثنا يحيى بن سعيد الأنصاري، قال: أخبرني محمد بن إبراهيم التيمي، أنه سمع علقمة بن وقاص الليثي يقول: سمعت عمر بن الخطاب رضي الله عنه على المنبر قال: سمعت رسول الله ﷺ يقول:",
                    matnAr = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى دُنْيَا يُصِيبُهَا أَوْ إِلَى امْرَأَةٍ يَنْكِحُهَا فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ».",
                    rulingAr = "صحيح (متفق عليه)",
                    rulingScholarAr = "البخاري ومسلم",
                    authenticity = HadithAuthenticity.SAHIH,
                    explanationAr = "استفتح الإمام البخاري صحيحه بهذا الحديث ليكون بمثابة تنبيه للمسلم وطالب العلم على وجوب تصحيح النية لله قبل كل عمل."
                ),
                HadithNarration(
                    id = "niyyah_muslim_1907",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب الإمارة — باب قوله ﷺ إنما الأعمال بالنية",
                    hadithNumber = "١٩٠٧",
                    companionNarratorAr = "عمر بن الخطاب رضي الله عنه",
                    isnadChainAr = "حدثنا عبد الله بن مسلمة بن قعنب، حدثنا مالك، عن يحيى بن سعيد، عن محمد بن إبراهيم، عن علقمة بن وقاص، عن عمر بن الخطاب قال: قال رسول الله ﷺ:",
                    matnAr = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّةِ، وَإِنَّمَا لاِمْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ فَهِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ، وَمَنْ كَانَتْ هِجْرَتُهُ لِدُنْيَا يُصِيبُهَا أَوِ امْرَأَةٍ يَتَزَوَّجُهَا فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH,
                    explanationAr = "تضمنت رواية مسلم ذكر شرف الهجرة إلى الله ورسوله تصريحاً مقابل الهجرة للدنيا."
                ),
                HadithNarration(
                    id = "niyyah_abudawud_2201",
                    collectionId = "abudawud",
                    bookNameAr = "سنن أبي داود",
                    compilerAr = "الإمام أبو داود السجستاني",
                    chapterTitleAr = "كتاب الطلاق — باب فيما عني به الطلاق والنيات",
                    hadithNumber = "٢٢٠١",
                    companionNarratorAr = "عمر بن الخطاب رضي الله عنه",
                    isnadChainAr = "حدثنا محمد بن كثير، أخبرنا سفيان، عن يحيى بن سعيد، عن محمد بن إبراهيم التيمي، عن علقمة بن وقاص، عن عمر بن الخطاب قال: قال رسول الله ﷺ:",
                    matnAr = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى...».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الألباني",
                    authenticity = HadithAuthenticity.SAHIH,
                    explanationAr = "استدل به الفقهاء في كتاب الطلاق والأيمان والمعاملات على اعتبار مقاصد المكلفين في ألفاظهم وعقودهم."
                ),
                HadithNarration(
                    id = "niyyah_tirmidhi_1647",
                    collectionId = "tirmidhi",
                    bookNameAr = "جامع الترمذي",
                    compilerAr = "الإمام أبو عيسى الترمذي",
                    chapterTitleAr = "أبواب فضائل الجهاد — باب ما جاء فيمن يقاتل رياءً وللدنيا",
                    hadithNumber = "١٦٤٧",
                    companionNarratorAr = "عمر بن الخطاب رضي الله عنه",
                    isnadChainAr = "حدثنا قتيبة، حدثنا مالك بن أنس، عن يحيى بن سعيد، عن محمد بن إبراهيم، عن علقمة بن وقاص، عن عمر بن الخطاب أن رسول الله ﷺ قال:",
                    matnAr = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَلِكُلِّ امْرِئٍ مَا نَوَى...».",
                    rulingAr = "حسن صحيح",
                    rulingScholarAr = "الإمام الترمذي",
                    authenticity = HadithAuthenticity.SAHIH,
                    explanationAr = "قال الترمذي: هذا حديث حسن صحيح، وقد أخرجه الأئمة في أبواب النيات والجهاد والعتق."
                ),
                HadithNarration(
                    id = "niyyah_nasai_75",
                    collectionId = "nasai",
                    bookNameAr = "سنن النسائي",
                    compilerAr = "الإمام أحمد بن شعيب النسائي",
                    chapterTitleAr = "كتاب الطهارة — باب النية في الوضوء",
                    hadithNumber = "٧٥",
                    companionNarratorAr = "عمر بن الخطاب رضي الله عنه",
                    isnadChainAr = "أخبرنا الحارث بن مسكين قراءة عليه وأنا أسمع، عن ابن القاسم، قال: حدثني مالك، عن يحيى بن سعيد، عن محمد بن إبراهيم، عن علقمة بن وقاص، عن عمر بن الخطاب قال: قال رسول الله ﷺ:",
                    matnAr = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّةِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى...».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الألباني",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "pillars_of_islam",
            titleAr = "حديث: بني الإسلام على خمس",
            coreMatnAr = "«بُنِيَ الإِسْلامُ عَلَى خَمْسٍ: شَهَادَةِ أَنْ لا إِلَهَ إِلَّا اللَّهُ وَأَنَّ مُحَمَّدًا رَسُولُ اللَّهِ، وَإِقَامِ الصَّلاَةِ، وَإِيتَاءِ الزَّكَاةِ، وَالْحَجِّ، وَصَوْمِ رَمَضَانَ».",
            topicAr = "أركان الإسلام",
            explanationAr = "يشبّه النبي ﷺ دين الإسلام بالبنيان المرصوص القائم على خمس دعائم أساسية لا يستقيم الدين إلا بها: التوحيد والشهادة بالرسالة، والمحافظة على الصلوات الخمس، وأداء الزكاة لمستحقيها، وحج البيت لمن استطاع، وصيام شهر رمضان.",
            benefitsAr = listOf(
                "بيان عِظم مكانة أركان الإسلام الخمسة وترابطها.",
                "الشهادتان هما الأساس الذي يبنى عليه قبول سائر الأعمال.",
                "القرآن والسنة يقدمان الصلاة والزكاة والصيام والحج كأعمدة الدين."
            ),
            narrations = listOf(
                HadithNarration(
                    id = "pillars_bukhari_8",
                    collectionId = "bukhari",
                    bookNameAr = "صحيح البخاري",
                    compilerAr = "الإمام محمد بن إسماعيل البخاري",
                    chapterTitleAr = "كتاب الإيمان — باب دعاؤكم إيمانكم",
                    hadithNumber = "٨",
                    companionNarratorAr = "عبد الله بن عمر رضي الله عنهما",
                    isnadChainAr = "حدثنا عبيد الله بن موسى، قال: أخبرنا حنظلة بن أبي سفيان، عن عكرمة بن خالد، عن ابن عمر رضي الله عنهما قال: قال رسول الله ﷺ:",
                    matnAr = "«بُنِيَ الإِسْلاَمُ عَلَى خَمْسٍ: شَهَادَةِ أَنْ لاَ إِلَهَ إِلَّا اللَّهُ وَأَنَّ مُحَمَّدًا رَسُولُ اللَّهِ، وَإِقَامِ الصَّلاَةِ، وَإِيتَاءِ الزَّكَاةِ، وَالْحَجِّ، وَصَوْمِ رَمَضَانَ».",
                    rulingAr = "صحيح (متفق عليه)",
                    rulingScholarAr = "البخاري ومسلم",
                    authenticity = HadithAuthenticity.SAHIH,
                    explanationAr = "قدّم في هذه الرواية ذكر الحج على صوم رمضان، وفي رواية مسلم الآتية قدم الصوم، وكلاهما ثابت صحيح."
                ),
                HadithNarration(
                    id = "pillars_muslim_16",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب الإيمان — باب بيان أركان الإسلام ودعائمه العظام",
                    hadithNumber = "١٦",
                    companionNarratorAr = "عبد الله بن عمر رضي الله عنهما",
                    isnadChainAr = "حدثنا محمد بن عبد الله بن نمير الهمداني، حدثنا أبو خالد (سليمان بن حيان الأحمر)، عن أبي مالك الأشجعي، عن سعد بن عبيدة، عن ابن عمر عن النبي ﷺ قال:",
                    matnAr = "«بُنِيَ الإِسْلاَمُ عَلَى خَمْسَةٍ: عَلَى أَنْ يُوَحَّدَ اللَّهُ، وَإِقَامِ الصَّلاَةِ، وَإِيتَاءِ الزَّكَاةِ، وَصِيَامِ رَمَضَانَ، وَالْحَجِّ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH,
                    explanationAr = "بيّنت رواية مسلم تفسير الشهادتين بقوله «على أن يوحّد الله»، وفي رواية أخرى عنده: «على أن يُعبد الله ويُكفر بما دونه»."
                ),
                HadithNarration(
                    id = "pillars_tirmidhi_2609",
                    collectionId = "tirmidhi",
                    bookNameAr = "جامع الترمذي",
                    compilerAr = "الإمام أبو عيسى الترمذي",
                    chapterTitleAr = "أبواب الإيمان — باب ما جاء بني الإسلام على خمس",
                    hadithNumber = "٢٦٠٩",
                    companionNarratorAr = "عبد الله بن عمر رضي الله عنهما",
                    isnadChainAr = "حدثنا ابن أبي عمر، حدثنا سفيان بن عيينة، عن مسعر بن كدام وسفيان الثوري، عن قيس بن مسلم، عن طارق بن شهاب، عن ابن عمر رضي الله عنهما قال: قال رسول الله ﷺ:",
                    matnAr = "«بُنِيَ الإِسْلامُ عَلَى خَمْسٍ: شَهَادَةِ أَنْ لا إِلَهَ إِلَّا اللَّهُ وَأَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، وَإِقَامِ الصَّلاةِ، وَإِيتَاءِ الزَّكَاةِ، وَحَجِّ الْبَيْتِ، وَصَوْمِ رَمَضَانَ».",
                    rulingAr = "حسن صحيح",
                    rulingScholarAr = "الإمام الترمذي",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "halal_haram",
            titleAr = "حديث: إن الحلال بيّن وإن الحرام بيّن",
            coreMatnAr = "«إِنَّ الْحَلاَلَ بَيِّنٌ، وَإِنَّ الْحَرَامَ بَيِّنٌ، وَبَيْنَهُمَا مُشْتَبِهَاتٌ لاَ يَعْلَمُهُنَّ كَثِيرٌ مِنَ النَّاسِ، فَمَنِ اتَّقَى الشُّبُهَاتِ اسْتَبْرَأَ لِدِينِهِ وَعِرْضِهِ... أَلاَ وَإِنَّ فِي الْجَسَدِ مُضْغَةً إِذَا صَلَحَتْ صَلَحَ الْجَسَدُ كُلُّهُ، وَإِذَا فَسَدَتْ فَسَدَ الْجَسَدُ كُلُّهُ، أَلاَ وَهِيَ الْقَلْبُ».",
            topicAr = "الورع وصلاح القلب",
            explanationAr = "يقسّم الحديث الأحكام إلى ثلاثة أقسام: حلال ظاهر واضح، وحرام ظاهر واضح، وأمور مشتبهة يلتبس حكمها على كثير من الناس، فالتورع عنها صيانة للدين والعرض. ثم يختم بأصل صلاح الإنسان وهو صلاح قلبه وسلامته.",
            benefitsAr = listOf(
                "ترك الشبهات علامة الورع وحفظ الدين والعرض.",
                "القلب ملك الأعضاء؛ بصلاحه تصلح الجوارح والأعمال كلها.",
                "العلم الشرعي يكشف المشتبهات ويميزها عن المحرمات."
            ),
            narrations = listOf(
                HadithNarration(
                    id = "halal_bukhari_52",
                    collectionId = "bukhari",
                    bookNameAr = "صحيح البخاري",
                    compilerAr = "الإمام محمد بن إسماعيل البخاري",
                    chapterTitleAr = "كتاب الإيمان — باب فضل من استبرأ لدينه",
                    hadithNumber = "٥٢",
                    companionNarratorAr = "النعمان بن بشير رضي الله عنهما",
                    isnadChainAr = "حدثنا أبو نعيم، حدثنا زكرياء، عن عامر، قال: سمعت النعمان بن بشير يقول: سمعت رسول الله ﷺ يقول:",
                    matnAr = "«الْحَلاَلُ بَيِّنٌ، وَالْحَرَامُ بَيِّنٌ، وَبَيْنَهُمَا مُشَبَّهَاتٌ لاَ يَعْلَمُهَا كَثِيرٌ مِنَ النَّاسِ، فَمَنِ اتَّقَى الْمُشَبَّهَاتِ اسْتَبْرَأَ لِدِينِهِ وَعِرْضِهِ...».",
                    rulingAr = "صحيح (متفق عليه)",
                    rulingScholarAr = "البخاري ومسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "halal_muslim_1599",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب المساقاة — باب أخذ الحلال وترك الشبهات",
                    hadithNumber = "١٥٩٩",
                    companionNarratorAr = "النعمان بن بشير رضي الله عنهما",
                    isnadChainAr = "حدثنا محمد بن عبد الله بن نمير، حدثنا أبي، حدثنا زكريا، عن الشعبي، عن النعمان بن بشير قال: سمعت رسول الله ﷺ يقول:",
                    matnAr = "«إِنَّ الْحَلاَلَ بَيِّنٌ وَإِنَّ الْحَرَامَ بَيِّنٌ، وَبَيْنَهُمَا مُشْتَبِهَاتٌ لاَ يَعْلَمُهُنَّ كَثِيرٌ مِنَ النَّاسِ...».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "halal_tirmidhi_1205",
                    collectionId = "tirmidhi",
                    bookNameAr = "جامع الترمذي",
                    compilerAr = "الإمام أبو عيسى الترمذي",
                    chapterTitleAr = "أبواب البيوع — باب ما جاء في ترك الشبهات",
                    hadithNumber = "١٢٠٥",
                    companionNarratorAr = "النعمان بن بشير رضي الله عنهما",
                    isnadChainAr = "حدثنا هناد، حدثنا وكيع، عن زكريا بن أبي زائدة، عن الشعبي، عن النعمان بن بشير، عن النبي ﷺ قال:",
                    matnAr = "«الحَلَالُ بَيِّنٌ وَالحَرَامُ بَيِّنٌ وَبَيْنَهُمَا أُمُورٌ مُشْتَبِهَاتٌ...».",
                    rulingAr = "حسن صحيح",
                    rulingScholarAr = "الإمام الترمذي",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "halal_nawawi_6",
                    collectionId = "nawawi",
                    bookNameAr = "الأربعون النووية",
                    compilerAr = "الإمام يحيى بن شرف النووي",
                    chapterTitleAr = "الحديث السادس",
                    hadithNumber = "٦",
                    companionNarratorAr = "النعمان بن بشير رضي الله عنهما",
                    isnadChainAr = "عن أبي عبد الله النعمان بن بشير رضي الله عنهما قال: سمعت رسول الله ﷺ يقول:",
                    matnAr = "«إن الحلال بيّن وإن الحرام بيّن وبينهما أمور مشتبهات...».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام النووي",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "deed_innovation",
            titleAr = "حديث: من أحدث في أمرنا هذا ما ليس منه فهو رد",
            coreMatnAr = "«مَنْ أَحْدَثَ فِي أَمْرِنَا هَذَا مَا لَيْسَ فِيهِ فَهُوَ رَدٌّ».",
            topicAr = "الاتباع والسنة",
            explanationAr = "ميزان الأعمال الظاهرة كما أن حديث النيات ميزان الأعمال الباطنة؛ فكل عمل أو عبادة لا توافق هدي النبي ﷺ وشرعه فهي مردودة غير مقبولة عند الله.",
            benefitsAr = listOf(
                "وجوب متابعة السنة النبوية في العبادات والأحكام.",
                "العمل المردود هو الباطل غير المثاب عليه."
            ),
            narrations = listOf(
                HadithNarration(
                    id = "bidah_bukhari_2697",
                    collectionId = "bukhari",
                    bookNameAr = "صحيح البخاري",
                    compilerAr = "الإمام محمد بن إسماعيل البخاري",
                    chapterTitleAr = "كتاب الصلح — باب إذا اصطلحوا على صلح جور فالصلح مردود",
                    hadithNumber = "٢٦٩٧",
                    companionNarratorAr = "أم المؤمنين عائشة رضي الله عنها",
                    isnadChainAr = "حدثنا يعقوب، حدثنا إبراهيم بن سعد، عن أبيه، عن القاسم بن محمد، عن عائشة رضي الله عنها قالت: قال رسول الله ﷺ:",
                    matnAr = "«مَنْ أَحْدَثَ فِي أَمْرِنَا هَذَا مَا لَيْسَ فِيهِ فَهُوَ رَدٌّ».",
                    rulingAr = "صحيح (متفق عليه)",
                    rulingScholarAr = "البخاري ومسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "bidah_muslim_1718",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب الأقضية — باب نقض الأحكام الباطلة ورد محدثات الأمور",
                    hadithNumber = "١٧١٨",
                    companionNarratorAr = "أم المؤمنين عائشة رضي الله عنها",
                    isnadChainAr = "حدثنا إسحاق بن إبراهيم وعبد بن حميد، أخبرنا عبد الرزاق، أخبرنا معمر، عن عبد الله بن جعفر، عن ابن أبي عون، عن القاسم، عن عائشة رضي الله عنها عن النبي ﷺ قال:",
                    matnAr = "«مَنْ عَمِلَ عَمَلاً لَيْسَ عَلَيْهِ أَمْرُنَا فَهُوَ رَدٌّ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "bidah_abudawud_4606",
                    collectionId = "abudawud",
                    bookNameAr = "سنن أبي داود",
                    compilerAr = "الإمام أبو داود السجستاني",
                    chapterTitleAr = "كتاب السنة — باب في لزوم السنة",
                    hadithNumber = "٤٦٠٦",
                    companionNarratorAr = "أم المؤمنين عائشة رضي الله عنها",
                    isnadChainAr = "حدثنا أحمد بن حنبل، حدثنا إبراهيم بن سعد، حدثنا أبي، عن القاسم بن محمد، عن عائشة رضي الله عنها قالت: قال رسول الله ﷺ:",
                    matnAr = "«مَنْ أَحْدَثَ فِي أَمْرِنَا هَذَا مَا لَيْسَ مِنْهُ فَهُوَ رَدٌّ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الألباني",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "kalimatan",
            titleAr = "حديث: كلمتان خفيفتان على اللسان",
            coreMatnAr = "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ».",
            topicAr = "فضل الذكر والتسبيح",
            explanationAr = "يرغّب النبي ﷺ في ذكر الله بتنزيهه وثنائه بهاتين الكلمتين السهلتين في النطق، الثقيلتين في ميزان الحسنات يوم القيامة، المحبوبتين عند الله الرحمن.",
            benefitsAr = listOf(
                "عظيم ثواب التسبيح والتحميد ويسر تحصيله.",
                "إثبات الميزان يوم القيامة ووزن الأعمال الصالحة."
            ),
            narrations = listOf(
                HadithNarration(
                    id = "kalimatan_bukhari_7563",
                    collectionId = "bukhari",
                    bookNameAr = "صحيح البخاري",
                    compilerAr = "الإمام محمد بن إسماعيل البخاري",
                    chapterTitleAr = "كتاب التوحيد — باب قول الله تعالى ونضع الموازين القسط",
                    hadithNumber = "٧٥٦٣",
                    companionNarratorAr = "أبو هريرة رضي الله عنه",
                    isnadChainAr = "حدثنا زهير بن حرب، حدثنا ابن فضيل، عن عمارة، عن أبي زرعة، عن أبي هريرة عن النبي ﷺ قال:",
                    matnAr = "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ الْعَظِيمِ، سُبْحَانَ اللَّهِ وَبِحَمْدِهِ».",
                    rulingAr = "صحيح (متفق عليه)",
                    rulingScholarAr = "البخاري ومسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "kalimatan_muslim_2694",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب الذكر والدعاء — باب فضل التهليل والتسبيح والدعاء",
                    hadithNumber = "٢٦٩٤",
                    companionNarratorAr = "أبو هريرة رضي الله عنه",
                    isnadChainAr = "حدثنا محمد بن عبد الله بن نمير وزهير بن حرب وأبو كريب ومحمد بن طريف، قالوا: حدثنا ابن فضيل، عن عمارة بن القعقاع، عن أبي زرعة، عن أبي هريرة قال: قال رسول الله ﷺ:",
                    matnAr = "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "kalimatan_tirmidhi_3467",
                    collectionId = "tirmidhi",
                    bookNameAr = "جامع الترمذي",
                    compilerAr = "الإمام أبو عيسى الترمذي",
                    chapterTitleAr = "كتاب الدعوات — باب ما جاء في فضل التسبيح",
                    hadithNumber = "٣٤٦٧",
                    companionNarratorAr = "أبو هريرة رضي الله عنه",
                    isnadChainAr = "حدثنا علي بن حجر، أخبرنا محمد بن فضيل، عن عمارة بن القعقاع، عن أبي زرعة، عن أبي هريرة قال: قال رسول الله ﷺ:",
                    matnAr = "«كَلِمَتَانِ حَبِيبَتَانِ إِلَى الرَّحْمَنِ، خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ العَظِيمِ».",
                    rulingAr = "حسن صحيح",
                    rulingScholarAr = "الإمام الترمذي",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "kalimatan_ibnmajah_3806",
                    collectionId = "ibnmajah",
                    bookNameAr = "سنن ابن ماجه",
                    compilerAr = "الإمام ابن ماجه القزويني",
                    chapterTitleAr = "كتاب الأدب — باب فضل التسبيح",
                    hadithNumber = "٣٨٠٦",
                    companionNarratorAr = "أبو هريرة رضي الله عنه",
                    isnadChainAr = "حدثنا أبو بكر بن أبي شيبة، حدثنا محمد بن فضيل، عن عمارة بن القعقاع، عن أبي زرعة، عن أبي هريرة قال: قال رسول الله ﷺ:",
                    matnAr = "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الألباني",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "love_for_brother",
            titleAr = "حديث: لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه",
            coreMatnAr = "«لا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ».",
            topicAr = "الأخوة وحسن الخلق",
            explanationAr = "ينفي الحديث كمال الإيمان الواجب عمن لم يحب لإخوانه المسلمين من الخير والهداية والسلامة مثل ما يحبه لنفسه، وهو من جوامع الكلم في تهذيب النفس ونزع الحسد والبغضاء.",
            narrations = listOf(
                HadithNarration(
                    id = "love_bukhari_13",
                    collectionId = "bukhari",
                    bookNameAr = "صحيح البخاري",
                    compilerAr = "الإمام محمد بن إسماعيل البخاري",
                    chapterTitleAr = "كتاب الإيمان — باب من الإيمان أن يحب لأخيه ما يحب لنفسه",
                    hadithNumber = "١٣",
                    companionNarratorAr = "أنس بن مالك رضي الله عنه",
                    isnadChainAr = "حدثنا مسدد، قال: حدثنا يحيى، عن شعبة، عن قتادة، عن أنس بن مالك رضي الله عنه عن النبي ﷺ قال:",
                    matnAr = "«لا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ».",
                    rulingAr = "صحيح (متفق عليه)",
                    rulingScholarAr = "البخاري ومسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "love_muslim_45",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب الإيمان — باب الدليل على أن من خصال الإيمان أن يحب لأخيه المسلم ما يحب لنفسه",
                    hadithNumber = "٤٥",
                    companionNarratorAr = "أنس بن مالك رضي الله عنه",
                    isnadChainAr = "حدثنا محمد بن المثنى وابن بشار، قالا: حدثنا محمد بن جعفر، حدثنا شعبة، قال: سمعت قتادة يحدث عن أنس بن مالك، عن النبي ﷺ قال:",
                    matnAr = "«وَالَّذِي نَفْسِي بِيَدِهِ لاَ يُؤْمِنُ عَبْدٌ حَتَّى يُحِبَّ لِجَارِهِ - أَوْ لأَخِيهِ - مَا يُحِبُّ لِنَفْسِهِ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "love_nasai_5016",
                    collectionId = "nasai",
                    bookNameAr = "سنن النسائي",
                    compilerAr = "الإمام أحمد بن شعيب النسائي",
                    chapterTitleAr = "كتاب الإيمان وشرائعه — باب علامة الإيمان",
                    hadithNumber = "٥٠١٦",
                    companionNarratorAr = "أنس بن مالك رضي الله عنه",
                    isnadChainAr = "أخبرنا محمد بن رافع، قال: حدثنا عبد الرزاق، قال: حدثنا معمر، عن قتادة، عن أنس، عن النبي ﷺ قال:",
                    matnAr = "«لا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ مِنَ الْخَيْرِ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الألباني",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "muslim_safe",
            titleAr = "حديث: المسلم من سلم المسلمون من لسانه ويده",
            coreMatnAr = "«الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ، وَالْمُهَاجِرُ مَنْ هَجَرَ مَا نَهَى اللَّهُ عَنْهُ».",
            topicAr = "الأخلاق وحقوق المسلمين",
            explanationAr = "يبين الحديث علامة الإسلام الكامل في المعاملات: كفّ الأذى القولي بالغيبة والسب والنميمة، وكفّ الأذى الفعلي بالاعتداء والظلم، وهجر المعاصي والمحرمات.",
            narrations = listOf(
                HadithNarration(
                    id = "muslim_bukhari_10",
                    collectionId = "bukhari",
                    bookNameAr = "صحيح البخاري",
                    compilerAr = "الإمام محمد بن إسماعيل البخاري",
                    chapterTitleAr = "كتاب الإيمان — باب المسلم من سلم المسلمون من لسانه ويده",
                    hadithNumber = "١٠",
                    companionNarratorAr = "عبد الله بن عمرو رضي الله عنهما",
                    isnadChainAr = "حدثنا آدم بن أبي إياس، قال: حدثنا شعبة، عن عبد الله بن أبي السفر وإسماعيل بن أبي خالد، عن الشعبي، عن عبد الله بن عمرو رضي الله عنهما عن النبي ﷺ قال:",
                    matnAr = "«الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ، وَالْمُهَاجِرُ مَنْ هَجَرَ مَا نَهَى اللَّهُ عَنْهُ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام البخاري",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "muslim_muslim_40",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب الإيمان — باب بيان تفاضل الإسلام وأي أموره أفضل",
                    hadithNumber = "٤٠",
                    companionNarratorAr = "عبد الله بن عمرو رضي الله عنهما",
                    isnadChainAr = "حدثنا حسن بن علي الحلواني، حدثنا عمرو بن عاصم، حدثنا معتمر، عن إسماعيل، عن عامر، عن عبد الله بن عمرو، عن النبي ﷺ قال:",
                    matnAr = "«المُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "muslim_ahmad_6515",
                    collectionId = "ahmad",
                    bookNameAr = "مسند أحمد",
                    compilerAr = "الإمام أحمد بن حنبل",
                    chapterTitleAr = "مسند المكثرين من الصحابة — مسند عبد الله بن عمرو",
                    hadithNumber = "٦٥١٥",
                    companionNarratorAr = "عبد الله بن عمرو رضي الله عنهما",
                    isnadChainAr = "حدثنا وكيع، حدثنا سفيان، عن أبي حصين، عن الشعبي، عن عبد الله بن عمرو قال: قال رسول الله ﷺ:",
                    matnAr = "«الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ، وَالْمُهَاجِرُ مَنْ هَجَرَ مَا نَهَى اللَّهُ عَنْهُ».",
                    rulingAr = "صحيح على شرط الشيخين",
                    rulingScholarAr = "شعيب الأرنؤوط",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "mercy",
            titleAr = "حديث: الراحمون يرحمهم الرحمن",
            coreMatnAr = "«الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا مَنْ فِي الأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ».",
            topicAr = "الرحمة والإحسان",
            explanationAr = "الجزاء من جنس العمل؛ فمن رحم خلق الله بالقول اللين والإحسان والرفق والشفقة على الضعيف والحيوان، نال رحمة الله الواسعة في الدنيا والآخرة.",
            narrations = listOf(
                HadithNarration(
                    id = "mercy_tirmidhi_1924",
                    collectionId = "tirmidhi",
                    bookNameAr = "جامع الترمذي",
                    compilerAr = "الإمام أبو عيسى الترمذي",
                    chapterTitleAr = "أبواب البر والصلة — باب ما جاء في رحمة المسلمين",
                    hadithNumber = "١٩٢٤",
                    companionNarratorAr = "عبد الله بن عمرو رضي الله عنهما",
                    isnadChainAr = "حدثنا ابن أبي عمر، حدثنا سفيان، عن عمرو بن دينار، عن أبي قابوس مولى لعبد الله بن عمرو، عن عبد الله بن عمرو يبلغ به النبي ﷺ قال:",
                    matnAr = "«الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا مَنْ فِي الأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ».",
                    rulingAr = "حسن صحيح",
                    rulingScholarAr = "الإمام الترمذي والألباني",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "mercy_abudawud_4941",
                    collectionId = "abudawud",
                    bookNameAr = "سنن أبي داود",
                    compilerAr = "الإمام أبو داود السجستاني",
                    chapterTitleAr = "كتاب الأدب — باب في الرحمة",
                    hadithNumber = "٤٩٤١",
                    companionNarratorAr = "عبد الله بن عمرو رضي الله عنهما",
                    isnadChainAr = "حدثنا مسدد، حدثنا سفيان، عن عمرو بن دينار، عن أبي قابوس، عن عبد الله بن عمرو قال: قال رسول الله ﷺ:",
                    matnAr = "«الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا أَهْلَ الأَرْضِ يَرْحَمْكُمْ أَهْلُ السَّمَاءِ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الألباني",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "mercy_ahmad_6494",
                    collectionId = "ahmad",
                    bookNameAr = "مسند أحمد",
                    compilerAr = "الإمام أحمد بن حنبل",
                    chapterTitleAr = "مسند عبد الله بن عمرو بن العاص",
                    hadithNumber = "٦٤٩٤",
                    companionNarratorAr = "عبد الله بن عمرو رضي الله عنهما",
                    isnadChainAr = "حدثنا سفيان، عن عمرو، عن أبي قابوس، عن عبد الله بن عمرو عن النبي ﷺ قال:",
                    matnAr = "«الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ تَبَارَكَ وَتَعَالَى، ارْحَمُوا مَنْ فِي الأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ».",
                    rulingAr = "إسناده صحيح",
                    rulingScholarAr = "شعيب الأرنؤوط",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "deeds_consistent",
            titleAr = "حديث: أحب الأعمال إلى الله أدومها وإن قل",
            coreMatnAr = "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ».",
            topicAr = "المداومة على الطاعة",
            explanationAr = "الاستقامة والاستمرار على العمل الصالح القليل خير من الإكثار المنقطع؛ لأن المداومة توثق صلة العبد بربه وتمنع الفتور والملل.",
            narrations = listOf(
                HadithNarration(
                    id = "consistent_bukhari_6465",
                    collectionId = "bukhari",
                    bookNameAr = "صحيح البخاري",
                    compilerAr = "الإمام محمد بن إسماعيل البخاري",
                    chapterTitleAr = "كتاب الرقاق — باب القصد والمداومة على العمل",
                    hadithNumber = "٦٤٦٥",
                    companionNarratorAr = "أم المؤمنين عائشة رضي الله عنها",
                    isnadChainAr = "حدثنا آدم، حدثنا ابن أبي ذئب، عن سعيد المقبري، عن أبي سلمة بن عبد الرحمن، عن عائشة رضي الله عنها أنها قالت: سُئل النبي ﷺ: أي الأعمال أحب إلى الله؟ قال:",
                    matnAr = "«أَدْوَمُهَا وَإِنْ قَلَّ».",
                    rulingAr = "صحيح (متفق عليه)",
                    rulingScholarAr = "البخاري ومسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "consistent_muslim_783",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب صلاة المسافرين — باب فضيلة العمل الدائم من قيام الليل وغيره",
                    hadithNumber = "٧٨٣",
                    companionNarratorAr = "أم المؤمنين عائشة رضي الله عنها",
                    isnadChainAr = "حدثنا يحيى بن يحيى، أخبرنا خالد بن عبد الله، عن خالد، عن أبي قلابة، عن مسروق، عن عائشة قالت: قال رسول الله ﷺ:",
                    matnAr = "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "qudsi_oppress",
            titleAr = "حديث قدسي: يا عبادي إني حرمت الظلم على نفسي",
            coreMatnAr = "«يَا عِبَادِي إِنِّي حَرَّمْتُ الظُّلْمَ عَلَى نَفْسِي وَجَعَلْتُهُ بَيْنَكُمْ مُحَرَّمًا فَلا تَظَالَمُوا، يَا عِبَادِي كُلُّكُمْ ضَالٌّ إِلا مَنْ هَدَيْتُهُ فَاسْتَهْدُونِي أَهْدِكُمْ...».",
            topicAr = "الأحاديث القدسية والعدل",
            explanationAr = "من أعظم الأحاديث القدسية التي يرويها النبي ﷺ عن ربه عز وجل؛ يقرر كمال عدل الله وتنزهه عن الظلم، وتحريم الظلم بين العباد، وافتقار الخلق جميعاً إلى هداية الله ورزقه ومغفرته، وغنى الله المطلق عن طاعاتهم.",
            narrations = listOf(
                HadithNarration(
                    id = "qudsi_muslim_2577",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب البر والصلة — باب تحريم الظلم",
                    hadithNumber = "٢٥٧٧",
                    companionNarratorAr = "أبو ذر الغفاري رضي الله عنه",
                    isnadChainAr = "حدثنا عبد الله بن عبد الرحمن الدارمي، حدثنا مروان بن محمد الدمشقي، حدثنا سعيد بن عبد العزيز، عن ربيعة بن يزيد، عن أبي إدريس الخولاني، عن أبي ذر، عن النبي ﷺ فيما روى عن الله تبارك وتعالى أنه قال:",
                    matnAr = "«يَا عِبَادِي إِنِّي حَرَّمْتُ الظُّلْمَ عَلَى نَفْسِي وَجَعَلْتُهُ بَيْنَكُمْ مُحَرَّمًا فَلاَ تَظَالَمُوا...».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "qudsi_tirmidhi_2495",
                    collectionId = "tirmidhi",
                    bookNameAr = "جامع الترمذي",
                    compilerAr = "الإمام أبو عيسى الترمذي",
                    chapterTitleAr = "أبواب صفة القيامة — باب منه في فضل التوحيد والاستغفار",
                    hadithNumber = "٢٤٩٥",
                    companionNarratorAr = "أبو ذر الغفاري رضي الله عنه",
                    isnadChainAr = "حدثنا قتيبة، حدثنا مروان بن محمد الدمشقي، عن سعيد بن عبد العزيز، عن ربيعة بن يزيد، عن أبي إدريس الخولاني، عن أبي ذر، عن رسول الله ﷺ عن الله عز وجل قال:",
                    matnAr = "«يَا عِبَادِي إِنِّي حَرَّمْتُ الظُّلْمَ عَلَى نَفْسِي وَجَعَلْتُهُ بَيْنَكُمْ مُحَرَّمًا فَلا تَظَالَمُوا...».",
                    rulingAr = "حسن",
                    rulingScholarAr = "الإمام الترمذي",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "qudsi_collection_17",
                    collectionId = "qudsi",
                    bookNameAr = "الأربعون القدسية",
                    compilerAr = "جمع من الصحاح والسنن",
                    chapterTitleAr = "الحديث السابع عشر",
                    hadithNumber = "١٧",
                    companionNarratorAr = "أبو ذر الغفاري رضي الله عنه",
                    isnadChainAr = "عن أبي ذر الغفاري رضي الله عنه، عن النبي ﷺ فيما يرويه عن ربّه عز وجل أنه قال:",
                    matnAr = "«يا عبادي إني حرمت الظلم على نفسي وجعلته بينكم محرماً فلا تظالموا...».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "رواه مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "malik_taqwa",
            titleAr = "حديث: اتق الله حيثما كنت",
            coreMatnAr = "«اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا، وَخَالِقِ النَّاسَ بِخُلُقٍ حَسَنٍ».",
            topicAr = "التقوى ومكارم الأخلاق",
            explanationAr = "وصية نبوية جامعة تجمع حق الله بالخوف منه في السر والعلن، وحق النفس بالمبادرة إلى التوبة والحسنات الماحية للسيئات، وحق الخلق بحسن المعاملة ولطف المعشر.",
            narrations = listOf(
                HadithNarration(
                    id = "taqwa_tirmidhi_1987",
                    collectionId = "tirmidhi",
                    bookNameAr = "جامع الترمذي",
                    compilerAr = "الإمام أبو عيسى الترمذي",
                    chapterTitleAr = "أبواب البر والصلة — باب ما جاء في معاشرة الناس",
                    hadithNumber = "١٩٨٧",
                    companionNarratorAr = "أبو ذر ومعاذ بن جبل رضي الله عنهما",
                    isnadChainAr = "حدثنا محمد بن بشار، حدثنا عبد الرحمن بن مهدي، حدثنا سفيان، عن حبيب بن أبي ثابت، عن ميمون بن أبي شبيب، عن أبي ذر قال: قال لي رسول الله ﷺ:",
                    matnAr = "«اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا، وَخَالِقِ النَّاسَ بِخُلُقٍ حَسَنٍ».",
                    rulingAr = "حسن صحيح",
                    rulingScholarAr = "الإمام الترمذي والألباني",
                    authenticity = HadithAuthenticity.HASAN
                ),
                HadithNarration(
                    id = "taqwa_ahmad_21354",
                    collectionId = "ahmad",
                    bookNameAr = "مسند أحمد",
                    compilerAr = "الإمام أحمد بن حنبل",
                    chapterTitleAr = "مسند الأنصار — حديث أبي ذر الغفاري",
                    hadithNumber = "٢١٣٥٤",
                    companionNarratorAr = "أبو ذر الغفاري رضي الله عنه",
                    isnadChainAr = "حدثنا عبد الرحمن، عن سفيان، عن حبيب، عن ميمون بن أبي شبيب، عن أبي ذر، قال: قال لي رسول الله ﷺ:",
                    matnAr = "«اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا، وَخَالِقِ النَّاسَ بِخُلُقٍ حَسَنٍ».",
                    rulingAr = "حسن لغيره",
                    rulingScholarAr = "شعيب الأرنؤوط",
                    authenticity = HadithAuthenticity.HASAN
                ),
                HadithNarration(
                    id = "taqwa_malik_1613",
                    collectionId = "malik",
                    bookNameAr = "موطأ مالك",
                    compilerAr = "الإمام مالك بن أنس",
                    chapterTitleAr = "كتاب حسن الخلق — باب ما جاء في حسن الخلق",
                    hadithNumber = "١٦١٣",
                    companionNarratorAr = "معاذ بن جبل رضي الله عنه",
                    isnadChainAr = "حدثني مالك، أنه بلغه أن معاذ بن جبل قال: آخر ما أوصاني به رسول الله ﷺ حين وضعت رجلي في الغرز أن قال:",
                    matnAr = "«أَحْسِنْ خُلُقَكَ لِلنَّاسِ يَا مُعَاذَ بْنَ جَبَلٍ».",
                    rulingAr = "صحيح بمجموع طرقه",
                    rulingScholarAr = "أهل الحديث",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        ),
        HadithCluster(
            id = "sadaqah_never_decreases",
            titleAr = "حديث: ما نقصت صدقة من مال",
            coreMatnAr = "«مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلاَّ عِزًّا، وَمَا تَوَاضَعَ أَحَدٌ لِلَّهِ إِلاَّ رَفَعَهُ اللَّهُ».",
            topicAr = "الصدقة والعفو والتواضع",
            explanationAr = "يبشّر النبي ﷺ بثلاث بركات ربانية: أن الصدقة تبارك المال وتنميه ولا تنقصه، وأن العفو عند المقدرة يورث العز والشرف لا الذل، وأن التواضع لله سبب لرفعة الدرجات في الدنيا والآخرة.",
            narrations = listOf(
                HadithNarration(
                    id = "sadaqah_muslim_2588",
                    collectionId = "muslim",
                    bookNameAr = "صحيح مسلم",
                    compilerAr = "الإمام مسلم بن الحجاج النيسابوري",
                    chapterTitleAr = "كتاب البر والصلة — باب استحباب العفو والتواضع",
                    hadithNumber = "٢٥٨٨",
                    companionNarratorAr = "أبو هريرة رضي الله عنه",
                    isnadChainAr = "حدثنا يحيى بن أيوب وقتيبة وابن حجر قالوا: حدثنا إسماعيل (يعنون ابن جعفر)، عن العلاء، عن أبيه، عن أبي هريرة عن رسول الله ﷺ قال:",
                    matnAr = "«مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلاَّ عِزًّا، وَمَا تَوَاضَعَ أَحَدٌ لِلَّهِ إِلاَّ رَفَعَهُ اللَّهُ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مسلم",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "sadaqah_tirmidhi_2029",
                    collectionId = "tirmidhi",
                    bookNameAr = "جامع الترمذي",
                    compilerAr = "الإمام أبو عيسى الترمذي",
                    chapterTitleAr = "أبواب البر والصلة — باب ما جاء في التواضع",
                    hadithNumber = "٢٠٢٩",
                    companionNarratorAr = "أبو هريرة رضي الله عنه",
                    isnadChainAr = "حدثنا قتيبة، حدثنا إسماعيل بن جعفر، عن العلاء بن عبد الرحمن، عن أبيه، عن أبي هريرة أن رسول الله ﷺ قال:",
                    matnAr = "«مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلاَّ عِزًّا، وَمَا تَوَاضَعَ أَحَدٌ لِلَّهِ إِلاَّ رَفَعَهُ اللَّهُ».",
                    rulingAr = "حسن صحيح",
                    rulingScholarAr = "الإمام الترمذي",
                    authenticity = HadithAuthenticity.SAHIH
                ),
                HadithNarration(
                    id = "sadaqah_malik_1747",
                    collectionId = "malik",
                    bookNameAr = "موطأ مالك",
                    compilerAr = "الإمام مالك بن أنس",
                    chapterTitleAr = "كتاب الصدقة — باب الترغيب في الصدقة",
                    hadithNumber = "١٧٤٧",
                    companionNarratorAr = "أبو هريرة رضي الله عنه",
                    isnadChainAr = "حدثني يحيى، عن مالك، عن العلاء بن عبد الرحمن، عن أبيه، عن أبي هريرة أن رسول الله ﷺ قال:",
                    matnAr = "«مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ رَجُلاً بِعَفْوٍ إِلاَّ عِزًّا، وَمَا تَوَاضَعَ أَحَدٌ لِلَّهِ إِلاَّ رَفَعَهُ اللَّهُ».",
                    rulingAr = "صحيح",
                    rulingScholarAr = "الإمام مالك ومسلم",
                    authenticity = HadithAuthenticity.SAHIH
                )
            )
        )
    )
}
