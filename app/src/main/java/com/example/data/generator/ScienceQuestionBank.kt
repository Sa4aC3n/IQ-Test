package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.util.UUID

object ScienceQuestionBank {

    private data class ScienceItem(
        val question: String,
        val correct: String,
        val distractors: List<String>,
        val explanation: String,
        val diff: DifficultyLevel,
        val minAge: Int,
        val maxAge: Int,
        val subCategory: String
    )

    private val sciencePool = listOf(
        // Junior (5-7)
        ScienceItem(
            "ما هو العضو الذي نستخدمه لسماع الأصوات من حولنا؟",
            "الأذنان",
            listOf("العينان", "الأنف", "اللسان"),
            "الأذنان هما حاسة السمع التي تلتقط الموجات الصوتية وترسلها للدماغ.",
            DifficultyLevel.EASY, 5, 8, "anatomy"
        ),
        ScienceItem(
            "أي من هذه الكائنات يعيش ويتنفس تحت الماء بواسطة الخياشيم؟",
            "الأسماك",
            listOf("الطيور", "الأرانب", "القطط"),
            "تمتلك الأسماك خياشيم متخصصة تمكنها من استخلاص الأكسجين المذاب في الماء.",
            DifficultyLevel.EASY, 5, 8, "animals"
        ),
        ScienceItem(
            "ماذا يعطينا ضوء الشمس والدفء في النهار؟",
            "الشمس",
            listOf("القمر", "النجوم", "الغيوم"),
            "الشمس هي النجم المركزي لنظامنا الشمسي ومصدر الضوء والحرارة الأساسي لكوكب الأرض.",
            DifficultyLevel.EASY, 5, 8, "space"
        ),
        ScienceItem(
            "ما هو الجزء في النبات المسؤول عن تثبيته في التربة وامتصاص الماء؟",
            "الجذور",
            listOf("الأوراق", "الأزهار", "الثمار"),
            "تمتد الجذور داخل التربة لامتصاص الماء والأملاح المعدنية وتثبيت ساق النبات.",
            DifficultyLevel.EASY, 6, 9, "plants"
        ),

        // Young (8-10)
        ScienceItem(
            "ما هو الغاز الرئيسي الذي يتنفسه الإنسان لكي يحيا؟",
            "الأكسجين",
            listOf("ثاني أكسيد الكربون", "الهيليوم", "النيتروجين"),
            "الأكسجين غاز حيوي يدخل للرئتين ويحمله الدم إلى جميع خلايا الجسم لإنتاج الطاقة.",
            DifficultyLevel.EASY, 8, 11, "human_body"
        ),
        ScienceItem(
            "كم كوكباً يدور حول الشمس في مجموعتنا الشمسية؟",
            "8 كواكب",
            listOf("9 كواكب", "7 كواكب", "10 كواكب"),
            "كواكب المجموعة الشمسية هي ثمانية كواكب وفق تصنيف الاتحاد الفلكي الدولي.",
            DifficultyLevel.EASY, 8, 11, "space"
        ),
        ScienceItem(
            "ما هو أقرب كوكب إلى الشمس في المجموعة الشمسية؟",
            "كوكب عطارد",
            listOf("كوكب الزهرة", "كوكب المريخ", "كوكب الأرض"),
            "عطارد هو الكوكب الأقرب للشمس ولذلك يدور حولها في أسرع مدار (88 يوماً فقط).",
            DifficultyLevel.MEDIUM, 8, 12, "space"
        ),
        ScienceItem(
            "أي حيوان من هؤلاء ينتمي إلى فئة الثدييات التي تلد وترضع صغارها؟",
            "الدولفين",
            listOf("التمساح", "سمكة القرش", "الصقر"),
            "الدولفين من الثدييات البحرية التي تتنفس الهواء برئتيها وتلد وترضع صغارها الحليب.",
            DifficultyLevel.MEDIUM, 8, 12, "animals"
        ),
        ScienceItem(
            "في أي حالة من حالات المادة يكون الماء عندما يتحول إلى ثلج صلب؟",
            "الحالة الصلبة",
            listOf("الحالة السائلة", "الحالة الغازية", "حالة البلازما"),
            "الماء يتجمد عند الصفر المئوي ويتحول من الحالة السائلة إلى الحالة الصلبة (جليد).",
            DifficultyLevel.EASY, 7, 11, "physics"
        ),

        // Intermediate (11-13)
        ScienceItem(
            "ما هي أصغر وحدة بنائية ووظيفية في جميع الكائنات الحية؟",
            "الخلية",
            listOf("الذرة", "الجزيء", "النسيج"),
            "الخلية هي الوحدة الأساسية للحياة، ومنها تتكون الأنسجة والأعضاء.",
            DifficultyLevel.MEDIUM, 10, 14, "biology"
        ),
        ScienceItem(
            "ما هو الكوكب الملقب بـ (الكوكب الأحمر) بسبب وفرة أكسيد الحديد في تربته؟",
            "كوكب المريخ",
            listOf("كوكب المشتري", "كوكب الزهرة", "كوكب زحل"),
            "يبدو المريخ بلون أحمر صخري ناتج عن وفرة صدأ الحديد (أكسيد الحديد) على سطحه.",
            DifficultyLevel.EASY, 9, 13, "space"
        ),
        ScienceItem(
            "ما هو المعدن السائل الوحيد في درجة حرارة الغرفة القياسية؟",
            "الزئبق (Hg)",
            listOf("الحديد", "النحاس", "الفضة"),
            "الزئبق فلز استثنائي بكونه سائلاً في درجات الحرارة والضغط العادية ويستخدم في مقاييس الحرارة.",
            DifficultyLevel.MEDIUM, 11, 15, "chemistry"
        ),
        ScienceItem(
            "ما هي القوة التي تجذب الأجسام نحو مركز الأرض وتمنعنا من الطفو في الهواء؟",
            "قوة الجاذبية الأرضية",
            listOf("القوة الكهرومغناطيسية", "قوة الطرد المركزي", "الضغط الجوي"),
            "الجاذبية الأرضية هي قوة الشد المؤثرة بين الكتل، واكتشف قوانينها العالم إسحاق نيوتن.",
            DifficultyLevel.EASY, 10, 14, "physics"
        ),
        ScienceItem(
            "أي جزء من أجزاء الخلية النباتية يحتوي على صبغة الكلوروفيل الخضراء المسؤولة عن امتصاص الضوء؟",
            "البلاستيدات الخضراء",
            listOf("الميتوكوندريا", "النواة", "الجدار الخلوي"),
            "البلاستيدات الخضراء تحتوي على صبغة الكلوروفيل وتتم بداخلها عملية البناء الضوئي.",
            DifficultyLevel.MEDIUM, 11, 15, "biology"
        ),

        // Advanced & Genius (14+)
        ScienceItem(
            "ما هو العضو الأكثر استهلاكاً للطاقة والأكسجين في جسم الإنسان مقارنة بحجمه؟",
            "الدماغ البشري",
            listOf("الكبد", "القلب", "الكليتان"),
            "يمثل الدماغ حوالي 2% فقط من وزن الجسم، ولكنه يستهلك أكثر من 20% من مجمل طاقة الجسم وأكسجينه.",
            DifficultyLevel.HARD, 13, 120, "neuroscience"
        ),
        ScienceItem(
            "ما هو العنصر الكيميائي الأكثر وفرة في الكون بأسره؟",
            "الهيدروجين (H)",
            listOf("الهيليوم", "الأكسجين", "الكربون"),
            "يشكل غاز الهيدروجين نحو 75% من الكتلة العنصرية للكون، وهو الوقود الأساسي للنجوم.",
            DifficultyLevel.HARD, 14, 120, "astronomy"
        ),
        ScienceItem(
            "ما هو أسرع شيء في الكون وفق النظرية النسبية الخاصة؟",
            "سرعة الضوء في الفراغ (~300 ألف كم/ث)",
            listOf("سرعة الصوت في الحديد", "سرعة الإشارات العصبية", "سرعة الرياح الشمسية"),
            "سرعة الضوء في الفراغ هي الحد الأقصى الكوني لسرعة انتقال أي طاقة أو معلومة وتبلغ 299,792 كم/ثانية.",
            DifficultyLevel.HARD, 14, 120, "physics"
        ),
        ScienceItem(
            "ما هي فصيلة الدم التي تعتبر (المعطي العام) لجميع الفصائل في كريات الدم الحمراء؟",
            "فصيلة الدم O سالب (O-)",
            listOf("فصيلة AB موجب", "فصيلة A موجب", "فصيلة B سالب"),
            "خلايا الدم من نوع O- لا تحتوي على مستضدات A أو B أو عامل الريزوس Rh، ولذا يتقبلها أي مريض في الطوارئ.",
            DifficultyLevel.GENIUS, 15, 120, "medicine"
        ),
        ScienceItem(
            "ما هو الهرمون المسؤول عن تنظيم مستوى السكر (الجلوكوز) في الدم ويفرزه البنكرياس؟",
            "هرمون الأنسولين",
            listOf("هرمون الأدرينالين", "هرمون الثيروكسين", "هرمون النمو"),
            "تفرز خلايا بيتا في جزر لانجرهانز بالبنكرياس الأنسولين لمساعدة الخلايا على امتصاص الجلوكوز.",
            DifficultyLevel.HARD, 13, 120, "medicine"
        ),
        ScienceItem(
            "ما هي الطبقة في الغلاف الجوي التي تمنع وصول الأشعة فوق البنفسجية (UV) الضارة إلى سطح الأرض؟",
            "طبقة الأوزون في الستراتوسفير",
            listOf("طبقة التروبوسفير", "طبقة الميزوسفير", "طبقة الثيرموسفير"),
            "تتكون طبقة الأوزون من غاز O3 وتمتص نسبة هائلة من أشعة الشمس فوق البنفسجية القصيرة المؤذية للكائنات.",
            DifficultyLevel.HARD, 13, 120, "earth_science"
        )
    )

    val questions: List<Question> by lazy {
        sciencePool.mapIndexed { index, item ->
            val options = (item.distractors + item.correct).shuffled()
            Question(
                id = "sci_${index + 1}",
                questionText = item.question,
                options = options,
                correctIndex = options.indexOf(item.correct),
                explanation = item.explanation,
                category = QuizCategory.SCIENCE,
                difficulty = item.diff,
                minAge = item.minAge,
                maxAge = item.maxAge,
                subCategory = item.subCategory,
                source = "fixed"
            ).shuffledOptions()
        }
    }

    fun generateDynamicScienceQuestion(diff: DifficultyLevel, userAge: Int): Question {
        val pool = sciencePool.filter {
            userAge in it.minAge..it.maxAge || (userAge >= 18 && it.minAge <= userAge)
        }.ifEmpty { sciencePool }

        val picked = pool.random()
        val options = (picked.distractors.shuffled().take(3) + picked.correct).shuffled()

        return Question(
            id = "gen_sci_${UUID.randomUUID()}",
            questionText = picked.question,
            options = options,
            correctIndex = options.indexOf(picked.correct),
            explanation = picked.explanation,
            category = QuizCategory.SCIENCE,
            difficulty = diff,
            minAge = picked.minAge,
            maxAge = picked.maxAge,
            subCategory = picked.subCategory,
            source = "generated"
        ).shuffledOptions()
    }
}
