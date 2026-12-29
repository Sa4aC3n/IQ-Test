package com.example.data.generator

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object QuestionEngine {

    fun computeQuestionSignature(questionText: String): String {
        // Symbol-safe Arabic normalization: catches diacritics, alef/taa/yaa, %/٪ & punctuation variants
        // while preserving mathematical operators (+ - × ÷ =) and geometric/arrow pattern symbols.
        val normalized = questionText
            .replace("[\\u064B-\\u065F\\u0670\\u0640]".toRegex(), "")
            .replace("[أإآ]".toRegex(), "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .replace("٪", "%")
            .replace("[؟?،,؛;:.!«»\"'()\\[\\]{}…]".toRegex(), " ")
            .trim()
            .replace("\\s+".toRegex(), " ")
            .lowercase(Locale.ROOT)
        val md = MessageDigest.getInstance("MD5")
        val digest = md.digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateDynamicQuestion(
        category: QuizCategory,
        userAge: Int,
        difficulty: DifficultyLevel
    ): Question {
        return when (category) {
            QuizCategory.INTELLIGENCE -> IntelligenceGenerator.generate(userAge, difficulty)
            QuizCategory.MATH -> MathGenerator.generate(userAge, difficulty)
            QuizCategory.MEMORY -> MemoryGenerator.generate(userAge, difficulty)
            QuizCategory.ARABIC_LANG -> ArabicLanguageBank.generateDynamicVocabularyQuestion(difficulty, userAge)
            QuizCategory.SCIENCE -> ScienceQuestionBank.generateDynamicScienceQuestion(difficulty, userAge)
            QuizCategory.HISTORY -> HistoryQuestionBank.generateDynamicHistoryQuestion(difficulty, userAge)
            QuizCategory.GEOGRAPHY -> GeographyQuestionBank.generateDynamicGeographyQuestion(difficulty, userAge)
            QuizCategory.RELIGION -> IslamicQuestionBank.generateDynamicQuestion(difficulty, userAge)
            QuizCategory.GENERAL -> GeneralKnowledgeBank.generateDynamicQuestion(difficulty, userAge)
            QuizCategory.COMPREHENSIVE -> {
                val subCategories = listOf(
                    QuizCategory.INTELLIGENCE,
                    QuizCategory.MATH,
                    QuizCategory.MEMORY,
                    QuizCategory.ARABIC_LANG,
                    QuizCategory.SCIENCE,
                    QuizCategory.HISTORY,
                    QuizCategory.GEOGRAPHY,
                    QuizCategory.RELIGION,
                    QuizCategory.GENERAL
                )
                generateDynamicQuestion(subCategories.random(), userAge, difficulty)
            }
        }
    }

    /**
     * Builds a balanced 10-question Daily Challenge mixing:
     * - 2 Intelligence
     * - 2 Memory (interactive)
     * - 2 Math
     * - 2 General Knowledge / Science
     * - 2 Islamic
     */
    fun createDailyChallengeQuestions(
        userAge: Int,
        initialDifficulty: DifficultyLevel,
        staticPool: List<Question>,
        excludedSignatures: Set<String>
    ): List<Question> {
        val result = mutableListOf<Question>()
        val usedIds = mutableSetOf<String>()
        val usedSignatures = excludedSignatures.toMutableSet()

        fun pickOrGenerate(cat: QuizCategory, diff: DifficultyLevel): Question {
            val candidates = staticPool.filter { q ->
                q.category == cat &&
                        !usedIds.contains(q.id) &&
                        !usedSignatures.contains(computeQuestionSignature(q.questionText)) &&
                        (userAge in q.minAge..q.maxAge || (userAge >= 18 && q.minAge <= userAge && q.maxAge >= 99))
            }
            val picked = candidates.randomOrNull()
            val finalQ = picked ?: generateDynamicQuestion(cat, userAge, diff)
            usedIds.add(finalQ.id)
            usedSignatures.add(computeQuestionSignature(finalQ.questionText))
            return finalQ.shuffledOptions()
        }

        // 2 Intelligence
        result.add(pickOrGenerate(QuizCategory.INTELLIGENCE, initialDifficulty))
        result.add(pickOrGenerate(QuizCategory.INTELLIGENCE, initialDifficulty.nextLevel()))

        // 2 Memory (interactive)
        result.add(MemoryGenerator.generate(userAge, initialDifficulty))
        result.add(MemoryGenerator.generate(userAge, initialDifficulty.nextLevel()))

        // 2 Math
        result.add(pickOrGenerate(QuizCategory.MATH, initialDifficulty))
        result.add(pickOrGenerate(QuizCategory.MATH, initialDifficulty.nextLevel()))

        // 2 General / Science
        result.add(pickOrGenerate(QuizCategory.GENERAL, initialDifficulty))
        result.add(pickOrGenerate(QuizCategory.SCIENCE, initialDifficulty.nextLevel()))

        // 2 Islamic
        result.add(pickOrGenerate(QuizCategory.RELIGION, initialDifficulty))
        result.add(pickOrGenerate(QuizCategory.RELIGION, initialDifficulty.nextLevel()))

        return result
    }

    /**
     * Daily "Question of the Day" (سؤال اليوم)
     * Deterministic based on today's date YYYY-MM-DD
     */
    fun getQuestionOfTheDay(userAge: Int, staticPool: List<Question>): Question {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        val todayInt = sdf.format(Date()).toIntOrNull() ?: 20260101
        val random = Random(todayInt)

        val ageMatched = staticPool.filter { q ->
            userAge in q.minAge..q.maxAge || (userAge >= 18 && q.minAge <= userAge && q.maxAge >= 99)
        }

        if (ageMatched.isNotEmpty()) {
            val idx = random.nextInt(0, ageMatched.size)
            return ageMatched[idx].shuffledOptions()
        }

        return IntelligenceGenerator.generate(userAge, DifficultyLevel.MEDIUM)
    }

    /**
     * Generates a sibling variation of a mistake question for smart review practice
     */
    fun generateSiblingForMistake(
        category: QuizCategory,
        subCategory: String,
        userAge: Int,
        diff: DifficultyLevel
    ): Question {
        return generateDynamicQuestion(category, userAge, diff)
    }
}
