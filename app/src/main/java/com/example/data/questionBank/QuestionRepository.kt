package com.example.data.questionBank

import android.content.Context
import com.example.data.generator.ArabicLanguageBank
import com.example.data.generator.GeneralKnowledgeBank
import com.example.data.generator.GeographyQuestionBank
import com.example.data.generator.HistoryQuestionBank
import com.example.data.generator.IslamicQuestionBank
import com.example.data.generator.MemoryGenerator
import com.example.data.generator.QuestionEngine
import com.example.data.generator.ScienceQuestionBank
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import org.json.JSONObject
import java.io.InputStream

/**
 * Data representation of the Raw Question from JSON
 */
data class RawQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String,
    val category: String,
    val difficulty: String,
    val minAge: Int,
    val maxAge: Int
) {
    fun toDomainQuestion(): Question {
        val mappedCategory = when (category.trim()) {
            "ذكاء", "intelligence" -> QuizCategory.INTELLIGENCE
            "ديني", "religion" -> QuizCategory.RELIGION
            "رياضيات", "math" -> QuizCategory.MATH
            "معلومات_عامة", "معلومات عامة", "general" -> QuizCategory.GENERAL
            "علوم", "science" -> QuizCategory.SCIENCE
            "تاريخ", "history" -> QuizCategory.HISTORY
            "جغرافيا", "geography" -> QuizCategory.GEOGRAPHY
            "لغة عربية", "لغة عربية وأدب", "arabic_lang" -> QuizCategory.ARABIC_LANG
            "ذاكرة", "memory" -> QuizCategory.MEMORY
            "متنوعة", "شامل", "comprehensive" -> QuizCategory.COMPREHENSIVE
            else -> QuizCategory.COMPREHENSIVE
        }

        val mappedDifficulty = when (difficulty.trim().lowercase()) {
            "easy", "سهل" -> DifficultyLevel.EASY
            "medium", "متوسط" -> DifficultyLevel.MEDIUM
            "hard", "صعب" -> DifficultyLevel.HARD
            "genius", "للعباقرة", "عبقري" -> DifficultyLevel.GENIUS
            else -> DifficultyLevel.MEDIUM
        }

        val trimmedAnswer = correctAnswer.trim()
        val foundIndex = options.indexOfFirst { it.trim().equals(trimmedAnswer, ignoreCase = true) }
        val correctIndex = if (foundIndex >= 0) foundIndex else {
            val normalizedTarget = trimmedAnswer.replace("[أإآ]".toRegex(), "ا").replace("ة", "ه").replace("ى", "ي")
            val altIndex = options.indexOfFirst {
                it.trim().replace("[أإآ]".toRegex(), "ا").replace("ة", "ه").replace("ى", "ي").equals(normalizedTarget, ignoreCase = true)
            }
            if (altIndex >= 0) {
                altIndex
            } else {
                error("Correct answer '$correctAnswer' not found in options for question '$id': $options")
            }
        }

        return Question(
            id = id,
            questionText = question,
            options = options,
            correctIndex = correctIndex,
            explanation = explanation,
            category = mappedCategory,
            difficulty = mappedDifficulty,
            minAge = minAge,
            maxAge = maxAge
        )
    }
}

/**
 * QuestionRepository: Responsible for loading the official Question Bank,
 * filtering questions by category, age limits (minAge/maxAge), difficulty,
 * and generating dynamic questions on-the-fly.
 */
class QuestionRepository(private val context: Context? = null) {

    private val _rawQuestions: MutableList<RawQuestion> = mutableListOf()
    private val _domainQuestions: MutableList<Question> = mutableListOf()

    init {
        loadOfficialQuestions()
    }

    private fun loadOfficialQuestions() {
        var loadedFromAssets = false
        if (context != null) {
            try {
                val inputStream: InputStream = context.assets.open("question_bank.json")
                val jsonString = inputStream.bufferedReader().use { it.readText() }
                parseJson(jsonString)
                loadedFromAssets = true
            } catch (_: Exception) {
            }
        }

        if (!loadedFromAssets || _rawQuestions.isEmpty()) {
            val rawList = OfficialQuestionBankData.getOfficialRawQuestions()
            _rawQuestions.clear()
            _rawQuestions.addAll(rawList)
            _domainQuestions.clear()
            _domainQuestions.addAll(rawList.map { it.toDomainQuestion() })
        }

        // Merge extra authenticated banks
        _domainQuestions.addAll(IslamicQuestionBank.questions)
        _domainQuestions.addAll(GeneralKnowledgeBank.questions)
        _domainQuestions.addAll(ArabicLanguageBank.questions)
        _domainQuestions.addAll(ScienceQuestionBank.questions)
        _domainQuestions.addAll(HistoryQuestionBank.questions)
        _domainQuestions.addAll(GeographyQuestionBank.questions)
    }

    private fun parseJson(jsonString: String) {
        val root = JSONObject(jsonString)
        val questionsArray = root.getJSONArray("questions")
        val parsedList = mutableListOf<RawQuestion>()

        for (i in 0 until questionsArray.length()) {
            val qObj = questionsArray.getJSONObject(i)
            val id = qObj.getString("id")
            val question = qObj.getString("question")
            val optArray = qObj.getJSONArray("options")
            val options = mutableListOf<String>()
            for (j in 0 until optArray.length()) {
                options.add(optArray.getString(j))
            }
            val correctAnswer = qObj.getString("correctAnswer")
            val explanation = qObj.optString("explanation", "")
            val category = qObj.getString("category")
            val difficulty = qObj.getString("difficulty")
            val minAge = qObj.getInt("minAge")
            val maxAge = qObj.getInt("maxAge")

            parsedList.add(
                RawQuestion(
                    id = id,
                    question = question,
                    options = options,
                    correctAnswer = correctAnswer,
                    explanation = explanation,
                    category = category,
                    difficulty = difficulty,
                    minAge = minAge,
                    maxAge = maxAge
                )
            )
        }

        _rawQuestions.clear()
        _rawQuestions.addAll(parsedList)
        _domainQuestions.clear()
        _domainQuestions.addAll(parsedList.map { it.toDomainQuestion() })
    }

    fun getAllQuestions(): List<Question> = _domainQuestions.toList()

    fun getAllRawQuestions(): List<RawQuestion> = _rawQuestions.toList()

    fun filterByCategory(category: QuizCategory): List<Question> {
        if (category == QuizCategory.COMPREHENSIVE) return _domainQuestions
        return _domainQuestions.filter { it.category == category }
    }

    fun filterByAge(userAge: Int): List<Question> {
        return _domainQuestions.filter { q ->
            userAge in q.minAge..q.maxAge || (userAge >= 18 && q.minAge <= userAge && q.maxAge >= 99)
        }
    }

    fun filterByDifficulty(difficulty: DifficultyLevel): List<Question> {
        return _domainQuestions.filter { it.difficulty == difficulty }
    }

    fun filter(
        category: QuizCategory? = null,
        userAge: Int? = null,
        difficulty: DifficultyLevel? = null,
        excludedIds: Set<String> = emptySet()
    ): List<Question> {
        var stream = _domainQuestions.asSequence()

        if (excludedIds.isNotEmpty()) {
            stream = stream.filter { !excludedIds.contains(it.id) }
        }

        if (userAge != null) {
            stream = stream.filter { q ->
                userAge in q.minAge..q.maxAge || (userAge >= 18 && q.minAge <= userAge && q.maxAge >= 99)
            }
        }

        if (category != null && category != QuizCategory.COMPREHENSIVE) {
            stream = stream.filter { it.category == category }
        }

        if (difficulty != null) {
            stream = stream.filter { it.difficulty == difficulty }
        }

        return stream.toList()
    }

    /**
     * Smart candidate selection for adaptive quizzes:
     * 1. Filters by age (minAge <= age <= maxAge)
     * 2. Filters by category
     * 3. Matches target difficulty
     * 4. Dynamically generates infinite fresh questions if static pool is exhausted or requested
     */
    fun getCandidateQuestions(
        userAge: Int,
        category: QuizCategory,
        targetDifficulty: DifficultyLevel,
        excludedIds: Set<String> = emptySet(),
        excludedSignatures: Set<String> = emptySet()
    ): List<Question> {
        if (category == QuizCategory.MEMORY) {
            // Memory category delivers interactive generated challenges
            return listOf(MemoryGenerator.generate(userAge, targetDifficulty))
        }

        val agePool = _domainQuestions.filter { q ->
            !excludedIds.contains(q.id) &&
                    !excludedSignatures.contains(QuestionEngine.computeQuestionSignature(q.questionText)) &&
                    (userAge in q.minAge..q.maxAge || (userAge >= 18 && q.minAge <= userAge && q.maxAge >= 99))
        }

        val categoryPool = if (category == QuizCategory.COMPREHENSIVE) {
            agePool
        } else {
            agePool.filter { it.category == category }
        }

        val exactDifficulty = categoryPool.filter { it.difficulty == targetDifficulty }
        if (exactDifficulty.isNotEmpty()) {
            return exactDifficulty
        }

        if (categoryPool.isNotEmpty()) {
            return categoryPool
        }

        // Generate on-the-fly dynamically
        val dynamicQ = QuestionEngine.generateDynamicQuestion(category, userAge, targetDifficulty)
        return listOf(dynamicQ)
    }

    fun getDailyChallengeQuestions(
        userAge: Int,
        initialDifficulty: DifficultyLevel,
        excludedSignatures: Set<String> = emptySet()
    ): List<Question> {
        return QuestionEngine.createDailyChallengeQuestions(
            userAge = userAge,
            initialDifficulty = initialDifficulty,
            staticPool = _domainQuestions,
            excludedSignatures = excludedSignatures
        )
    }

    fun getQuestionOfTheDay(userAge: Int): Question {
        return QuestionEngine.getQuestionOfTheDay(userAge, _domainQuestions)
    }

    companion object {
        @Volatile
        private var INSTANCE: QuestionRepository? = null

        fun getInstance(context: Context? = null): QuestionRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = QuestionRepository(context?.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}

