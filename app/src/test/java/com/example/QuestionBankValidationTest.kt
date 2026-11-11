package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.generator.ArabicLanguageBank
import com.example.data.generator.GeneralKnowledgeBank
import com.example.data.generator.GeographyQuestionBank
import com.example.data.generator.HistoryQuestionBank
import com.example.data.generator.IntelligenceGenerator
import com.example.data.generator.IslamicQuestionBank
import com.example.data.generator.MathGenerator
import com.example.data.generator.MemoryGenerator
import com.example.data.generator.QuestionEngine
import com.example.data.generator.ScienceQuestionBank
import com.example.data.questionBank.OfficialQuestionBankData
import com.example.data.questionBank.QuestionRepository
import com.example.data.questionBank.RawQuestion
import com.example.data.repository.QuestionBank
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuestionBankValidationTest {

    private fun assertValidQuestion(q: Question, sourceLabel: String) {
        assertTrue("$sourceLabel id blank", q.id.isNotBlank())
        assertTrue("$sourceLabel [${q.id}] text blank", q.questionText.isNotBlank())
        assertTrue("$sourceLabel [${q.id}] explanation blank", q.explanation.isNotBlank())
        assertEquals("$sourceLabel [${q.id}] options size != 4: ${q.options}", 4, q.options.size)
        val trimmedDistinct = q.options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        assertEquals(
            "$sourceLabel [${q.id}] has duplicate or blank options: ${q.options}",
            4,
            trimmedDistinct.size
        )
        assertTrue(
            "$sourceLabel [${q.id}] correctIndex=${q.correctIndex} out of bounds for ${q.options}",
            q.correctIndex in 0 until q.options.size
        )
        assertTrue(
            "$sourceLabel [${q.id}] minAge (${q.minAge}) > maxAge (${q.maxAge})",
            q.minAge <= q.maxAge
        )
    }

    @Test
    fun allStaticAndAssetQuestions_areWellFormedAndValid() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuestionRepository(context)

        val assetRaw = repo.getAllRawQuestions()
        assertTrue("Expected asset questions from question_bank.json", assetRaw.size >= 100)
        assetRaw.forEach { raw ->
            assertValidQuestion(raw.toDomainQuestion(), "assetJson")
        }

        val officialRaw = OfficialQuestionBankData.getOfficialRawQuestions()
        assertTrue("Expected official raw questions", officialRaw.isNotEmpty())
        officialRaw.forEach { raw ->
            assertValidQuestion(raw.toDomainQuestion(), "OfficialQuestionBankData")
        }

        val repoAll = repo.getAllQuestions()
        assertTrue("Expected repository questions", repoAll.size >= 200)
        repoAll.forEach { q -> assertValidQuestion(q, "QuestionRepository.getAllQuestions") }

        QuestionBank.allQuestions.forEach { q ->
            assertValidQuestion(q, "QuestionBank.allQuestions")
        }

        IslamicQuestionBank.questions.forEach { assertValidQuestion(it, "IslamicQuestionBank") }
        GeneralKnowledgeBank.questions.forEach { assertValidQuestion(it, "GeneralKnowledgeBank") }
        ArabicLanguageBank.questions.forEach { assertValidQuestion(it, "ArabicLanguageBank") }
        ScienceQuestionBank.questions.forEach { assertValidQuestion(it, "ScienceQuestionBank") }
        HistoryQuestionBank.questions.forEach { assertValidQuestion(it, "HistoryQuestionBank") }
        GeographyQuestionBank.questions.forEach { assertValidQuestion(it, "GeographyQuestionBank") }
    }

    @Test
    fun generalKnowledgeGk027_hasBayOfBengalAsCorrectAnswer() {
        val gk027 = GeneralKnowledgeBank.questions.firstOrNull { it.id == "gk_027" }
        assertNotNull("Expected gk_027 in GeneralKnowledgeBank", gk027)
        assertEquals("خليج البنغال", gk027!!.options[gk027.correctIndex])
    }

    @Test
    fun rawQuestionMapping_rejectsMissingCorrectAnswerAndSupportsArabicLangAlias() {
        val arabicMapped = RawQuestion(
            id = "test_ar",
            question = "ما مضاد الشجاعة؟",
            options = listOf("الجبن", "الكرم", "الصدق", "الحلم"),
            correctAnswer = "الجبن",
            explanation = "الجبن مضاد الشجاعة.",
            category = "لغة عربية وأدب",
            difficulty = "easy",
            minAge = 8,
            maxAge = 14
        ).toDomainQuestion()
        assertEquals(QuizCategory.ARABIC_LANG, arabicMapped.category)
        assertEquals(0, arabicMapped.correctIndex)

        var threw = false
        try {
            RawQuestion(
                id = "bad_q",
                question = "سؤال غير صالح",
                options = listOf("أ", "ب", "ج", "د"),
                correctAnswer = "إجابة غير موجودة",
                explanation = "شرح",
                category = "علوم",
                difficulty = "easy",
                minAge = 8,
                maxAge = 12
            ).toDomainQuestion()
        } catch (e: IllegalStateException) {
            threw = true
        }
        assertTrue("Expected RawQuestion.toDomainQuestion to fail loudly when correctAnswer is missing", threw)
    }

    @Test
    fun dynamicGenerators_produceValidFourDistinctOptionQuestionsAcrossAllAges() {
        val ages = listOf(5, 9, 12, 16, 22)
        val diffs = DifficultyLevel.entries

        for (age in ages) {
            for (diff in diffs) {
                repeat(25) {
                    assertValidQuestion(IntelligenceGenerator.generate(age, diff), "IntelligenceGenerator($age,$diff)")
                    assertValidQuestion(MathGenerator.generate(age, diff), "MathGenerator($age,$diff)")

                    val memQ = MemoryGenerator.generate(age, diff)
                    assertValidQuestion(memQ, "MemoryGenerator($age,$diff)")
                    assertEquals("memory_interactive", memQ.type)
                    assertNotNull(memQ.memoryChallenge)
                    if (memQ.memoryChallenge?.memoryType == "position") {
                        assertTrue(
                            "Position memory gridPositionIndex must be 0..3",
                            memQ.memoryChallenge?.gridPositionIndex in 0..3
                        )
                    }
                }

                QuizCategory.entries.forEach { cat ->
                    assertValidQuestion(
                        QuestionEngine.generateDynamicQuestion(cat, age, diff),
                        "QuestionEngine($cat,$age,$diff)"
                    )
                }
            }
        }

        val daily = QuestionEngine.createDailyChallengeQuestions(
            userAge = 12,
            initialDifficulty = DifficultyLevel.MEDIUM,
            staticPool = QuestionBank.allQuestions,
            excludedSignatures = emptySet()
        )
        assertEquals(10, daily.size)
        daily.forEach { assertValidQuestion(it, "DailyChallenge") }
    }
}
