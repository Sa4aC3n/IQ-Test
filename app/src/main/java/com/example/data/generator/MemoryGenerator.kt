package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.MemoryChallengeData
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.util.UUID
import kotlin.random.Random

object MemoryGenerator {

    private val emojiPool = listOf(
        "🍎", "🍌", "🍇", "🍓", "🍉", "🍒", "🍊",
        "🚗", "🚀", "✈️", "🚢", "🚲", "🚁", "🚂",
        "🐱", "🐶", "🦁", "🐘", "🐬", "🦅", "🐎",
        "⭐", "🌙", "☀️", "⚡", "🔥", "💎", "👑"
    )

    private val wordsPool = listOf(
        "كتاب", "قلم", "شمس", "قمر", "بحر", "جبل", "نهر", "نخلة",
        "طائر", "سفينة", "سحابة", "وردة", "شجرة", "نجمة", "حصان", "قلعة",
        "مدينة", "طريق", "صقر", "غزال", "سيف", "درع", "تاج", "زمرد"
    )

    private val colorBadges = listOf(
        "🔴 أحمر", "🔵 أزرق", "🟢 أخضر", "🟡 أصفر", "🟣 بنفسجي", "🟠 برتقالي", "⚪ أبيض", "⚫ أسود"
    )

    fun generate(userAge: Int, difficulty: DifficultyLevel): Question {
        val types = listOf("sequence", "number", "word", "position", "color")
        val chosenType = types.random()

        val q = when (chosenType) {
            "sequence" -> generateSequenceMemory(userAge, difficulty)
            "number" -> generateNumberMemory(userAge, difficulty)
            "word" -> generateWordMemory(userAge, difficulty)
            "position" -> generatePositionMemory(userAge, difficulty)
            else -> generateColorMemory(userAge, difficulty)
        }
        return q.shuffledOptions()
    }

    private fun generateSequenceMemory(age: Int, diff: DifficultyLevel): Question {
        val itemCount = when {
            age <= 7 -> 3
            age in 8..11 -> 4
            age in 12..15 -> 5
            else -> 6
        }

        val items = emojiPool.shuffled().take(itemCount)
        val targetIdx = Random.nextInt(0, itemCount)
        val targetItem = items[targetIdx]
        val ordinals = listOf("الأول", "الثاني", "الثالث", "الرابع", "الخامس", "السادس")
        val targetOrdinal = ordinals.getOrElse(targetIdx) { "رقم ${targetIdx + 1}" }

        val distractors = emojiPool.filter { it != targetItem }.shuffled().take(3)
        val options = (distractors + targetItem).shuffled()

        val displayDuration = when (diff) {
            DifficultyLevel.EASY -> 5
            DifficultyLevel.MEDIUM -> 4
            DifficultyLevel.HARD -> 3
            DifficultyLevel.EXPERT -> 3
            DifficultyLevel.GENIUS -> 3
        }

        return Question(
            id = "gen_mem_seq_${UUID.randomUUID()}",
            questionText = "ما هو الرمز الذي كان في الترتيب ($targetOrdinal)؟",
            options = options,
            correctIndex = options.indexOf(targetItem),
            explanation = "التسلسل الذي ظهر كان: ${items.joinToString(" ، ")}.\nوبذلك يكون العنصر ($targetOrdinal) هو $targetItem.",
            category = QuizCategory.MEMORY,
            difficulty = diff,
            minAge = age - 1,
            maxAge = age + 3,
            subCategory = "memory_sequence",
            type = "memory_interactive",
            source = "generated",
            memoryChallenge = MemoryChallengeData(
                memoryType = "sequence",
                itemsToMemorize = items,
                displayDurationSeconds = displayDuration,
                promptQuestion = "احفظ ترتيب الرموز التالية بعناية:"
            )
        )
    }

    private fun generateNumberMemory(age: Int, diff: DifficultyLevel): Question {
        val digitsCount = when {
            age <= 7 -> 3
            age in 8..11 -> 4
            age in 12..15 -> 5
            else -> 6
        }

        var numberStr = ""
        repeat(digitsCount) {
            numberStr += Random.nextInt(1, 10).toString()
        }

        // Generate 3 clever distractors differing by 1 or 2 digits
        val distractors = mutableSetOf<String>()
        while (distractors.size < 3) {
            val charArray = numberStr.toCharArray()
            val mutateIdx = Random.nextInt(0, digitsCount)
            charArray[mutateIdx] = Random.nextInt(1, 10).digitToChar()
            val candidate = String(charArray)
            if (candidate != numberStr) {
                distractors.add(candidate)
            }
        }

        val options = (distractors.toList() + numberStr).shuffled()
        val displayDuration = when (diff) {
            DifficultyLevel.EASY -> 5
            DifficultyLevel.MEDIUM -> 4
            DifficultyLevel.HARD -> 3
            DifficultyLevel.EXPERT -> 3
            DifficultyLevel.GENIUS -> 2
        }

        return Question(
            id = "gen_mem_num_${UUID.randomUUID()}",
            questionText = "ما هو الرقم الذي ظهر على الشاشة؟",
            options = options,
            correctIndex = options.indexOf(numberStr),
            explanation = "الرقم الصحيح الذي تم عرضه هو: $numberStr.",
            category = QuizCategory.MEMORY,
            difficulty = diff,
            minAge = age - 1,
            maxAge = age + 3,
            subCategory = "number_memory",
            type = "memory_interactive",
            source = "generated",
            memoryChallenge = MemoryChallengeData(
                memoryType = "number",
                itemsToMemorize = listOf(numberStr),
                displayDurationSeconds = displayDuration,
                promptQuestion = "احفظ هذا الرقم الذهبي بدقة:"
            )
        )
    }

    private fun generateWordMemory(age: Int, diff: DifficultyLevel): Question {
        val wordCount = when {
            age <= 7 -> 3
            age in 8..11 -> 4
            age in 12..15 -> 5
            else -> 6
        }

        val shownWords = wordsPool.shuffled().take(wordCount)
        val isAskingForPresent = Random.nextBoolean()

        var options: List<String>
        var correctOption: String
        var qText: String
        var explanation: String

        if (isAskingForPresent) {
            correctOption = shownWords.random()
            val outsideWords = wordsPool.filter { !shownWords.contains(it) }.shuffled().take(3)
            options = (outsideWords + correctOption).shuffled()
            qText = "أي من الكلمات التالية كانت موجودة في القائمة المعروضة؟"
            explanation = "الكلمات المعروضة كانت (${shownWords.joinToString("، ")}). إذن كلمة ($correctOption) كانت موجودة."
        } else {
            correctOption = wordsPool.filter { !shownWords.contains(it) }.random()
            val fromShown = shownWords.shuffled().take(3)
            options = (fromShown + correctOption).shuffled()
            qText = "أي من الكلمات التالية **لم تكن** موجودة في القائمة المعروضة؟"
            explanation = "الكلمات التي ظهرت هي: (${shownWords.joinToString("، ")}).\nالكلمة التي لم تكن ضمنها هي ($correctOption)."
        }

        val displayDuration = when (diff) {
            DifficultyLevel.EASY -> 5
            DifficultyLevel.MEDIUM -> 4
            DifficultyLevel.HARD -> 3
            DifficultyLevel.EXPERT -> 3
            DifficultyLevel.GENIUS -> 3
        }

        return Question(
            id = "gen_mem_wrd_${UUID.randomUUID()}",
            questionText = qText,
            options = options,
            correctIndex = options.indexOf(correctOption),
            explanation = explanation,
            category = QuizCategory.MEMORY,
            difficulty = diff,
            minAge = age - 1,
            maxAge = age + 3,
            subCategory = "word_memory",
            type = "memory_interactive",
            source = "generated",
            memoryChallenge = MemoryChallengeData(
                memoryType = "word",
                itemsToMemorize = shownWords,
                displayDurationSeconds = displayDuration,
                promptQuestion = "احفظ الكلمات المعروضة في ذهنك:"
            )
        )
    }

    private fun generatePositionMemory(age: Int, diff: DifficultyLevel): Question {
        val positions = listOf(
            "أعلى اليمين ↗️",
            "أعلى اليسار ↖️",
            "أسفل اليمين ↘️",
            "أسفل اليسار ↙️"
        )

        val targetPosIdx = Random.nextInt(0, 4)
        val targetPosName = positions[targetPosIdx]
        val icon = listOf("⭐", "💎", "🍎", "👑", "🔥", "🚀").random()

        val options = positions.shuffled()

        return Question(
            id = "gen_mem_pos_${UUID.randomUUID()}",
            questionText = "في أي زاوية أو مربع ظهر الرمز $icon؟",
            options = options,
            correctIndex = options.indexOf(targetPosName),
            explanation = "لقد ظهر رمز $icon في موضع ($targetPosName).",
            category = QuizCategory.MEMORY,
            difficulty = diff,
            minAge = age - 1,
            maxAge = age + 3,
            subCategory = "position_memory",
            type = "memory_interactive",
            source = "generated",
            memoryChallenge = MemoryChallengeData(
                memoryType = "position",
                itemsToMemorize = listOf(icon, targetPosName),
                displayDurationSeconds = 4,
                promptQuestion = "تذكر مكان ظهور هذا الرمز جيداً:",
                gridPositionIndex = targetPosIdx
            )
        )
    }

    private fun generateColorMemory(age: Int, diff: DifficultyLevel): Question {
        val colorCount = when {
            age <= 7 -> 3
            age in 8..11 -> 4
            else -> 5
        }

        val chosenColors = colorBadges.shuffled().take(colorCount)
        val targetIdx = Random.nextInt(0, colorCount)
        val targetColor = chosenColors[targetIdx]
        val ordinals = listOf("الأول", "الثاني", "الثالث", "الرابع", "الخامس")
        val targetOrd = ordinals.getOrElse(targetIdx) { "رقم ${targetIdx + 1}" }

        val distractors = colorBadges.filter { it != targetColor }.shuffled().take(3)
        val options = (distractors + targetColor).shuffled()

        return Question(
            id = "gen_mem_col_${UUID.randomUUID()}",
            questionText = "ما هو اللون الذي ظهر في الموضع ($targetOrd)؟",
            options = options,
            correctIndex = options.indexOf(targetColor),
            explanation = "ترتيب الألوان كان: ${chosenColors.joinToString(" ، ")}.\nإذن اللون في الموضع ($targetOrd) هو $targetColor.",
            category = QuizCategory.MEMORY,
            difficulty = diff,
            minAge = age - 1,
            maxAge = age + 3,
            subCategory = "color_memory",
            type = "memory_interactive",
            source = "generated",
            memoryChallenge = MemoryChallengeData(
                memoryType = "color",
                itemsToMemorize = chosenColors,
                displayDurationSeconds = 4,
                promptQuestion = "احفظ تسلسل هذه الألوان بعناية:"
            )
        )
    }
}
