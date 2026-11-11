package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.util.UUID
import kotlin.random.Random

object GeneralKnowledgeBank {

    private val countryCapitals = listOf(
        Triple("المملكة العربية السعودية", "الرياض", "الشرق الأوسط / قارة آسيا"),
        Triple("جمهورية مصر العربية", "القاهرة", "شمال إفريقيا"),
        Triple("دولة الإمارات العربية المتحدة", "أبوظبي", "الخليج العربي"),
        Triple("دولة قطر", "الدوحة", "الخليج العربي"),
        Triple("مملكة البحرين", "المنامة", "الخليج العربي"),
        Triple("سلطنة عُمان", "مسقط", "شبه الجزيرة العربية"),
        Triple("دولة الكويت", "الكويت", "الخليج العربي"),
        Triple("المملكة الأردنية الهاشمية", "عَمّان", "بلاد الشام"),
        Triple("الجمهورية اللبنانية", "بيروت", "البحر الأبيض المتوسط"),
        Triple("الجمهورية العربية السورية", "دمشق", "بلاد الشام"),
        Triple("جمهورية العراق", "بغداد", "بلاد الرافدين"),
        Triple("المملكة المغربية", "الرباط", "المغرب العربي"),
        Triple("الجمهورية الجزائرية", "الجزائر", "شمال إفريقيا"),
        Triple("الجمهورية التونسية", "تونس", "شمال إفريقيا"),
        Triple("دولة فلسطين", "القدس الشريف", "بلاد الشام"),
        Triple("اليابان", "طوكيو", "شرق آسيا"),
        Triple("فرنسا", "باريس", "غرب أوروبا"),
        Triple("المملكة المتحدة (بريطانيا)", "لندن", "أوروبا"),
        Triple("ألمانيا", "برلين", "وسط أوروبا"),
        Triple("تركيا", "أنقرة", "أوراسيا"),
        Triple("الصين", "بكين", "شرق آسيا"),
        Triple("روسيا", "موسكو", "أوراسيا"),
        Triple("إيطاليا", "روما", "جنوب أوروبا"),
        Triple("كندا", "أوتاوا", "أمريكا الشمالية"),
        Triple("أستراليا", "كانبيرا", "أوقيانوسيا"),
        Triple("البرازيل", "برازيليا", "أمريكا الجنوبية"),
        Triple("إسبانيا", "مدريد", "جنوب غرب أوروبا"),
        Triple("إندونيسيا", "جاكرتا", "جنوب شرق آسيا"),
        Triple("ماليزيا", "كوالالمبور", "جنوب شرق آسيا")
    )

    val questions: List<Question> by lazy {
        listOf(
            // Junior & Young (5-10)
            q("gk_001", "ما هو أسرع حيوان بري على وجه الأرض؟", listOf("الفهد الصياد (الشيتا)", "الأسد", "الغزال", "الحصان"), 0, "الفهد الصياد تبلغ سرعته القصوى أكثر من 100 كم/ساعة في المطاردات القصيرة.", QuizCategory.SCIENCE, DifficultyLevel.EASY, 5, 9, "animals"),
            q("gk_002", "كم عدد كواكب المجموعة الشمسية؟", listOf("8 كواكب", "9 كواكب", "7 كواكب", "10 كواكب"), 0, "كواكب مجموعتنا الشمسية ثمانية: عطارد، الزهرة، الأرض، المريخ، المشتري، زحل، أورانوس، ونبتون.", QuizCategory.SCIENCE, DifficultyLevel.EASY, 6, 10, "space"),
            q("gk_003", "ما هو أكبر كوكب في مجموعتنا الشمسية؟", listOf("كوكب المشتري", "كوكب زحل", "كوكب الأرض", "كوكب نبتون"), 0, "المشتري هو أضخم كواكب النظام الشمسي وحجمه يعادل أكثر من 1300 كوكب مثل الأرض.", QuizCategory.SCIENCE, DifficultyLevel.EASY, 6, 10, "space"),
            q("gk_004", "ما هو الحيوان الملقب بـ (سفينة الصحراء)؟", listOf("الجمل", "الحصان", "الفيل", "النعامة"), 0, "الجمل يلقب بسفينة الصحراء لقدرته الفائقة على تحمل العطش والسير في الرمال.", QuizCategory.GENERAL, DifficultyLevel.EASY, 5, 8, "animals"),
            q("gk_005", "ما هو أكبر محيط على وجه الأرض؟", listOf("المحيط الهادئ", "المحيط الأطلسي", "المحيط الهندي", "المحيط المتجمد"), 0, "المحيط الهادئ هو الأكبر مساحة ويغطي أكثر من ثلث مساحة الكرة الأرضية.", QuizCategory.GEOGRAPHY, DifficultyLevel.EASY, 7, 11, "geography"),
            q("gk_006", "ما هو العضو المسؤول عن ضخ الدم في جسم الإنسان؟", listOf("القلب", "الرئتان", "المعدة", "الكبد"), 0, "القلب هو العضلة الحيوية التي تضخ الدم المؤكسج لجميع أجزاء الجسم.", QuizCategory.SCIENCE, DifficultyLevel.EASY, 5, 9, "human_body"),
            q("gk_007", "ما هو أطول نهر في العالم؟", listOf("نهر النيل", "نهر الأمازون", "نهر المسيسيبي", "نهر الفولغا"), 0, "نهر النيل في قارة إفريقيا هو أطول نهر في العالم بطول يتجاوز 6650 كم.", QuizCategory.GEOGRAPHY, DifficultyLevel.EASY, 8, 12, "rivers"),
            q("gk_008", "ما هو الحيوان الذي يستطيع النوم وهو واقف؟", listOf("الحصان", "الكلب", "القط", "الأرنب"), 0, "الحصان يمتلك جهاز أربطة خاص في أرجله يتيح له تثبيت مفاصله والنوم واقفاً.", QuizCategory.SCIENCE, DifficultyLevel.MEDIUM, 8, 12, "animals"),
            q("gk_009", "ما هو أكبر حيوان يعيش على كوكب الأرض حالياً؟", listOf("الحوت الأزرق", "الفيل الإفريقي", "القرش الأبيض", "الزرافة"), 0, "الحوت الأزرق هو أضخم كائن حي على وجه الأرض ويصل وزنه إلى 180 طناً.", QuizCategory.SCIENCE, DifficultyLevel.EASY, 6, 10, "animals"),
            q("gk_010", "كم عدد حواس الإنسان الأساسية؟", listOf("5 حواس", "4 حواس", "6 حواس", "7 حواس"), 0, "الحواس الخمس هي: البصر، السمع، الشم، التذوق، واللمس.", QuizCategory.SCIENCE, DifficultyLevel.EASY, 5, 8, "human_body"),

            // Intermediate (11-13)
            q("gk_011", "ما هو الغاز الذي تتنفسه النباتات في عملية البناء الضوئي؟", listOf("ثاني أكسيد الكربون", "الأكسجين", "النيتروجين", "الهيدروجين"), 0, "تمتص النباتات ثاني أكسيد الكربون وتنتج غاز الأكسجين الضروري للحياة.", QuizCategory.SCIENCE, DifficultyLevel.MEDIUM, 10, 14, "biology"),
            q("gk_012", "ما هي أعلى قمة جبلية في العالم؟", listOf("قمة إيفرست (جبال الهيمالايا)", "قمة كليمنجارو", "قمة مون بلان", "قمة أكونكاجوا"), 0, "قمة إيفرست في سلسلة الهيمالايا ترتفع حوالي 8848 متراً فوق مستوى سطح البحر.", QuizCategory.GEOGRAPHY, DifficultyLevel.MEDIUM, 10, 14, "mountains"),
            q("gk_013", "ما هو المعدن السائل الوحيد في درجة حرارة الغرفة العادية؟", listOf("الزئبق", "الحديد", "النحاس", "الفضة"), 0, "الزئبق عنصر فلزي فريد بكونه سائلاً في درجات الحرارة والضغط القياسية.", QuizCategory.SCIENCE, DifficultyLevel.MEDIUM, 11, 15, "chemistry"),
            q("gk_014", "ما هو مضاد كلمة (شجاع) في اللغة العربية؟", listOf("جبان", "كريم", "بخيل", "قوي"), 0, "مضاد ومعاكس الشجاعة هو الجبن والخور.", QuizCategory.ARABIC_LANG, DifficultyLevel.EASY, 8, 12, "vocabulary"),
            q("gk_015", "ما هو جمع كلمة (حكيم) في اللغة العربية؟", listOf("حكماء", "حوكم", "أحكام", "محاكم"), 0, "تجمع كلمة حكيم على حكماء.", QuizCategory.ARABIC_LANG, DifficultyLevel.EASY, 9, 13, "grammar"),
            q("gk_016", "من هو مخترع المصباح الكهربائي العملي؟", listOf("توماس إديسون", "ألكسندر بيل", "نيكولا تسلا", "ألبرت أينشتاين"), 0, "العالم والمخترع الأمريكي توماس إديسون طور المصباح الكهربائي المتوهج تجارياً.", QuizCategory.GENERAL, DifficultyLevel.MEDIUM, 10, 14, "inventions"),
            q("gk_017", "في أي قارة تقع غابات الأمازون المطيرة الكبرى؟", listOf("أمريكا الجنوبية", "إفريقيا", "آسيا", "أمريكا الشمالية"), 0, "تقع غابات الأمازون الاستوائية في حوض نهر الأمازون بأمريكا الجنوبية (معظمها بالبرازيل).", QuizCategory.GEOGRAPHY, DifficultyLevel.MEDIUM, 10, 14, "geography"),
            q("gk_018", "ما هي الدولة الملقبة بـ (أرض الشمس المشرقة)؟", listOf("اليابان", "الصين", "كوريا الجنوبية", "الهند"), 0, "تسمى اليابان (نيهون/نيبون) أي منبع أو مشرق الشمس.", QuizCategory.GENERAL, DifficultyLevel.MEDIUM, 10, 14, "culture"),
            q("gk_019", "ما هي أصغر قارة في العالم من حيث المساحة؟", listOf("قارة أستراليا", "قارة أوروبا", "قارة إفريقيا", "أمريكا الجنوبية"), 0, "أستراليا هي أصغر قارات العالم مساحة، بينما آسيا هي الأكبر.", QuizCategory.GEOGRAPHY, DifficultyLevel.MEDIUM, 10, 14, "geography"),
            q("gk_020", "كم عدد عظام جسم الإنسان البالغ؟", listOf("206 عظمة", "300 عظمة", "180 عظمة", "250 عظمة"), 0, "يتكون الهيكل العظمي للإنسان البالغ من 206 عظمات صلبة.", QuizCategory.SCIENCE, DifficultyLevel.MEDIUM, 11, 15, "human_body"),

            // Advanced & Genius (14+)
            q("gk_021", "ما هي سرعة الضوء في الفراغ تقريباً؟", listOf("300,000 كم/ثانية", "150,000 كم/ثانية", "30,000 كم/ثانية", "1,000,000 كم/ثانية"), 0, "تبلغ سرعة الضوء في الفراغ حوالي 299,792 كم/ثانية (300 ألف كم في الثانية).", QuizCategory.SCIENCE, DifficultyLevel.HARD, 14, 120, "physics"),
            q("gk_022", "من هو القائد المسلم الذي فتح الأندلس عام 92 هـ؟", listOf("طارق بن زياد", "موسى بن نصير", "قتيبة بن مسلم", "عقبة بن نافع"), 0, "عبر القائد طارق بن زياد المضيق الذي سمي باسمه وفتح الأندلس.", QuizCategory.HISTORY, DifficultyLevel.HARD, 13, 120, "history"),
            q("gk_023", "ما هو العنصر الكيميائي الأكثر وفرة في الغلاف الجوي للأرض؟", listOf("النيتروجين (حوالي 78%)", "الأكسجين", "ثاني أكسيد الكربون", "الأرجون"), 0, "يشكل غاز النيتروجين حوالي 78% من حجم الهواء في غلافنا الجوي.", QuizCategory.SCIENCE, DifficultyLevel.HARD, 14, 120, "chemistry"),
            q("gk_024", "ما هي عاصمة دولة البرازيل الفيدرالية؟", listOf("برازيليا", "ريو دي جانيرو", "ساو باولو", "سلفادور"), 0, "برازيليا هي العاصمة الإدارية الفيدرالية للبرازيل منذ عام 1960.", QuizCategory.GEOGRAPHY, DifficultyLevel.HARD, 13, 120, "capitals"),
            q("gk_025", "ما هو الاسم القديم لمدينة إسطنبول التاريخية قبل الفتح الإسلامي؟", listOf("القسطنطينية", "أنطاكية", "طرابزون", "أزمير"), 0, "كانت تسمى القسطنطينية عاصمة الإمبراطورية البيزنطية حتى فتحها السلطان محمد الفاتح سنة 1453م.", QuizCategory.HISTORY, DifficultyLevel.HARD, 14, 120, "history"),
            q("gk_026", "ما هو العلم الذي يختص بدراسة الطقس والمناخ وطبقات الجو؟", listOf("علم الأرصاد الجوية (الميتيورولوجيا)", "علم الجيولوجيا", "علم الفلك", "علم المحيطات"), 0, "علم الأرصاد الجوية يبحث في الظواهر الجوية وتقلبات الطقس والضغط والرياح.", QuizCategory.SCIENCE, DifficultyLevel.HARD, 13, 120, "science"),
            q("gk_027", "ما هو أكبر خليج بحري في العالم من حيث المساحة؟", listOf("خليج المكسيك", "خليج البنغال", "الخليج العربي", "خليج هدسون"), 1, "خليج البنغال في شمال المحيط الهندي هو الأكبر مساحة في العالم.", QuizCategory.GEOGRAPHY, DifficultyLevel.GENIUS, 15, 120, "geography"),
            q("gk_028", "من هو مؤلف كتاب (القانون في الطب) الذي دُرّس في أوروبا لقرون؟", listOf("ابن سينا", "أبو بكر الرازي", "ابن النفيس", "ابن رشد"), 0, "الشيخ الرئيس ابن سينا (أفيسينا) ألف موسوعة القانون في الطب الشهيرة.", QuizCategory.HISTORY, DifficultyLevel.HARD, 14, 120, "scholars"),
            q("gk_029", "ما هو الاسم العلمي للعملية التي تصنع بها النباتات غذاءها باستخدام الضوء؟", listOf("التمثيل الضوئي (البناء الضوئي)", "التنفس الخلوي", "التخمر السكري", "الأسموزية"), 0, "التمثيل الضوئي (Photosynthesis) يحول الطاقة الشمسية إلى طاقة كيميائية مخزنة.", QuizCategory.SCIENCE, DifficultyLevel.HARD, 12, 120, "biology"),
            q("gk_030", "ما هي المادة التي يتكون منها هيكل الأظافر والشعر في الإنسان؟", listOf("الكيراتين", "الكولاجين", "الهيموجلوبين", "الميلانين"), 0, "الكيراتين بروتين ليفي قوي يشكل المكون الرئيسي للأظافر والشعر وطبقة البشرة الخارجية.", QuizCategory.SCIENCE, DifficultyLevel.GENIUS, 15, 120, "biology")
        )
    }

    fun generateDynamicQuestion(diff: DifficultyLevel, minAge: Int): Question {
        val pool = questions.filter {
            minAge in it.minAge..it.maxAge || (minAge >= 18 && it.minAge <= minAge)
        }.ifEmpty { questions }
        return pool.random().shuffledOptions().copy(
            id = "gen_gk_${UUID.randomUUID()}",
            difficulty = diff,
            source = "generated"
        )
    }

    fun generateDynamicCapitalQuestion(diff: DifficultyLevel, minAge: Int): Question {
        val item = countryCapitals.random()
        val otherCapitals = countryCapitals.filter { it.second != item.second }.map { it.second }.shuffled().take(3)
        val options = (otherCapitals + item.second).shuffled()

        return Question(
            id = "gen_cap_${UUID.randomUUID()}",
            questionText = "ما هي عاصمة دولة (${item.first})؟",
            options = options,
            correctIndex = options.indexOf(item.second),
            explanation = "عاصمة ${item.first} هي مدينة (${item.second})، وتقع في ${item.third}.",
            category = QuizCategory.GEOGRAPHY,
            difficulty = diff,
            minAge = minAge,
            maxAge = 120,
            subCategory = "capitals",
            source = "generated"
        )
    }

    private fun q(
        id: String,
        text: String,
        options: List<String>,
        correctIdx: Int,
        exp: String,
        cat: QuizCategory,
        diff: DifficultyLevel,
        minAge: Int,
        maxAge: Int,
        subCat: String
    ): Question {
        return Question(
            id = id,
            questionText = text,
            options = options,
            correctIndex = correctIdx,
            explanation = exp,
            category = cat,
            difficulty = diff,
            minAge = minAge,
            maxAge = maxAge,
            subCategory = subCat,
            source = "fixed"
        ).shuffledOptions()
    }
}
