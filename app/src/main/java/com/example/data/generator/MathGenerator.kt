package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.util.UUID
import kotlin.random.Random

object MathGenerator {

    fun generate(userAge: Int, difficulty: DifficultyLevel): Question {
        val q = when {
            userAge <= 7 -> generateJuniorMath(difficulty)
            userAge in 8..10 -> generateYoungMath(difficulty)
            userAge in 11..13 -> generateIntermediateMath(difficulty)
            userAge in 14..17 -> generateAdvancedMath(difficulty)
            else -> generateGeniusMath(difficulty)
        }
        return q.shuffledOptions()
    }

    private fun generateJuniorMath(diff: DifficultyLevel): Question {
        val isAdd = Random.nextBoolean()
        val a = Random.nextInt(1, 10)
        val b = Random.nextInt(1, 10)
        val target = if (isAdd) a + b else (a + b) - a
        val qText = if (isAdd) "ما ناتج جمع: $a + $b ؟" else "ما ناتج طرح: ${a + b} - $a ؟"
        val explanation = if (isAdd) "$a + $b = $target" else "${a + b} - $a = $target"

        val distractors = generateDistractors(target)
        val options = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_math_jun_${UUID.randomUUID()}",
            questionText = qText,
            options = options,
            correctIndex = options.indexOf(target.toString()),
            explanation = explanation,
            category = QuizCategory.MATH,
            difficulty = diff,
            minAge = 5,
            maxAge = 8,
            subCategory = "arithmetic",
            source = "generated"
        )
    }

    private fun generateYoungMath(diff: DifficultyLevel): Question {
        val opType = Random.nextInt(1, 5)
        var qText = ""
        var target = 0
        var explanation = ""

        when (opType) {
            1 -> { // Multiplication Table
                val a = Random.nextInt(3, 10)
                val b = Random.nextInt(3, 10)
                target = a * b
                qText = "ما حاصل ضرب: $a × $b ؟"
                explanation = "حاصل ضرب $a في $b يساوي $target."
            }
            2 -> { // Division
                val b = Random.nextInt(2, 9)
                val res = Random.nextInt(3, 10)
                val a = b * res
                target = res
                qText = "ما ناتج قسمة: $a ÷ $b ؟"
                explanation = "$a ÷ $b = $target لأن $target × $b = $a."
            }
            3 -> { // Addition with carry
                val a = Random.nextInt(25, 80)
                val b = Random.nextInt(15, 60)
                target = a + b
                qText = "احسب الناتج الذهني: $a + $b = ؟"
                explanation = "$a + $b = $target."
            }
            else -> { // Word problem (Money / items)
                val price = Random.nextInt(3, 8)
                val count = Random.nextInt(3, 6)
                val cash = price * count + Random.nextInt(5, 20)
                val change = cash - (price * count)
                target = change
                qText = "مع خالد $cash ريالاً، اشترى $count دفاتر بسعر $price ريالات للدفتر الواحد. كم ريالاً يتبقى معه؟"
                explanation = "ثمن الدفاتر = $count × $price = ${price * count} ريال.\nالباقي = $cash - ${price * count} = $target ريال."
            }
        }

        val distractors = generateDistractors(target)
        val options = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_math_yng_${UUID.randomUUID()}",
            questionText = qText,
            options = options,
            correctIndex = options.indexOf(target.toString()),
            explanation = explanation,
            category = QuizCategory.MATH,
            difficulty = diff,
            minAge = 8,
            maxAge = 11,
            subCategory = "arithmetic",
            source = "generated"
        )
    }

    private fun generateIntermediateMath(diff: DifficultyLevel): Question {
        val op = Random.nextInt(1, 5)
        var qText = ""
        var target = 0
        var explanation = ""

        when (op) {
            1 -> { // Percentages
                val base = listOf(50, 100, 150, 200, 300, 400, 500).random()
                val percent = listOf(10, 20, 25, 50, 15).random()
                target = (base * percent) / 100
                qText = "ما هي قيمة $percent% من العدد $base ؟"
                explanation = "($percent ÷ 100) × $base = $target."
            }
            2 -> { // Geometry (Area / Perimeter)
                val isArea = Random.nextBoolean()
                val width = Random.nextInt(4, 12)
                val length = Random.nextInt(width + 1, width + 8)
                if (isArea) {
                    target = width * length
                    qText = "مستطيل طوله $length سم وعرضه $width سم، ما هي مساحته؟"
                    explanation = "مساحة المستطيل = الطول × العرض = $length × $width = $target سم²."
                } else {
                    target = 2 * (width + length)
                    qText = "مستطيل طوله $length سم وعرضه $width سم، ما هو محيطه؟"
                    explanation = "محيط المستطيل = 2 × (الطول + العرض) = 2 × ($length + $width) = $target سم."
                }
            }
            3 -> { // Average of 3 numbers
                val avg = Random.nextInt(15, 45)
                val d1 = Random.nextInt(2, 8)
                val d2 = Random.nextInt(2, 8)
                val n1 = avg - d1
                val n2 = avg + d2
                val n3 = 3 * avg - n1 - n2
                target = avg
                qText = "ما هو المتوسط الحسابي (المعدل) للأعداد التالية: $n1 ، $n2 ، $n3 ؟"
                explanation = "المتوسط = مجموع الأعداد ÷ عددها = ($n1 + $n2 + $n3) ÷ 3 = ${3 * avg} ÷ 3 = $target."
            }
            else -> { // Mixed Operations (Order of operations)
                val a = Random.nextInt(5, 20)
                val b = Random.nextInt(3, 8)
                val c = Random.nextInt(2, 6)
                target = a + b * c
                qText = "ما هو ناتج العملية الحسابية: $a + $b × $c ؟"
                explanation = "وفق أولويات العمليات، نبدأ بالضرب أولاً: $b × $c = ${b * c}، ثم الجمع: $a + ${b * c} = $target."
            }
        }

        val distractors = generateDistractors(target)
        val options = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_math_int_${UUID.randomUUID()}",
            questionText = qText,
            options = options,
            correctIndex = options.indexOf(target.toString()),
            explanation = explanation,
            category = QuizCategory.MATH,
            difficulty = diff,
            minAge = 11,
            maxAge = 14,
            subCategory = "algebra_geometry",
            source = "generated"
        )
    }

    private fun generateAdvancedMath(diff: DifficultyLevel): Question {
        val op = Random.nextInt(1, 5)
        var qText = ""
        var target = 0
        var explanation = ""

        when (op) {
            1 -> { // Linear Equation: ax + b = c
                val a = Random.nextInt(2, 7)
                val x = Random.nextInt(3, 12)
                val b = Random.nextInt(5, 25)
                val isPlus = Random.nextBoolean()
                val c = if (isPlus) a * x + b else a * x - b
                target = x
                val opStr = if (isPlus) "+" else "-"
                qText = "أوجد قيمة المجهول س في المعادلة: $a س $opStr $b = $c"
                explanation = "1) $a س = $c ${if (isPlus) "- $b" else "+ $b"} = ${a * x}\n2) س = ${a * x} ÷ $a = $target."
            }
            2 -> { // Speed, Distance, Time
                val speed = listOf(60, 80, 90, 100, 120).random()
                val hours = listOf(2, 3, 4, 5).random()
                val dist = speed * hours
                target = dist
                qText = "تسير سيارة بسرعة ثابتة مقدارها $speed كم/ساعة. ما هي المسافة التي تقطعها في زمن قدره $hours ساعات؟"
                explanation = "المسافة = السرعة × الزمن = $speed × $hours = $target كم."
            }
            3 -> { // Pythagorean Theorem Triplet
                val triplets = listOf(
                    Triple(3, 4, 5),
                    Triple(6, 8, 10),
                    Triple(5, 12, 13),
                    Triple(9, 12, 15)
                ).random()
                target = triplets.third
                qText = "مثلث قائم الزاوية طولا ضلعي القائمة فيه هما ${triplets.first} سم و ${triplets.second} سم. ما هو طول الوتر؟"
                explanation = "حسب نظرية فيثاغورس:\nالوتر² = ${triplets.first}² + ${triplets.second}² = ${triplets.first * triplets.first} + ${triplets.second * triplets.second} = ${target * target}\nإذن الوتر = $target سم."
            }
            else -> { // Prime factorization / GCD
                val a = listOf(12, 18, 24, 30, 36).random()
                val b = listOf(8, 16, 20, 28, 40).random()
                fun gcd(x: Int, y: Int): Int = if (y == 0) x else gcd(y, x % y)
                target = gcd(a, b)
                qText = "ما هو القاسم المشترك الأكبر (ق.م.أ) للعددين $a و $b ؟"
                explanation = "القاسم المشترك الأكبر للعددين $a و $b هو $target."
            }
        }

        val distractors = generateDistractors(target)
        val options = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_math_adv_${UUID.randomUUID()}",
            questionText = qText,
            options = options,
            correctIndex = options.indexOf(target.toString()),
            explanation = explanation,
            category = QuizCategory.MATH,
            difficulty = diff,
            minAge = 14,
            maxAge = 18,
            subCategory = "advanced_math",
            source = "generated"
        )
    }

    private fun generateGeniusMath(diff: DifficultyLevel): Question {
        val op = Random.nextInt(1, 4)
        var qText = ""
        var target = 0
        var explanation = ""

        when (op) {
            1 -> { // System: x + y = S, x - y = D
                val x = Random.nextInt(15, 50)
                val y = Random.nextInt(5, x - 2)
                val sum = x + y
                val diffVal = x - y
                target = x
                qText = "عددان مجموعهما $sum والفرق بينهما $diffVal. ما هو العدد الأكبر؟"
                explanation = "بجمع المعادلتين: 2س = $sum + $diffVal = ${sum + diffVal}، إذن س = ${sum + diffVal} ÷ 2 = $target."
            }
            2 -> { // Percentage of percentage / Discount
                val originalPrice = listOf(200, 300, 400, 500, 600).random()
                val discountPercent = listOf(20, 25, 30, 40).random()
                val finalPrice = originalPrice - (originalPrice * discountPercent) / 100
                target = finalPrice
                qText = "سلعة سعرها الأصلي $originalPrice ريال، خضعت لخصم مقداره $discountPercent%. ما هو سعرها بعد الخصم؟"
                explanation = "قيمة الخصم = ($discountPercent ÷ 100) × $originalPrice = ${(originalPrice * discountPercent) / 100} ريال.\nالسعر بعد الخصم = $originalPrice - ${(originalPrice * discountPercent) / 100} = $target ريال."
            }
            else -> { // Exponent arithmetic
                val base = listOf(2, 3, 5).random()
                val exp = if (base == 2) 5 else if (base == 3) 3 else 3
                var res = 1
                for (i in 1..exp) res *= base
                target = res
                qText = "ما هي قيمة المقدار: $base مرفوعاً للقوة $exp ($base^$exp)؟"
                explanation = "$base^$exp = " + (1..exp).map { base.toString() }.joinToString(" × ") + " = $target."
            }
        }

        val distractors = generateDistractors(target)
        val options = (distractors + target.toString()).shuffled()

        return Question(
            id = "gen_math_gen_${UUID.randomUUID()}",
            questionText = qText,
            options = options,
            correctIndex = options.indexOf(target.toString()),
            explanation = explanation,
            category = QuizCategory.MATH,
            difficulty = diff,
            minAge = 16,
            maxAge = 120,
            subCategory = "genius_math",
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
}
