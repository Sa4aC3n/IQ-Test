package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.util.UUID
import kotlin.random.Random

object IntelligenceGenerator {

    private val arabicNames = listOf(
        "أحمد", "محمد", "عمر", "خالد", "يوسف", "علي", "سارة", "نور", "فاطمة", "مريم",
        "سلمان", "زيد", "طارق", "حمزة", "ليلى", "هدى", "ياسين", "عبدالله", "إبراهيم", "حسام"
    )

    fun generate(userAge: Int, difficulty: DifficultyLevel): Question {
        val types = when {
            userAge <= 7 -> listOf("simple_sequence", "simple_equation", "odd_one_simple", "simple_logic")
            userAge in 8..10 -> listOf("sequence", "missing_number", "logic_compare", "odd_one_out", "classification")
            userAge in 11..13 -> listOf("sequence", "equation", "logic_compare", "odd_number_logic", "transitive_logic")
            else -> listOf("complex_sequence", "multi_step_equation", "complex_logic", "spatial_logic", "algebraic_puzzle")
        }

        val chosenType = types.random()
        val question = when (chosenType) {
            "simple_sequence" -> generateSimpleSequence(userAge, difficulty)
            "sequence" -> generateSequence(userAge, difficulty)
            "complex_sequence" -> generateComplexSequence(userAge, difficulty)
            "simple_equation" -> generateSimpleMissingNumber(userAge, difficulty)
            "missing_number", "equation" -> generateMissingNumber(userAge, difficulty)
            "multi_step_equation" -> generateMultiStepEquation(userAge, difficulty)
            "odd_one_simple", "odd_one_out" -> generateOddOneOut(userAge, difficulty)
            "odd_number_logic" -> generateNumericOddOneOut(userAge, difficulty)
            "simple_logic", "logic_compare", "transitive_logic" -> generateLogicComparison(userAge, difficulty)
            "complex_logic" -> generateComplexDeduction(userAge, difficulty)
            "spatial_logic", "algebraic_puzzle" -> generateAlgebraicPuzzle(userAge, difficulty)
            else -> generateSequence(userAge, difficulty)
        }

        return question.shuffledOptions()
    }

    private fun generateSimpleSequence(age: Int, diff: DifficultyLevel): Question {
        val step = listOf(1, 2, 3, 5, 10).random()
        val start = Random.nextInt(1, 10)
        val seq = (0..4).map { start + it * step }
        val target = seq.last()
        val visible = seq.take(4).joinToString(" ، ")

        val wrong1 = target + step
        val wrong2 = target - 1
        val wrong3 = target + step * 2

        val options = listOf(target.toString(), wrong1.toString(), wrong2.toString(), wrong3.toString()).distinct()
        val finalOptions = ensureFourOptions(options, target)

        return Question(
            id = "gen_int_seq_${UUID.randomUUID()}",
            questionText = "ما هو العدد التالي في هذا النمط؟\n$visible ، ؟",
            options = finalOptions,
            correctIndex = finalOptions.indexOf(target.toString()),
            explanation = "النمط يزداد بمقدار ($step) في كل خطوة، إذن $visible + $step = $target.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 5,
            maxAge = 8,
            subCategory = "sequence",
            source = "generated"
        )
    }

    private fun generateSequence(age: Int, diff: DifficultyLevel): Question {
        val patternType = Random.nextInt(1, 6)
        var seq = mutableListOf<Int>()
        var explanation = ""
        var step = 1

        when (patternType) {
            1 -> { // Arithmetic addition / subtraction
                step = listOf(3, 4, 6, 7, 8, 9, 12, 15).random()
                val isAddition = Random.nextBoolean()
                val start = if (isAddition) Random.nextInt(2, 20) else Random.nextInt(50, 100)
                seq = (0..4).map { if (isAddition) start + it * step else start - it * step }.toMutableList()
                val opName = if (isAddition) "إضافة $step" else "طرح $step"
                explanation = "النمط يعتمد على $opName في كل خطوة."
            }
            2 -> { // Multiplication by 2 or 3
                val multiplier = listOf(2, 3).random()
                val start = Random.nextInt(1, 5)
                var curr = start
                seq.add(curr)
                for (i in 1..4) {
                    curr *= multiplier
                    seq.add(curr)
                }
                explanation = "النمط يعتمد على ضرب كل عدد في ($multiplier) للحصول على العدد التالي."
            }
            3 -> { // Alternating steps (+a, +b, +a, +b)
                val step1 = Random.nextInt(2, 6)
                val step2 = Random.nextInt(3, 8)
                val start = Random.nextInt(1, 15)
                var curr = start
                seq.add(curr)
                for (i in 1..4) {
                    curr += if (i % 2 == 1) step1 else step2
                    seq.add(curr)
                }
                val nextStep = if (5 % 2 == 1) step1 else step2
                explanation = "النمط يتناوب بين إضافة (+$step1) ثم (+$step2)."
            }
            4 -> { // Triangular / increasing step (+1, +2, +3, +4...)
                val start = Random.nextInt(1, 10)
                var curr = start
                seq.add(curr)
                for (i in 1..4) {
                    curr += i
                    seq.add(curr)
                }
                explanation = "النمط يزداد بمقدار تصاعدي (+1 ثم +2 ثم +3 ثم +4...)."
            }
            else -> { // Fibonacci-style addition of previous two
                val a = Random.nextInt(1, 5)
                val b = Random.nextInt(2, 6)
                seq = mutableListOf(a, b, a + b, a + 2 * b, 2 * a + 3 * b)
                explanation = "كل عدد في النمط يساوي مجموع العددين السابقين له."
            }
        }

        val target = seq.last()
        val visible = seq.take(seq.size - 1).joinToString(" ، ")
        val distractors = generateDistractors(target)
        val finalOptions = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_int_seq_${UUID.randomUUID()}",
            questionText = "اكتشف النمط وأكمل الرقم الناقص:\n$visible ، ؟",
            options = finalOptions,
            correctIndex = finalOptions.indexOf(target.toString()),
            explanation = "$explanation\nإذن العدد التالي هو $target.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 8,
            maxAge = 14,
            subCategory = "sequence",
            source = "generated"
        )
    }

    private fun generateComplexSequence(age: Int, diff: DifficultyLevel): Question {
        val type = Random.nextInt(1, 4)
        var seq = mutableListOf<Int>()
        var explanation = ""

        when (type) {
            1 -> { // Squares or Cubes with offset
                val offset = listOf(-1, 0, 1, 2).random()
                val isSquare = Random.nextBoolean()
                val start = Random.nextInt(1, 4)
                seq = (start until start + 5).map { x ->
                    if (isSquare) x * x + offset else x * x * x + offset
                }.toMutableList()
                val kind = if (isSquare) "مربعات الأعداد" else "مكعبات الأعداد"
                explanation = "النمط مبني على $kind ${if (offset != 0) "مع إضافة/طرح ($offset)" else ""}."
            }
            2 -> { // Two interleaved sequences
                val start1 = Random.nextInt(2, 10)
                val step1 = Random.nextInt(2, 5)
                val start2 = Random.nextInt(20, 50)
                val step2 = Random.nextInt(3, 7)
                // seq: A1, B1, A2, B2, A3, B3, A4 (target: B4 or A4)
                seq = mutableListOf(
                    start1, start2,
                    start1 + step1, start2 - step2,
                    start1 + 2 * step1, start2 - 2 * step2,
                    start1 + 3 * step1
                )
                explanation = "سلسلتان متداخلتان: الأولى تزداد بمقدار ($step1) والأخرى تنقص بمقدار ($step2)."
            }
            else -> { // Multiply and adjust: x -> x * 2 + 1
                val factor = listOf(2, 3).random()
                val delta = listOf(-2, -1, 1, 2, 3).random()
                var curr = Random.nextInt(2, 6)
                seq.add(curr)
                for (i in 1..4) {
                    curr = curr * factor + delta
                    seq.add(curr)
                }
                val sign = if (delta >= 0) "+$delta" else "$delta"
                explanation = "النمط يعتمد على ضرب كل حد في ($factor) ثم ($sign)."
            }
        }

        val target = seq.last()
        val visible = seq.take(seq.size - 1).joinToString(" ، ")
        val distractors = generateDistractors(target)
        val finalOptions = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_int_cseq_${UUID.randomUUID()}",
            questionText = "تحدي العباقرة: ما هو العدد التالي في المتتالية؟\n$visible ، ؟",
            options = finalOptions,
            correctIndex = finalOptions.indexOf(target.toString()),
            explanation = "$explanation\nإذن العدد الصحيح هو $target.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 14,
            maxAge = 120,
            subCategory = "sequence",
            source = "generated"
        )
    }

    private fun generateSimpleMissingNumber(age: Int, diff: DifficultyLevel): Question {
        val a = Random.nextInt(3, 15)
        val b = Random.nextInt(2, 12)
        val sum = a + b
        val isFirst = Random.nextBoolean()

        val expr = if (isFirst) "? + $b = $sum" else "$a + ? = $sum"
        val target = if (isFirst) a else b

        val distractors = generateDistractors(target)
        val options = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_int_sme_${UUID.randomUUID()}",
            questionText = "ما هو العدد الذي يحل مكان علامة الاستفهام (؟)؟\n$expr",
            options = options,
            correctIndex = options.indexOf(target.toString()),
            explanation = "لإيجاد المجهول: $sum - ${if (isFirst) b else a} = $target.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 5,
            maxAge = 8,
            subCategory = "missing_number",
            source = "generated"
        )
    }

    private fun generateMissingNumber(age: Int, diff: DifficultyLevel): Question {
        val op = listOf("add", "sub", "mul", "div").random()
        var expr = ""
        var target = 0
        var explanation = ""

        when (op) {
            "add" -> {
                val a = Random.nextInt(15, 60)
                val b = Random.nextInt(12, 50)
                val total = a + b
                val hideA = Random.nextBoolean()
                target = if (hideA) a else b
                expr = if (hideA) "? + $b = $total" else "$a + ? = $total"
                explanation = "$total - ${if (hideA) b else a} = $target."
            }
            "sub" -> {
                val total = Random.nextInt(30, 90)
                val sub = Random.nextInt(10, 25)
                val result = total - sub
                val hideTotal = Random.nextBoolean()
                if (hideTotal) {
                    target = total
                    expr = "? - $sub = $result"
                    explanation = "$result + $sub = $target."
                } else {
                    target = sub
                    expr = "$total - ? = $result"
                    explanation = "$total - $result = $target."
                }
            }
            "mul" -> {
                val a = Random.nextInt(4, 12)
                val b = Random.nextInt(4, 12)
                val prod = a * b
                val hideA = Random.nextBoolean()
                target = if (hideA) a else b
                expr = if (hideA) "? × $b = $prod" else "$a × ? = $prod"
                explanation = "$prod ÷ ${if (hideA) b else a} = $target."
            }
            else -> {
                val div = Random.nextInt(3, 9)
                val res = Random.nextInt(4, 12)
                val total = div * res
                val hideTotal = Random.nextBoolean()
                if (hideTotal) {
                    target = total
                    expr = "? ÷ $div = $res"
                    explanation = "$res × $div = $target."
                } else {
                    target = div
                    expr = "$total ÷ ? = $res"
                    explanation = "$total ÷ $res = $target."
                }
            }
        }

        val distractors = generateDistractors(target)
        val options = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_int_me_${UUID.randomUUID()}",
            questionText = "ما هو العدد المناسب مكان علامة الاستفهام؟\n$expr",
            options = options,
            correctIndex = options.indexOf(target.toString()),
            explanation = "الحل الصحيح: $explanation",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 8,
            maxAge = 14,
            subCategory = "missing_number",
            source = "generated"
        )
    }

    private fun generateMultiStepEquation(age: Int, diff: DifficultyLevel): Question {
        val a = Random.nextInt(2, 6)
        val x = Random.nextInt(3, 12)
        val b = Random.nextInt(2, 15)
        val isAdd = Random.nextBoolean()
        val result = if (isAdd) a * x + b else a * x - b

        val opStr = if (isAdd) "+" else "-"
        val expr = "$a × ? $opStr $b = $result"

        val distractors = generateDistractors(x)
        val options = (distractors + x.toString()).shuffled()

        return Question(
            id = "gen_int_mstep_${UUID.randomUUID()}",
            questionText = "حل المعادلة الذهنية التالية لمعرفة قيمة (؟):\n$expr",
            options = options,
            correctIndex = options.indexOf(x.toString()),
            explanation = "خطوات الحل:\n1) $a × ؟ = $result ${if (isAdd) "- $b" else "+ $b"} = ${a * x}\n2) ؟ = ${a * x} ÷ $a = $x.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 12,
            maxAge = 120,
            subCategory = "missing_number",
            source = "generated"
        )
    }

    private fun generateLogicComparison(age: Int, diff: DifficultyLevel): Question {
        val shuffledNames = arabicNames.shuffled()
        val p1 = shuffledNames[0]
        val p2 = shuffledNames[1]
        val p3 = shuffledNames[2]

        val attributes = listOf(
            Triple("أطول من", "أقصر من", "الأطول"),
            Triple("أسرع من", "أبطأ من", "الأسرع"),
            Triple("أكبر سناً من", "أصغر سناً من", "الأكبر سناً"),
            Triple("أثقل من", "أخف من", "الأثقل")
        ).random()

        val posAdj = attributes.first
        val negAdj = attributes.second
        val superlative = attributes.third

        // P1 > P2, P2 > P3  =>  P1 is greatest, P3 is least
        val asksForMax = Random.nextBoolean()
        val questionText = if (asksForMax) {
            "إذا كان $p1 $posAdj $p2، وكان $p2 $posAdj $p3 .. فمن هو $superlative؟"
        } else {
            val minSup = when (superlative) {
                "الأطول" -> "الأقصر"
                "الأسرع" -> "الأبطأ"
                "الأكبر سناً" -> "الأصغر سناً"
                else -> "الأخف"
            }
            "إذا كان $p1 $posAdj $p2، وكان $p2 $posAdj $p3 .. فمن هو $minSup؟"
        }

        val target = if (asksForMax) p1 else p3
        val p4 = shuffledNames[3]
        val options = listOf(p1, p2, p3, p4).shuffled()

        return Question(
            id = "gen_int_log_${UUID.randomUUID()}",
            questionText = questionText,
            options = options,
            correctIndex = options.indexOf(target),
            explanation = "بالترتيب: $p1 ثم $p2 ثم $p3، وبذلك يكون $target هو الإجابة الصحيحة.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 8,
            maxAge = 14,
            subCategory = "logic",
            source = "generated"
        )
    }

    private fun generateComplexDeduction(age: Int, diff: DifficultyLevel): Question {
        val names = arabicNames.shuffled()
        val a = names[0]
        val b = names[1]
        val c = names[2]
        val d = names[3]

        // A is older than B, C is younger than B, D is older than A. Who is oldest?
        val prompt = "في سباق جري:\n• وصل $a قبل $b\n• وصل $c بعد $b\n• وصل $d قبل $a\nمن هو الفائز بالمركز الأول؟"
        val target = d
        val options = listOf(a, b, c, d).shuffled()

        return Question(
            id = "gen_int_cld_${UUID.randomUUID()}",
            questionText = prompt,
            options = options,
            correctIndex = options.indexOf(target),
            explanation = "الترتيب من الأول إلى الأخير:\n1) $d\n2) $a\n3) $b\n4) $c\nإذن الفائز هو $target.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 12,
            maxAge = 120,
            subCategory = "logic",
            source = "generated"
        )
    }

    private fun generateOddOneOut(age: Int, diff: DifficultyLevel): Question {
        val categories = listOf(
            Quad("تفاحة", "موزة", "برتقالة", "طماطم", "طماطم تصنف علمياً ضمن الخضراوات الطهوية/الثمار، بينما البقية فواكه شائعة"),
            Quad("أسد", "نمر", "فهد", "غزال", "الغزال حيوان عاشب وأليف بينما البقية مفترسات"),
            Quad("نسر", "صقر", "غراب", "نعامة", "النعامة طائر لا يستطيع الطيران بينما البقية تطير"),
            Quad("الرياض", "القاهرة", "بغداد", "دبي", "دبي ليست عاصمة دولة (عاصمة الإمارات هي أبوظبي) بينما البقية عواصم"),
            Quad("سيارة", "حافلة", "شاحنة", "طائرة", "الطائرة وسيلة نقل جوية بينما البقية وسائل برية"),
            Quad("مربع", "مستطيل", "معين", "دائرة", "الدائرة شكل منحني ليس له أضلاع مستقيمة بينما البقية أشكال رباعية"),
            Quad("الحديد", "النحاس", "الألمنيوم", "الخشب", "الخشب مادة عازلة غير معدنية بينما البقية معادن موصلة"),
            Quad("عطارد", "الزهرة", "المريخ", "القمر", "القمر تابع وليس كوكباً بينما البقية كواكب"),
            Quad("مصر", "الجزائر", "المغرب", "فرنسا", "فرنسا دولة أوروبية بينما البقية دول عربية إفريقية"),
            Quad("السبت", "الأحد", "الثلاثاء", "رمضان", "رمضان شهر هجري بينما البقية أيام الأسبوع")
        )

        val item = categories.random()
        val options = listOf(item.a, item.b, item.c, item.targetOdd).shuffled()

        return Question(
            id = "gen_int_odd_${UUID.randomUUID()}",
            questionText = "أي من الكلمات التالية تعتبر الكلمة المختلفة (الشاذة)؟",
            options = options,
            correctIndex = options.indexOf(item.targetOdd),
            explanation = "${item.targetOdd} هي المختلفة لأن: ${item.reason}.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 6,
            maxAge = 14,
            subCategory = "odd_one_out",
            source = "generated"
        )
    }

    private fun generateNumericOddOneOut(age: Int, diff: DifficultyLevel): Question {
        val type = Random.nextInt(1, 4)
        var options: List<String>
        var correct: String
        var explanation: String

        when (type) {
            1 -> { // 3 even, 1 odd
                val evens = (2..30 step 2).shuffled().take(3)
                val odd = Random.nextInt(3, 20) * 2 + 1
                correct = odd.toString()
                options = (evens.map { it.toString() } + correct).shuffled()
                explanation = "$correct هو العدد الفردي الوحيد، بينما بقية الأعداد زوجية."
            }
            2 -> { // 3 multiples of 5, 1 not
                val mults = listOf(15, 25, 35, 45, 55, 65, 75).shuffled().take(3)
                val nonMult = listOf(14, 23, 34, 48, 52).random()
                correct = nonMult.toString()
                options = (mults.map { it.toString() } + correct).shuffled()
                explanation = "$correct لا يقبل القسمة على 5، بينما بقية الأعداد مضاعفات للعدد 5."
            }
            else -> { // 3 perfect squares, 1 not
                val squares = listOf(4, 9, 16, 25, 36, 49, 64, 81).shuffled().take(3)
                val nonSquare = listOf(15, 20, 28, 35, 50, 70).random()
                correct = nonSquare.toString()
                options = (squares.map { it.toString() } + correct).shuffled()
                explanation = "$correct ليس مربعاً كاملاً لأي عدد صحيح، بينما بقية الأعداد مربعات كاملة."
            }
        }

        return Question(
            id = "gen_int_nodd_${UUID.randomUUID()}",
            questionText = "أي من الأعداد التالية يعتبر العدد المختلف عن باقي المجموعة؟",
            options = options,
            correctIndex = options.indexOf(correct),
            explanation = explanation,
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 10,
            maxAge = 120,
            subCategory = "odd_one_out",
            source = "generated"
        )
    }

    private fun generateAlgebraicPuzzle(age: Int, diff: DifficultyLevel): Question {
        // Shapes puzzle:
        // 🍎 + 🍎 = 10  => 🍎 = 5
        // 🍎 + 🍌 = 9   => 🍌 = 4
        // 🍌 × 🍇 = 12  => 🍇 = 3
        // 🍎 + 🍌 × 🍇 = ? => 5 + 4 * 3 = 17 (order of operations!)
        val aVal = Random.nextInt(2, 8)
        val bVal = Random.nextInt(2, 6)
        val cVal = Random.nextInt(2, 5)

        val line1 = "⭐ + ⭐ = ${aVal * 2}"
        val line2 = "⭐ + 🌙 = ${aVal + bVal}"
        val line3 = "🌙 + ☀️ = ${bVal + cVal}"
        val target = aVal + bVal * cVal

        val questionText = "أوجد الناتج النهائي وفق المعادلات التالية:\n• $line1\n• $line2\n• $line3\nما ناتج: ⭐ + (🌙 × ☀️) ؟"
        val distractors = generateDistractors(target)
        val options = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_int_alg_${UUID.randomUUID()}",
            questionText = questionText,
            options = options,
            correctIndex = options.indexOf(target.toString()),
            explanation = "1) ⭐ = $aVal\n2) 🌙 = $bVal\n3) ☀️ = $cVal\nمع مراعاة أولوية الضرب قبل الجمع: $aVal + ($bVal × $cVal) = $aVal + ${bVal * cVal} = $target.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = diff,
            minAge = 12,
            maxAge = 120,
            subCategory = "logic",
            source = "generated"
        )
    }

    private fun generateDistractors(correct: Int): List<String> {
        val result = mutableSetOf<String>()
        val offsets = listOf(1, -1, 2, -2, 5, -5, 10, -10, 3, -3)
        for (offset in offsets.shuffled()) {
            val candidate = correct + offset
            if (candidate >= 0 && candidate != correct) {
                result.add(candidate.toString())
            }
            if (result.size >= 3) break
        }
        while (result.size < 3) {
            val candidate = correct + Random.nextInt(1, 20)
            if (candidate != correct) {
                result.add(candidate.toString())
            }
        }
        return result.toList().take(3)
    }

    private fun ensureFourOptions(options: List<String>, correct: Int): List<String> {
        val list = options.toMutableList()
        while (list.size < 4) {
            val dummy = (correct + Random.nextInt(1, 15)).toString()
            if (!list.contains(dummy)) list.add(dummy)
        }
        return list.take(4).shuffled()
    }

    private data class Quad(val a: String, val b: String, val c: String, val targetOdd: String, val reason: String)
}
