package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.util.UUID

object HistoryQuestionBank {

    private data class HistoryItem(
        val question: String,
        val correct: String,
        val distractors: List<String>,
        val explanation: String,
        val diff: DifficultyLevel,
        val minAge: Int,
        val maxAge: Int,
        val subCategory: String
    )

    private val historyPool = listOf(
        // Junior (5-7) & Young (8-10)
        HistoryItem(
            "ما هي الآثار الحجرية الضخمة الشهيرة التي بناها الفراعنة في الجيزة بمصر القديمة؟",
            "الأهرامات الثلاثة وأبو الهول",
            listOf("برج إيفل", "سور الصين العظيم", "الكولوسيوم"),
            "بنى ملوك مصر القدماء أهرامات الجيزة الخالدة (خوفو، خفرع، ومنقرع) كمعالم تاريخية شهيرة.",
            DifficultyLevel.EASY, 6, 10, "ancient"
        ),
        HistoryItem(
            "من هو القائد المسلم الذي فتح مصر في عهد أمير المؤمنين عمر بن الخطاب؟",
            "عمرو بن العاص رضي الله عنه",
            listOf("خالد بن الوليد", "طارق بن زياد", "صلاح الدين الأيوبي"),
            "فتح الصحابي عمرو بن العاص مصر عام 20 هـ وأسس مدينة الفسطاط وبنى بها جامعه الشهير.",
            DifficultyLevel.MEDIUM, 8, 12, "islamic_history"
        ),
        HistoryItem(
            "ما هي السفينة الأسطورية التي نجا بها نبي الله نوح والحيوانات من الطوفان العظيم؟",
            "سفينة نوح عليه السلام",
            listOf("سفينة السندباد", "تيتانيك", "سفينة الإسكندر"),
            "أوحى الله لنبيه نوح عليه السلام بصنع الفلك ليحمل المؤمنين وزوجين من كل كائن حي.",
            DifficultyLevel.EASY, 6, 10, "ancient"
        ),
        HistoryItem(
            "من هو البطل المسلم الذي حرر مدينة القدس الشريف من الصليبيين بعد معركة حطين؟",
            "صلاح الدين الأيوبي",
            listOf("سيف الدين قطز", "السلطان بيبرس", "نور الدين زنكي"),
            "انتصر القائد صلاح الدين الأيوبي في معركة حطين عام 1187م وفتح بيت المقدس بالعدل والسماحة.",
            DifficultyLevel.MEDIUM, 9, 13, "islamic_history"
        ),

        // Intermediate (11-13)
        HistoryItem(
            "في أي معركة حاسمة هزم المسلمون بقيادة سيف الدين قطز والظاهر بيبرس جيوش التتار عام 1260م؟",
            "معركة عين جالوت",
            listOf("معركة اليرموك", "معركة القادسية", "معركة بلاط الشهداء"),
            "وقعت معركة عين جالوت في فلسطين عام 1260م وأوقفت المد المغولي وحمت العالم الإسلامي.",
            DifficultyLevel.MEDIUM, 11, 15, "islamic_history"
        ),
        HistoryItem(
            "من هو أول الخلفاء الأمويين ومؤسس الدولة الأموية وعاصمتها دمشق؟",
            "معاوية بن أبي سفيان رضي الله عنه",
            listOf("عبد الملك بن مروان", "عمر بن عبد العزيز", "الوليد بن عبد الملك"),
            "أسس معاوية بن أبي سفيان الدولة الأموية عام 41 هـ وجعل دمشق حاضرة الخلافة.",
            DifficultyLevel.MEDIUM, 11, 15, "islamic_history"
        ),
        HistoryItem(
            "من هو الخليفة العباسي الشهير الذي ازدهرت في عهده العلوم وبيت الحكمة وذاع صيته في الشرق والغرب؟",
            "هارون الرشيد",
            listOf("أبو العباس السفاح", "أبو جعفر المنصور", "المعتصم بالله"),
            "اتسم عصر هارون الرشيد (القرن الثاني الهجري) بالازدهار العلمي والتجاري والنهضة الحضارية.",
            DifficultyLevel.EASY, 10, 14, "islamic_history"
        ),
        HistoryItem(
            "ما اسم الحضارة القديمة التي نشأت بين نهري دجلة والفرات في العراق وابتكرت الكتابة المسمارية؟",
            "حضارة بلاد الرافدين (السومرية والبابلية)",
            listOf("الحضارة الإغريقية", "الحضارة الفينيقية", "حضارة المايا"),
            "بلاد الرافدين مهد الكتابة والشرائع الأولى كشريعة حمورابي والعجائب كحدائق بابل المعلقة.",
            DifficultyLevel.MEDIUM, 11, 15, "ancient"
        ),

        // Advanced & Genius (14+)
        HistoryItem(
            "في أي عام ميلادي سقطت غرناطة، آخر ممالك المسلمين في الأندلس؟",
            "1492 ميلادية",
            listOf("1453 ميلادية", "1258 ميلادية", "1516 ميلادية"),
            "سقطت مملكة غرناطة الأندلسية عام 1492م لتنتهي بها حقبة الوجود الإسلامي السياسي في شبه جزيرة أيبيريا.",
            DifficultyLevel.HARD, 14, 120, "islamic_history"
        ),
        HistoryItem(
            "من هو العالم والمؤرخ التونسي الملقب بمؤسس علم الاجتماع وفلسفة التاريخ وصاحب (المقدمة)؟",
            "عبد الرحمن بن خلدون",
            listOf("ابن بطوطة", "الإدريسي", "أبو الريحان البيروني"),
            "وضع العلامة ابن خلدون في مقدمته الشهيرة القوانين الموضوعية لنهضة الدول وسقوطها وعلم العمران البشري.",
            DifficultyLevel.HARD, 13, 120, "scholars"
        ),
        HistoryItem(
            "في أي عام سقطت العاصمة العباسية بغداد على يد المغول بقيادة هولاكو؟",
            "656 هجرية (1258م)",
            listOf("583 هجرية", "700 هجرية", "492 هجرية"),
            "دمر هولاكو حاضرة الخلافة العباسية بغداد ومكتبتها العريقة سنة 656 هـ (1258م).",
            DifficultyLevel.HARD, 14, 120, "islamic_history"
        ),
        HistoryItem(
            "من هو الطبيب والجراح الأندلسي الذي لقب بـ (أبو الجراحة الحديثة) وابتكر خيوط الجراحة وأدواتها في كتابه (التصريف)؟",
            "أبو القاسم الزهراوي",
            listOf("ابن زهر", "ابن النفيس", "ابن طفيل"),
            "الزهراوي أعظم جراحي العصور الوسطى، ابتكر أكثر من 200 أداة جراحية واستخدم أوتار العزف لخياطة الأمعاء.",
            DifficultyLevel.GENIUS, 15, 120, "scholars"
        ),
        HistoryItem(
            "في أي عام اندلعت الحرب العالمية الأولى رسمياً؟",
            "عام 1914م",
            listOf("عام 1939م", "عام 1918م", "عام 1905م"),
            "اندلعت الحرب العالمية الأولى عام 1914م بعد اغتيال ولي عهد النمسا واستمرت حتى عام 1918م.",
            DifficultyLevel.HARD, 13, 120, "modern_history"
        ),
        HistoryItem(
            "ما هي الحضارة القديمة التي شيدت (مدينة البتراء) الوردية المنحوتة في الصخر بجنوب الأردن؟",
            "حضارة الأنباط العرب",
            listOf("الحضارة الرومانية فقط", "الحضارة البابلية", "الحضارة الفارسية"),
            "نحت الأنباط عاصمتهم البتراء في صخور وادي موسى الوردية لتكون محطة تجارية عظمى لقوافل البخور.",
            DifficultyLevel.HARD, 13, 120, "ancient"
        )
    )

    val questions: List<Question> by lazy {
        historyPool.mapIndexed { index, item ->
            val options = (item.distractors + item.correct).shuffled()
            Question(
                id = "hist_${index + 1}",
                questionText = item.question,
                options = options,
                correctIndex = options.indexOf(item.correct),
                explanation = item.explanation,
                category = QuizCategory.HISTORY,
                difficulty = item.diff,
                minAge = item.minAge,
                maxAge = item.maxAge,
                subCategory = item.subCategory,
                source = "fixed"
            ).shuffledOptions()
        }
    }

    fun generateDynamicHistoryQuestion(diff: DifficultyLevel, userAge: Int): Question {
        val pool = historyPool.filter {
            userAge in it.minAge..it.maxAge || (userAge >= 18 && it.minAge <= userAge)
        }.ifEmpty { historyPool }

        val picked = pool.random()
        val options = (picked.distractors.shuffled().take(3) + picked.correct).shuffled()

        return Question(
            id = "gen_hist_${UUID.randomUUID()}",
            questionText = picked.question,
            options = options,
            correctIndex = options.indexOf(picked.correct),
            explanation = picked.explanation,
            category = QuizCategory.HISTORY,
            difficulty = diff,
            minAge = picked.minAge,
            maxAge = picked.maxAge,
            subCategory = picked.subCategory,
            source = "generated"
        ).shuffledOptions()
    }
}
