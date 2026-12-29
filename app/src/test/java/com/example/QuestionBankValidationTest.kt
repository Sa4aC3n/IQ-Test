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
import com.example.data.questionBank.QuestionBankValidator
import com.example.data.questionBank.QuestionRepository
import com.example.data.questionBank.RawQuestion
import com.example.data.repository.QuestionBank
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuizCategory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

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
    fun allModularPacksAndStaticBanks_areWellFormedAndValid() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuestionRepository(context)
        runBlocking { repo.ensureLoaded() }

        val packs = repo.packSummaries.value
        assertEquals("Expected 4 built-in modular packs", 4, packs.size)

        val assetRaw = repo.getAllRawQuestions()
        assertEquals("Expected 2,710 unique verified questions across modular packs", 2710, assetRaw.size)
        assertEquals("All modular pack IDs must be unique", assetRaw.size, assetRaw.map { it.id }.toSet().size)
        assertFalse("Punctuation duplicate IQ-L03-48 must be removed", assetRaw.any { it.id == "IQ-L03-48" })
        assetRaw.forEach { raw ->
            assertValidQuestion(raw.toDomainQuestion(), "modularPack[${raw.source}]")
        }

        val officialRaw = OfficialQuestionBankData.getOfficialRawQuestions()
        val coreIds = assetRaw.take(officialRaw.size).map { it.id }.toSet()
        assertTrue(
            "All 289 OfficialQuestionBankData IDs must remain preserved in pack_core_official",
            officialRaw.all { coreIds.contains(it.id) }
        )
        officialRaw.forEach { raw ->
            assertValidQuestion(raw.toDomainQuestion(), "OfficialQuestionBankData")
        }

        val repoAll = repo.getAllQuestions()
        assertTrue("Expected total repository questions >= 2700", repoAll.size >= 2700)
        // Symbol-safe signature must keep distinct arithmetic & shape patterns separate while matching %/٪ variants
        assertTrue(
            QuestionEngine.computeQuestionSignature("ما ناتج 9 - 5؟") !=
                QuestionEngine.computeQuestionSignature("ما ناتج 9 × 5؟")
        )
        assertTrue(
            QuestionEngine.computeQuestionSignature("ما الشكل التالي: ●، ○، ●، ○، ؟") !=
                QuestionEngine.computeQuestionSignature("ما الشكل التالي: △، □، △، □، ؟")
        )
        assertEquals(
            QuestionEngine.computeQuestionSignature("سعر سلعة 200 جنيه وعليها خصم 25٪. كم سعرها بعد الخصم؟"),
            QuestionEngine.computeQuestionSignature("سعر سلعة 200 جنيه، وعليها خصم 25%. كم سعرها بعد الخصم؟")
        )
        repoAll.forEach { q -> assertValidQuestion(q, "QuestionRepository.getAllQuestions") }

        QuestionBank.allQuestions.forEach { q -> assertValidQuestion(q, "QuestionBank.allQuestions") }
        IslamicQuestionBank.questions.forEach { assertValidQuestion(it, "IslamicQuestionBank") }
        GeneralKnowledgeBank.questions.forEach { assertValidQuestion(it, "GeneralKnowledgeBank") }
        ArabicLanguageBank.questions.forEach { assertValidQuestion(it, "ArabicLanguageBank") }
        ScienceQuestionBank.questions.forEach { assertValidQuestion(it, "ScienceQuestionBank") }
        HistoryQuestionBank.questions.forEach { assertValidQuestion(it, "HistoryQuestionBank") }
        GeographyQuestionBank.questions.forEach { assertValidQuestion(it, "GeographyQuestionBank") }
    }

    @Test
    fun patchedIqAndRephrasedKidsQuestions_areAccurateAndDoNotLeakAnswers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuestionRepository(context)
        runBlocking { repo.ensureLoaded() }

        val byId = repo.getAllQuestions().associateBy { it.id }

        // User-approved fix: IQ2-L04-02 -> 67 + 25 = 92
        val iqFix = byId["IQ2-L04-02"]
        assertNotNull("Expected IQ2-L04-02 in modular pack", iqFix)
        assertEquals("92", iqFix!!.options[iqFix.correctIndex])

        // Rephrased kids questions must NOT contain their exact correct answer in the prompt
        val rephrasedIds = listOf(
            "K-REL-L03-03",
            "K2-REL-L07-01",
            "K2-GEO-L01-01",
            "K-GEO-L04-04",
            "K-SPORT-L03-07",
            "K-SPORT-L03-09",
            "K2-SPORT-L03-06",
            "K2-SPORT-L03-07"
        )
        rephrasedIds.forEach { id ->
            val q = byId[id]
            assertNotNull("Missing rephrased question $id", q)
            assertValidQuestion(q!!, "rephrased[$id]")
            val answer = q.options[q.correctIndex].trim()
            assertFalse(
                "Prompt of $id must not leak correct answer '$answer': ${q.questionText}",
                q.questionText.contains(answer)
            )
        }
    }

    @Test
    fun validatorAndLocalPackImport_validateDeduplicateAndPersist() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val userPacksDir = File(context.filesDir, "question_packs")
        userPacksDir.deleteRecursively()

        val badDuplicateOptions = Question(
            id = "bad_dup",
            questionText = "سؤال تجريبي؟",
            options = listOf("أ", "أ", "ج", "د"),
            correctIndex = 0,
            explanation = "شرح",
            category = QuizCategory.GENERAL,
            difficulty = DifficultyLevel.EASY,
            minAge = 6,
            maxAge = 99
        )
        val validationReport = QuestionBankValidator.validateBatch(listOf(badDuplicateOptions))
        assertTrue(validationReport.validQuestions.isEmpty())
        assertEquals(1, validationReport.rejectedIssues.size)

        val repo = QuestionRepository(context)
        runBlocking { repo.ensureLoaded() }

        val sampleJson = """
            [
              {
                "id": "CUSTOM-UNIT-001",
                "question": "ما هو الكوكب الأقرب إلى الشمس في المجموعة الشمسية؟",
                "options": ["عطارد", "الزهرة", "المريخ", "المشتري"],
                "correctIndex": 0,
                "explanation": "عطارد هو أقرب كواكب المجموعة الشمسية إلى الشمس.",
                "category": "علوم",
                "difficulty": "easy",
                "minAge": 7,
                "maxAge": 99
              },
              {
                "id": "CUSTOM-UNIT-BAD",
                "question": "",
                "options": ["أ", "ب"],
                "correctIndex": 5,
                "explanation": ""
              }
            ]
        """.trimIndent()

        val result = runBlocking { repo.importLocalPackFromJson("حزمة اختبار", sampleJson) }
        assertTrue(result.success)
        assertEquals(1, result.addedCount)
        assertEquals(1, result.rejectedCount)
        assertNotNull(repo.getAllQuestions().firstOrNull { it.id == "CUSTOM-UNIT-001" })

        // Clean up local test pack file
        userPacksDir.deleteRecursively()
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
                repeat(20) {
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

    @Test
    fun curated168Questions_allPresentValidAndProperlyCategorized() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuestionRepository(context)
        runBlocking { repo.ensureLoaded() }

        val curatedDomain = repo.getAllRawQuestions()
            .filter { it.id.startsWith("CUR-") }
            .map { it.toDomainQuestion() }
        assertEquals("Expected all 168 CUR-* questions preserved in pack_core_official", 168, curatedDomain.size)
        assertEquals("Expected 168 distinct CUR-* IDs", 168, curatedDomain.map { it.id }.toSet().size)

        // Merged live question pool must have zero duplicate question text signatures
        val allMerged = repo.getAllQuestions()
        val uniqueSignatures = allMerged.map { QuestionEngine.computeQuestionSignature(it.questionText) }.toSet()
        assertEquals("Merged repository must deduplicate identical question prompts", allMerged.size, uniqueSignatures.size)

        val byId = curatedDomain.associateBy { it.id }
        for (i in 1..168) {
            val id = "CUR-" + i.toString().padStart(3, '0')
            val q = byId[id]
            assertNotNull("Missing curated question $id", q)
            assertValidQuestion(q!!, "curated[$id]")
            assertTrue("Question $id should not end with stray hyphen", !q.questionText.trimEnd().endsWith("-"))
        }

        assertEquals("القاهرة", byId["CUR-001"]!!.let { it.options[it.correctIndex] })
        assertEquals(QuizCategory.GEOGRAPHY, byId["CUR-001"]!!.category)
        assertEquals("أبوجا", byId["CUR-035"]!!.let { it.options[it.correctIndex] })
        assertEquals("الأمبير", byId["CUR-058"]!!.let { it.options[it.correctIndex] })
        assertEquals(QuizCategory.SCIENCE, byId["CUR-058"]!!.category)

        val q96 = byId["CUR-096"]!!
        assertEquals("خلد الماء", q96.options[q96.correctIndex])
        assertTrue("CUR-096 prompt must not give away the answer", !q96.questionText.contains("خلد الماء"))

        assertEquals("طريق الحرير", byId["CUR-120"]!!.let { it.options[it.correctIndex] })
        assertEquals(QuizCategory.HISTORY, byId["CUR-120"]!!.category)
        assertEquals("42.195 كيلومترًا", byId["CUR-129"]!!.let { it.options[it.correctIndex] })
        assertEquals(QuizCategory.GENERAL, byId["CUR-129"]!!.category)
        assertEquals("التنس", byId["CUR-130"]!!.let { it.options[it.correctIndex] })
        assertEquals("114 سورة", byId["CUR-134"]!!.let { it.options[it.correctIndex] })
        assertEquals(QuizCategory.RELIGION, byId["CUR-134"]!!.category)
        assertEquals("28 حرفًا", byId["CUR-165"]!!.let { it.options[it.correctIndex] })
        assertEquals(QuizCategory.ARABIC_LANG, byId["CUR-165"]!!.category)
    }
}
