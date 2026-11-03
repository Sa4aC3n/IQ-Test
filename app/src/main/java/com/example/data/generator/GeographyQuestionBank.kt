package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.util.UUID
import kotlin.random.Random

object GeographyQuestionBank {

    private data class GeoItem(
        val question: String,
        val correct: String,
        val distractors: List<String>,
        val explanation: String,
        val diff: DifficultyLevel,
        val minAge: Int,
        val maxAge: Int,
        val subCategory: String
    )

    private val geoPool = listOf(
        // Junior (5-7) & Young (8-10)
        GeoItem(
            "ما هي أكبر قارة في العالم من حيث المساحة وعدد السكان؟",
            "قارة آسيا",
            listOf("قارة إفريقيا", "قارة أوروبا", "قارة أمريكا الشمالية"),
            "آسيا هي أكبر قارات الأرض مساحة وتضم أكثر من 60% من سكان العالم.",
            DifficultyLevel.EASY, 6, 10, "continents"
        ),
        GeoItem(
            "ما هو النهر العظيم الذي يمر في مصر والسودان ويصب في البحر المتوسط؟",
            "نهر النيل",
            listOf("نهر دجلة", "نهر الفرات", "نهر الأردن"),
            "نهر النيل شريان الحياة في مصر والسودان وهو أطول أنهار العالم.",
            DifficultyLevel.EASY, 6, 10, "rivers"
        ),
        GeoItem(
            "ما هو المسطح المائي المالح الذي يفصل بين قارتي إفريقيا وآسيا؟",
            "البحر الأحمر",
            listOf("البحر الأسود", "بحر البلطيق", "بحر قزوين"),
            "البحر الأحمر هو ممر مائي استراتيجي يفصل شبه الجزيرة العربية عن شمال وشرق إفريقيا.",
            DifficultyLevel.MEDIUM, 8, 12, "seas"
        ),
        GeoItem(
            "ما هي عاصمة جمهورية مصر العربية؟",
            "مدينة القاهرة",
            listOf("مدينة الإسكندرية", "مدينة أسوان", "مدينة الجيزة"),
            "القاهرة عاصمة مصر وأكبر مدن العالم العربي والشرق الأوسط سكاناً.",
            DifficultyLevel.EASY, 6, 10, "capitals"
        ),
        GeoItem(
            "ما هي عاصمة المملكة العربية السعودية؟",
            "مدينة الرياض",
            listOf("مدينة جدة", "مكة المكرمة", "الدمام"),
            "الرياض هي العاصمة السياسية والإدارية للمملكة العربية السعودية وأكبر مدنها.",
            DifficultyLevel.EASY, 6, 10, "capitals"
        ),

        // Intermediate (11-13)
        GeoItem(
            "ما هو المضيق المائي الاستراتيجي الذي يربط بين البحر الأبيض المتوسط والمحيط الأطلسي؟",
            "مضيق جبل طارق",
            listOf("مضيق باب المندب", "مضيق هرمز", "مضيق البوسفور"),
            "مضيق جبل طارق يفصل بين المغرب وإسبانيا ويربط المتوسط بالأطلسي.",
            DifficultyLevel.MEDIUM, 10, 14, "straits"
        ),
        GeoItem(
            "ما هي أكبر صحراء حارة في العالم وتغطي معظم شمال قارة إفريقيا؟",
            "الصحراء الكبرى",
            listOf("صحراء الربع الخالي", "صحراء جوبي", "صحراء كالاهاري"),
            "الصحراء الكبرى تمتد على مساحة تقارب 9 ملايين كم² في شمال إفريقيا.",
            DifficultyLevel.EASY, 9, 13, "deserts"
        ),
        GeoItem(
            "ما هي أعلى سلسلة جبال في العالم وتحتوي على قمة إيفرست؟",
            "سلسلة جبال الهيمالايا",
            listOf("جبال الألب", "جبال الأنديز", "جبال الروكي"),
            "جبال الهيمالايا في قارة آسيا تضم أعلى قمم الكوكب وتفصل شبه القارة الهندية عن هضبة التبت.",
            DifficultyLevel.MEDIUM, 10, 14, "mountains"
        ),
        GeoItem(
            "ما هو النهر الأكثر غزارة وتدفقاً للمياه في العالم ويقع في أمريكا الجنوبية؟",
            "نهر الأمازون",
            listOf("نهر النيل", "نهر اليانغتسي", "نهر الميسيسيبي"),
            "نهر الأمازون يمتلك أكبر حوض تصريف مائي في العالم ويضخ نحو خمس المياه العذبة في المحيطات.",
            DifficultyLevel.MEDIUM, 10, 14, "rivers"
        ),

        // Advanced & Genius (14+)
        GeoItem(
            "ما هي أصغر دولة مستقلة في العالم من حيث المساحة وعدد السكان؟",
            "دولة الفاتيكان (0.44 كم²)",
            listOf("إمارة موناكو", "سان مارينو", "ليختنشتاين"),
            "تقع دولة الفاتيكان داخل العاصمة الإيطالية روما وتبلغ مساحتها أقل من نصف كيلومتر مربع.",
            DifficultyLevel.HARD, 13, 120, "countries"
        ),
        GeoItem(
            "ما هو المضيق المائي الذي يمر عبره نحو خمس تجارة النفط العالمية ويربط الخليج العربي ببحر عُمان؟",
            "مضيق هرمز",
            listOf("مضيق باب المندب", "مضيق ملقا", "مضيق الدردنيل"),
            "مضيق هرمز منفذ بحري حيوي للطاقة تشرف عليه سلطنة عُمان وإيران.",
            DifficultyLevel.HARD, 13, 120, "straits"
        ),
        GeoItem(
            "ما هي الدولة الوحيدة في العالم التي تمثل قارة كاملة بمفردها؟",
            "دولة أستراليا",
            listOf("روسيا", "كندا", "البرازيل"),
            "أستراليا جزيرة قارية ضخمة تشكل بلداً وقارة مستقلة في نصف الكرة الجنوبي.",
            DifficultyLevel.HARD, 12, 120, "continents"
        ),
        GeoItem(
            "ما هي أعمق نقطة محيطية معروفة على كوكب الأرض؟",
            "خندق ماريانا (عمق تشالنجر ~11 كم)",
            listOf("خندق بورتوريكو", "خندق جاوة", "خندق تونغا"),
            "يقع خندق ماريانا في غرب المحيط الهادئ ويصل عمقه إلى ما يقارب 11,034 متراً تحت سطح البحر.",
            DifficultyLevel.GENIUS, 14, 120, "oceans"
        ),
        GeoItem(
            "ما هي أطول سلسلة جبال قارية متصلة في العالم وتمتد بطول الساحل الغربي لأمريكا الجنوبية؟",
            "سلسلة جبال الأنديز (~7000 كم)",
            listOf("جبال الهيمالايا", "جبال الأورال", "جبال أطلس"),
            "تمتد جبال الأنديز لأكثر من 7 آلاف كيلومتر عبر 7 دول في أمريكا الجنوبية.",
            DifficultyLevel.HARD, 13, 120, "mountains"
        )
    )

    val questions: List<Question> by lazy {
        geoPool.mapIndexed { index, item ->
            val options = (item.distractors + item.correct).shuffled()
            Question(
                id = "geo_${index + 1}",
                questionText = item.question,
                options = options,
                correctIndex = options.indexOf(item.correct),
                explanation = item.explanation,
                category = QuizCategory.GEOGRAPHY,
                difficulty = item.diff,
                minAge = item.minAge,
                maxAge = item.maxAge,
                subCategory = item.subCategory,
                source = "fixed"
            ).shuffledOptions()
        }
    }

    fun generateDynamicGeographyQuestion(diff: DifficultyLevel, userAge: Int): Question {
        return if (Random.nextBoolean()) {
            GeneralKnowledgeBank.generateDynamicCapitalQuestion(diff, userAge)
        } else {
            val pool = geoPool.filter {
                userAge in it.minAge..it.maxAge || (userAge >= 18 && it.minAge <= userAge)
            }.ifEmpty { geoPool }

            val picked = pool.random()
            val options = (picked.distractors.shuffled().take(3) + picked.correct).shuffled()

            Question(
                id = "gen_geo_${UUID.randomUUID()}",
                questionText = picked.question,
                options = options,
                correctIndex = options.indexOf(picked.correct),
                explanation = picked.explanation,
                category = QuizCategory.GEOGRAPHY,
                difficulty = diff,
                minAge = picked.minAge,
                maxAge = picked.maxAge,
                subCategory = picked.subCategory,
                source = "generated"
            ).shuffledOptions()
        }
    }
}
