package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.util.UUID
import kotlin.random.Random

object ArabicLanguageBank {

    private data class VocabItem(
        val word: String,
        val correct: String,
        val distractors: List<String>,
        val questionPrompt: String,
        val explanation: String,
        val subCategory: String,
        val diff: DifficultyLevel,
        val minAge: Int,
        val maxAge: Int
    )

    private val dynamicAntonyms = listOf(
        VocabItem("شجاع", "جبان", listOf("كريم", "قوي", "سريع"), "ما هو مضاد كلمة (شجاع) في اللغة العربية؟", "مضاد الشجاعة هو الجبن والخور، فالشجاع يقدم والجبان يتراجع.", "antonyms", DifficultyLevel.EASY, 6, 10),
        VocabItem("كريم", "بخيل", listOf("فقير", "غاضب", "ضعيف"), "ما هو عكس كلمة (كريم)؟", "الكرم هو الجود وبذل العطاء، وعكسه البخل والشح.", "antonyms", DifficultyLevel.EASY, 6, 10),
        VocabItem("حق", "باطل", listOf("كذب", "ظلم", "ضلال"), "ما هو نقيض كلمة (الحق) في لغة الضاد؟", "الحق نقيضه الباطل، قال تعالى: {وَقُلْ جَاءَ الْحَقُّ وَزَهَقَ الْبَاطِلُ}.", "antonyms", DifficultyLevel.EASY, 7, 12),
        VocabItem("الأمانة", "الخيانة", listOf("الغضب", "الكذب", "الجهل"), "ما هو مضاد كلمة (الأمانة)؟", "الأمانة خلق حميد يقابله وينقضه الخيانة والغدر.", "antonyms", DifficultyLevel.EASY, 6, 11),
        VocabItem("تواضع", "تكبّر", listOf("شجاعة", "طمع", "حقد"), "ما هو مضاد كلمة (التواضع)؟", "التواضع هو خفض الجناح ولين الجانب، ونقيضه الكبر والغرور.", "antonyms", DifficultyLevel.MEDIUM, 9, 14),
        VocabItem("وفاء", "غدر", listOf("بخل", "كسل", "حزن"), "ما هو نقيض خصلة (الوفاء)؟", "الوفاء بالعهد نقيضه الغدر ونكث العهود.", "antonyms", DifficultyLevel.MEDIUM, 9, 14),
        VocabItem("العدل", "الظلم", listOf("القسوة", "الضعف", "التهاون"), "ما هو مضاد كلمة (العدل)؟", "العدل هو إعطاء كل ذي حق حقه، وعكسه الظلم والجور.", "antonyms", DifficultyLevel.EASY, 7, 12),
        VocabItem("نشيط", "كسول", listOf("بطيء", "حزين", "متعب"), "ما هو عكس كلمة (نشيط)؟", "النشاط يقابله الكسل والخمول.", "antonyms", DifficultyLevel.EASY, 5, 8),
        VocabItem("ابتسامة", "عبوس", listOf("بكاء", "صراخ", "نوم"), "ما هو مضاد كلمة (الابتسامة) والبشاشة؟", "الابتسام نقيضه العبوس وتقطيب الوجه.", "antonyms", DifficultyLevel.EASY, 6, 10),
        VocabItem("صعود", "هبوط", listOf("توقف", "رجوع", "دوران"), "ما هو مضاد كلمة (صعود)؟", "الصعود يقابله الهبوط والنزول.", "antonyms", DifficultyLevel.EASY, 5, 9),
        VocabItem("الإيثار", "الأَثَرة (الأنانية)", listOf("البخل", "الرياء", "الجبن"), "ما هو نقيض خلق (الإيثار) الرفيع؟", "الإيثار هو تفضيل الغير على النفس، ونقيضه الأَثَرة وحب الذات.", "antonyms", DifficultyLevel.HARD, 13, 120),
        VocabItem("سخاء", "شُحّ", listOf("جفاء", "خوف", "عجز"), "ما هو مضاد كلمة (السخاء) في المعاجم العربية؟", "السخاء هو الجود والفيض، ومضاده الشح والضنة.", "antonyms", DifficultyLevel.HARD, 13, 120),
        VocabItem("إفراط", "تفريط", listOf("إهمال", "جهل", "عجلة"), "ما هو اللفظ المقابل لمصطلح (الإفراط) في التوازن اللغوي؟", "الإفراط هو مجاوزة الحد والزيادة، والتفريط هو التقصير والنقصان.", "antonyms", DifficultyLevel.GENIUS, 15, 120),
        VocabItem("جليّ", "غامض", listOf("بعيد", "صعب", "مستحيل"), "ما هو مضاد كلمة (جليّ) كقولنا: أمر جليّ؟", "الجلي هو الواضح الظاهر الذي لا خفاء فيه، ومضاده الغامض والمبهم.", "antonyms", DifficultyLevel.MEDIUM, 11, 16),
        VocabItem("عصيب", "يسير", listOf("هادئ", "مشرق", "قريب"), "ما هو مضاد كلمة (عصيب) كقولنا: وقت عصيب؟", "الأمر العصيب هو الشديد المتأزم، ومضاده الأمر اليسير السهل.", "antonyms", DifficultyLevel.HARD, 13, 120)
    )

    private val dynamicSynonyms = listOf(
        VocabItem("السرور", "الفرح والبهجة", listOf("الحزن", "القلق", "التعب"), "ما هو مرادف كلمة (السرور)؟", "السرور في لغة العرب هو الفرح وانشراح الصدر والبهجة.", "synonyms", DifficultyLevel.EASY, 6, 10),
        VocabItem("الغيث", "المطر النافع", listOf("الريح العاصفة", "السحاب الأسود", "البرد الشديد"), "ما هو معنى كلمة (الغيث) في لغة القرآن الكريم؟", "الغيث هو المطر الذي يغيث الأرض والعباد بعد القنوط والجدب.", "synonyms", DifficultyLevel.EASY, 7, 12),
        VocabItem("حذق", "مهارة وإتقان", listOf("سرعة فقط", "قوة بدنية", "شهرة"), "ماذا يعني وصف الشخص بأنه ذو (حِذْق)؟", "الحِذْق هو المهارة والبراعة والإتقان في أداء الشيء.", "synonyms", DifficultyLevel.MEDIUM, 10, 15),
        VocabItem("الشهامة", "المروءة والنجدة", listOf("الشهرة والجاه", "الثراء والغنى", "الصمت والهدوء"), "ما هو مرادف خصلة (الشهامة) العربية؟", "الشهامة هي عزة النفس والمروءة والمسارعة إلى نجدة المحتاج.", "synonyms", DifficultyLevel.MEDIUM, 10, 15),
        VocabItem("الهيجاء", "الحرب والمعركة", listOf("العاصفة الثلجية", "الصحراء القاحلة", "الظلمة الشديدة"), "ما هو معنى كلمة (الهيجاء) في الشعر العربي القديم؟", "الهيجاء هي الحرب وساحة القتال، من هاجت الحرب إذا اشتدت.", "synonyms", DifficultyLevel.HARD, 14, 120),
        VocabItem("الثرى", "التراب النديّ", listOf("السماء الصافية", "الماء العذب", "الصخر الصلب"), "ما هو المعنى الدقيق لكلمة (الثرى)؟", "الثرى هو التراب اللين الندي، ومنه قيل: شتان بين الثريا والثرى.", "synonyms", DifficultyLevel.HARD, 13, 120),
        VocabItem("السؤدد", "الشرف والسيادة والمجد", listOf("المال والذهب", "النسب فقط", "القوة الغاشمة"), "ما هو معنى نيل (السؤدد) في الأدب والبلاغة؟", "السؤدد هو المجد والسيادة وعلو المنزلة بين القوم بحسن الخصال.", "synonyms", DifficultyLevel.GENIUS, 15, 120),
        VocabItem("الوسن", "أول النوم والنعاس", listOf("النوم العميق", "الأرق الشديد", "الكابوس المفزع"), "ماذا يقصد بـ (الوَسَن) في دقة التعبير العربي؟", "الوسن هو بداية ثقل النوم والنعاس في العين قبل استغراق الذهن.", "synonyms", DifficultyLevel.GENIUS, 16, 120)
    )

    private val dynamicPlurals = listOf(
        VocabItem("طائر", "طيور وأطيار", listOf("طائرون", "طائرات", "طوارير"), "ما هو الجمع الصحيح لكلمة (طائر)؟", "يجمع طائر جمع تكسير على طيور وأطيار.", "plurals", DifficultyLevel.EASY, 7, 11),
        VocabItem("دلو", "دِلاء وأَدْلٍ", listOf("دلوات", "دوالين", "أدلوة"), "ما هو جمع كلمة (دلو) في المعاجم؟", "يجمع الدلو على دِلاء، ودُلِيّ، وأَدْلٍ.", "plurals", DifficultyLevel.MEDIUM, 10, 15),
        VocabItem("فؤاد", "أفئدة", listOf("فؤادات", "فؤود", "فوائد"), "ما هو جمع كلمة (فؤاد) كما ورد في القرآن الكريم؟", "جمع فؤاد هو أفئدة، قال تعالى: {إِنَّ السَّمْعَ وَالْبَصَرَ وَالْفُؤَادَ كُلُّ أُولَٰئِكَ كَانَ عَنْهُ مَسْئُولًا}.", "plurals", DifficultyLevel.MEDIUM, 9, 14),
        VocabItem("إنسان", "أناسيّ وأناسي", listOf("إنسانيات", "إنسانين", "أناس فقط"), "ما هو الجمع الدقيق لكلمة (إنسان) في لغة الضاد؟", "يجمع إنسان على أناسيّ، وأناس، قال تعالى: {وَأَنَاسِيَّ كَثِيرًا}.", "plurals", DifficultyLevel.HARD, 13, 120),
        VocabItem("حليب", "لا يُجمع لأنه اسم جنس", listOf("أحلبة", "حلبات", "حلائب"), "هل تُجمع كلمة (حليب) في اللغة العربية؟", "الحليب اسم جنس إفرادي يدل على القليل والكثير ولا يجمع في القياس.", "plurals", DifficultyLevel.GENIUS, 15, 120),
        VocabItem("عقرب", "عقارب", listOf("عقربات", "عقاريب", "أعقرب"), "ما هو جمع كلمة (عقرب)؟", "تجمع عقرب على عقارب.", "plurals", DifficultyLevel.EASY, 7, 11),
        VocabItem("صحراء", "صحارى وصحراوات", listOf("أصحار", "صحرين", "صحارير"), "ما هو جمع كلمة (صحراء)؟", "تجمع صحراء على صحارى وصحارٍ وصحراوات.", "plurals", DifficultyLevel.MEDIUM, 10, 14)
    )

    val questions: List<Question> by lazy {
        val all = mutableListOf<Question>()
        (dynamicAntonyms + dynamicSynonyms + dynamicPlurals).forEachIndexed { index, item ->
            val options = (item.distractors + item.correct).shuffled()
            all.add(
                Question(
                    id = "ar_lang_${index + 1}",
                    questionText = item.questionPrompt,
                    options = options,
                    correctIndex = options.indexOf(item.correct),
                    explanation = item.explanation,
                    category = QuizCategory.ARABIC_LANG,
                    difficulty = item.diff,
                    minAge = item.minAge,
                    maxAge = item.maxAge,
                    subCategory = item.subCategory,
                    source = "fixed"
                ).shuffledOptions()
            )
        }
        all
    }

    fun generateDynamicVocabularyQuestion(diff: DifficultyLevel, userAge: Int): Question {
        val pool = (dynamicAntonyms + dynamicSynonyms + dynamicPlurals).filter {
            userAge in it.minAge..it.maxAge || (userAge >= 18 && it.minAge <= userAge)
        }.ifEmpty { dynamicAntonyms + dynamicSynonyms }

        val picked = pool.random()
        val options = (picked.distractors.shuffled().take(3) + picked.correct).shuffled()

        return Question(
            id = "gen_ar_${UUID.randomUUID()}",
            questionText = picked.questionPrompt,
            options = options,
            correctIndex = options.indexOf(picked.correct),
            explanation = picked.explanation,
            category = QuizCategory.ARABIC_LANG,
            difficulty = diff,
            minAge = picked.minAge,
            maxAge = picked.maxAge,
            subCategory = picked.subCategory,
            source = "generated"
        ).shuffledOptions()
    }
}
