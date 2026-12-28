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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QuestionPackInfo(
    val packId: String,
    val titleAr: String,
    val source: String,
    val count: Int,
    val isUserImported: Boolean = false
)

data class PackImportResult(
    val success: Boolean,
    val packTitle: String,
    val addedCount: Int,
    val duplicateCount: Int,
    val rejectedCount: Int,
    val messageAr: String
)

private data class ParsedJsonPack(
    val raw: List<RawQuestion>,
    val domain: List<Question>,
    val parseRejectedCount: Int
)

/**
 * Data representation of a Raw Question from JSON / Official fallback.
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
    val maxAge: Int,
    val subCategory: String = "",
    val source: String = "fixed"
) {
    fun toDomainQuestion(): Question {
        val mappedCategory = mapCategoryString(category)
        val mappedDifficulty = mapDifficultyString(difficulty)

        val trimmedAnswer = correctAnswer.trim()
        val foundIndex = options.indexOfFirst { it.trim().equals(trimmedAnswer, ignoreCase = true) }
        val correctIndex = if (foundIndex >= 0) foundIndex else {
            val normalizedTarget = normalizeArabicForMatch(trimmedAnswer)
            val altIndex = options.indexOfFirst {
                normalizeArabicForMatch(it.trim()).equals(normalizedTarget, ignoreCase = true)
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
            maxAge = maxAge,
            subCategory = subCategory,
            source = source
        )
    }

    companion object {
        fun normalizeArabicForMatch(text: String): String {
            return text.replace("[أإآ]".toRegex(), "ا").replace("ة", "ه").replace("ى", "ي")
        }

        fun mapCategoryString(raw: String): QuizCategory = when (raw.trim().lowercase()) {
            "ذكاء", "intelligence", "أنماط عددية", "منطق", "تشابه لفظي", "أنماط حروف وأشكال" -> QuizCategory.INTELLIGENCE
            "ديني", "إسلاميات", "دين", "religion", "قرآن", "سيرة", "صحابة", "أنبياء", "فقه", "عبادات", "مصطلح حديث" -> QuizCategory.RELIGION
            "رياضيات", "حساب", "مسائل ذهنية", "math" -> QuizCategory.MATH
            "معلومات_عامة", "معلومات عامة", "رياضة", "general" -> QuizCategory.GENERAL
            "علوم", "حيوانات", "science" -> QuizCategory.SCIENCE
            "تاريخ", "تاريخ وثقافة", "history" -> QuizCategory.HISTORY
            "جغرافيا", "geography" -> QuizCategory.GEOGRAPHY
            "لغة عربية", "لغة عربية وأدب", "لغة وأدب", "arabic_lang" -> QuizCategory.ARABIC_LANG
            "ذاكرة", "memory" -> QuizCategory.MEMORY
            "متنوعة", "شامل", "comprehensive" -> QuizCategory.COMPREHENSIVE
            else -> QuizCategory.COMPREHENSIVE
        }

        fun mapDifficultyString(raw: String): DifficultyLevel = when (raw.trim().lowercase()) {
            "easy", "سهل", "1", "2", "3" -> DifficultyLevel.EASY
            "medium", "متوسط", "4", "5", "6" -> DifficultyLevel.MEDIUM
            "hard", "صعب", "7" -> DifficultyLevel.HARD
            "expert", "خبير", "8" -> DifficultyLevel.EXPERT
            "genius", "master", "للعباقرة", "عبقري", "أستاذ", "9", "10" -> DifficultyLevel.GENIUS
            else -> DifficultyLevel.MEDIUM
        }
    }
}

/**
 * Modular, Offline-First QuestionRepository:
 * - Loads modular JSON packs from assets/question_packs/ on Dispatchers.IO (never blocking Main Thread).
 * - Supports user-imported local JSON packs saved to filesDir/question_packs/ without rebuilding the APK.
 * - Deduplicates across all packs and static Kotlin banks via QuestionBankValidator.
 */
class QuestionRepository(private val context: Context? = null) {

    private val loadMutex = Mutex()

    @Volatile
    private var initialized = false

    private val _rawQuestions: MutableList<RawQuestion> = mutableListOf()
    private val _domainQuestions: MutableList<Question> = mutableListOf()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _packSummaries = MutableStateFlow<List<QuestionPackInfo>>(emptyList())
    val packSummaries: StateFlow<List<QuestionPackInfo>> = _packSummaries.asStateFlow()

    suspend fun ensureLoaded() {
        if (initialized) return
        withContext(Dispatchers.IO) {
            loadMutex.withLock {
                if (!initialized) {
                    loadAllPacksInternal()
                    initialized = true
                    _isLoaded.value = true
                }
            }
        }
    }

    private fun ensureLoadedSync() {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                loadAllPacksInternal()
                initialized = true
                _isLoaded.value = true
            }
        }
    }

    private fun loadAllPacksInternal() {
        val collectedRaw = mutableListOf<RawQuestion>()
        val collectedDomain = mutableListOf<Question>()
        val packsMeta = mutableListOf<QuestionPackInfo>()

        var loadedModularAssets = false
        if (context != null) {
            try {
                val manifestStr = context.assets.open("question_packs/manifest.json")
                    .bufferedReader().use { it.readText() }
                val manifestJson = JSONObject(manifestStr)
                val packsArr = manifestJson.getJSONArray("packs")
                for (i in 0 until packsArr.length()) {
                    val pObj = packsArr.getJSONObject(i)
                    val packId = pObj.optString("packId", "pack_$i")
                    val titleAr = pObj.optString("titleAr", packId)
                    val fileName = pObj.getString("file")
                    val source = pObj.optString("source", fileName)
                    val packJsonStr = context.assets.open("question_packs/$fileName")
                        .bufferedReader().use { it.readText() }
                    val parsed = parseQuestionsFromJson(packJsonStr, source)
                    collectedRaw.addAll(parsed.raw)
                    collectedDomain.addAll(parsed.domain)
                    packsMeta.add(QuestionPackInfo(packId, titleAr, source, parsed.domain.size, false))
                }
                loadedModularAssets = collectedDomain.isNotEmpty()
            } catch (_: Exception) {
                loadedModularAssets = false
            }

            // Legacy fallback if modular packs manifest is absent
            if (!loadedModularAssets) {
                try {
                    val jsonString = context.assets.open("question_bank.json")
                        .bufferedReader().use { it.readText() }
                    val parsed = parseQuestionsFromJson(jsonString, "question_bank.json")
                    collectedRaw.addAll(parsed.raw)
                    collectedDomain.addAll(parsed.domain)
                    packsMeta.add(QuestionPackInfo("legacy", "البنك الرسمي", "question_bank.json", parsed.domain.size, false))
                    loadedModularAssets = collectedDomain.isNotEmpty()
                } catch (_: Exception) {
                }
            }
        }

        if (!loadedModularAssets) {
            val rawList = OfficialQuestionBankData.getOfficialRawQuestions()
            collectedRaw.addAll(rawList)
            collectedDomain.addAll(rawList.map { it.toDomainQuestion() })
            packsMeta.add(QuestionPackInfo("official_fallback", "البنك الاحتياطي", "OfficialQuestionBankData", rawList.size, false))
        }

        // Load any user-imported offline local JSON packs from app-private filesDir/question_packs/
        if (context != null) {
            val localPacksDir = File(context.filesDir, "question_packs")
            if (localPacksDir.exists() && localPacksDir.isDirectory) {
                localPacksDir.listFiles { file -> file.isFile && file.name.endsWith(".json") }
                    ?.sortedBy { it.name }
                    ?.forEach { file ->
                        try {
                            val parsed = parseQuestionsFromJson(file.readText(Charsets.UTF_8), file.name)
                            collectedRaw.addAll(parsed.raw)
                            collectedDomain.addAll(parsed.domain)
                            packsMeta.add(
                                QuestionPackInfo(
                                    packId = "local_${file.nameWithoutExtension}",
                                    titleAr = file.nameWithoutExtension,
                                    source = file.name,
                                    count = parsed.domain.size,
                                    isUserImported = true
                                )
                            )
                        } catch (_: Exception) {
                        }
                    }
            }
        }

        // Merge extra authenticated static Kotlin banks
        val staticExtras = buildList {
            addAll(IslamicQuestionBank.questions)
            addAll(GeneralKnowledgeBank.questions)
            addAll(ArabicLanguageBank.questions)
            addAll(ScienceQuestionBank.questions)
            addAll(HistoryQuestionBank.questions)
            addAll(GeographyQuestionBank.questions)
        }

        val validationReport = QuestionBankValidator.validateBatch(collectedDomain + staticExtras)

        _rawQuestions.clear()
        _rawQuestions.addAll(collectedRaw)
        _domainQuestions.clear()
        _domainQuestions.addAll(validationReport.validQuestions)
        _packSummaries.value = packsMeta
    }

    /**
     * Imports a user-selected JSON question pack offline (via SAF), validates every item strictly,
     * persists it locally in filesDir/question_packs/, and merges valid unique questions live.
     */
    suspend fun importLocalPackFromJson(displayName: String, jsonContent: String): PackImportResult =
        withContext(Dispatchers.IO) {
            ensureLoaded()
            val cleanName = displayName.substringBeforeLast(".")
                .replace("[^\\p{L}\\p{N}_-]".toRegex(), "_")
                .ifBlank { "custom_pack_${System.currentTimeMillis()}" }

            val parsed = try {
                parseQuestionsFromJson(jsonContent, "$cleanName.json")
            } catch (e: Exception) {
                return@withContext PackImportResult(
                    success = false,
                    packTitle = cleanName,
                    addedCount = 0,
                    duplicateCount = 0,
                    rejectedCount = 0,
                    messageAr = "ملف JSON غير صالح: ${e.message ?: "تعذر قراءة الملف"}"
                )
            }

            if (parsed.domain.isEmpty()) {
                return@withContext PackImportResult(
                    success = false,
                    packTitle = cleanName,
                    addedCount = 0,
                    duplicateCount = 0,
                    rejectedCount = parsed.parseRejectedCount,
                    messageAr = "لم يتم العثور على أسئلة صالحة داخل الملف (مرفوضة: ${parsed.parseRejectedCount})."
                )
            }

            loadMutex.withLock {
                val existingIds = _domainQuestions.map { it.id }.toSet()
                val existingSigs = _domainQuestions.map {
                    QuestionEngine.computeQuestionSignature(it.questionText)
                }.toSet()

                val report = QuestionBankValidator.validateBatch(
                    candidates = parsed.domain,
                    existingIds = existingIds,
                    existingSignatures = existingSigs
                )
                val totalRejected = parsed.parseRejectedCount + report.rejectedIssues.size

                if (report.validQuestions.isEmpty()) {
                    return@withLock PackImportResult(
                        success = false,
                        packTitle = cleanName,
                        addedCount = 0,
                        duplicateCount = report.duplicateCount,
                        rejectedCount = totalRejected,
                        messageAr = "لم تُضف أسئلة جديدة (مكررة: ${report.duplicateCount}، مرفوضة: $totalRejected)."
                    )
                }

                // Persist normalized valid pack into app-private storage
                if (context != null) {
                    val dir = File(context.filesDir, "question_packs").apply { mkdirs() }
                    val outFile = File(dir, "$cleanName.json")
                    val normalizedPayload = serializePackToJson(cleanName, report.validQuestions)
                    outFile.writeText(normalizedPayload, Charsets.UTF_8)
                }

                _domainQuestions.addAll(report.validQuestions)
                val updatedSummaries = _packSummaries.value.filterNot { it.packId == "local_$cleanName" } +
                    QuestionPackInfo(
                        packId = "local_$cleanName",
                        titleAr = cleanName,
                        source = "$cleanName.json",
                        count = report.validQuestions.size,
                        isUserImported = true
                    )
                _packSummaries.value = updatedSummaries

                PackImportResult(
                    success = true,
                    packTitle = cleanName,
                    addedCount = report.validQuestions.size,
                    duplicateCount = report.duplicateCount,
                    rejectedCount = totalRejected,
                    messageAr = "تم استيراد ${report.validQuestions.size} سؤالًا بنجاح (تخطي ${report.duplicateCount} مكرر و$totalRejected غير صالح)."
                )
            }
        }

    private fun serializePackToJson(packId: String, questions: List<Question>): String {
        val arr = JSONArray()
        for (q in questions) {
            arr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("question", q.questionText)
                    put("options", JSONArray(q.options))
                    put("correctIndex", q.correctIndex)
                    put("explanation", q.explanation)
                    put("category", q.category.id)
                    put("subcategory", q.subCategory)
                    put("difficulty", q.difficulty.name.lowercase())
                    put("minAge", q.minAge)
                    put("maxAge", q.maxAge)
                    put("source", q.source)
                }
            )
        }
        return JSONObject().apply {
            put("schemaVersion", 2)
            put("packId", packId)
            put("totalQuestions", questions.size)
            put("questions", arr)
        }.toString()
    }

    private fun parseQuestionsFromJson(
        jsonString: String,
        sourceName: String
    ): ParsedJsonPack {
        val trimmed = jsonString.trimStart('\uFEFF').trim()
        val questionsArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).getJSONArray("questions")
        }

        val rawList = mutableListOf<RawQuestion>()
        val domainList = mutableListOf<Question>()
        var parseRejectedCount = 0

        for (i in 0 until questionsArray.length()) {
            val qObj = questionsArray.optJSONObject(i)
            if (qObj == null) {
                parseRejectedCount++
                continue
            }
            val id = qObj.optString("id", "${sourceName}_$i").trim()
            val question = qObj.optString("question", "").trim()
            val optArray = qObj.optJSONArray("options")
            if (optArray == null) {
                parseRejectedCount++
                continue
            }
            val options = mutableListOf<String>()
            for (j in 0 until optArray.length()) {
                // Safely normalize both string and numeric JSON values (e.g. iq-quiz-1000.json)
                options.add(optArray.opt(j)?.toString()?.trim().orEmpty())
            }
            if (options.size != 4 || options.any { it.isEmpty() }) {
                parseRejectedCount++
                continue
            }

            val explanation = qObj.optString("explanation", "").trim()
            val categoryStr = qObj.optString("category", "comprehensive").trim()
            val subCategory = qObj.optString("subcategory", categoryStr).trim()
            val difficultyStr = qObj.optString("difficulty", qObj.optString("level", "medium")).trim()
            val minAge = qObj.optInt("minAge", 5)
            val maxAge = qObj.optInt("maxAge", 99)

            val resolvedCorrectIndex = when {
                qObj.has("correctIndex") && !qObj.isNull("correctIndex") -> {
                    qObj.optInt("correctIndex", -1)
                }
                qObj.has("correctAnswer") -> {
                    val ansRaw = qObj.opt("correctAnswer")
                    if (ansRaw is Number) {
                        ansRaw.toInt()
                    } else {
                        val ansStr = ansRaw?.toString()?.trim().orEmpty()
                        val exact = options.indexOfFirst { it.equals(ansStr, ignoreCase = true) }
                        if (exact >= 0) exact else {
                            val norm = RawQuestion.normalizeArabicForMatch(ansStr)
                            options.indexOfFirst {
                                RawQuestion.normalizeArabicForMatch(it).equals(norm, ignoreCase = true)
                            }
                        }
                    }
                }
                else -> -1
            }

            if (resolvedCorrectIndex !in 0 until options.size) {
                parseRejectedCount++
                continue
            }
            val correctAnswerText = options[resolvedCorrectIndex]

            val rawQ = RawQuestion(
                id = id,
                question = question,
                options = options,
                correctAnswer = correctAnswerText,
                explanation = explanation,
                category = categoryStr,
                difficulty = difficultyStr,
                minAge = minAge,
                maxAge = maxAge,
                subCategory = subCategory,
                source = qObj.optString("source", sourceName)
            )
            rawList.add(rawQ)
            domainList.add(
                Question(
                    id = id,
                    questionText = question,
                    options = options,
                    correctIndex = resolvedCorrectIndex,
                    explanation = explanation,
                    category = RawQuestion.mapCategoryString(categoryStr),
                    difficulty = RawQuestion.mapDifficultyString(difficultyStr),
                    minAge = minAge,
                    maxAge = maxAge,
                    subCategory = subCategory,
                    source = rawQ.source
                )
            )
        }
        return ParsedJsonPack(rawList, domainList, parseRejectedCount)
    }

    fun getAllQuestions(): List<Question> {
        ensureLoadedSync()
        return _domainQuestions.toList()
    }

    fun getAllRawQuestions(): List<RawQuestion> {
        ensureLoadedSync()
        return _rawQuestions.toList()
    }

    fun getCategoryQuestionCounts(userAge: Int): Map<QuizCategory, Int> {
        ensureLoadedSync()
        val counts = mutableMapOf<QuizCategory, Int>()
        val ageMatched = filterByAge(userAge)
        for (cat in QuizCategory.entries) {
            counts[cat] = when (cat) {
                QuizCategory.COMPREHENSIVE -> ageMatched.size
                QuizCategory.MEMORY -> 999 // Dynamic infinite interactive working-memory generator
                else -> ageMatched.count { it.category == cat }
            }
        }
        return counts
    }

    fun filterByCategory(category: QuizCategory): List<Question> {
        ensureLoadedSync()
        if (category == QuizCategory.COMPREHENSIVE) return _domainQuestions.toList()
        return _domainQuestions.filter { it.category == category }
    }

    fun filterByAge(userAge: Int): List<Question> {
        ensureLoadedSync()
        return _domainQuestions.filter { q ->
            userAge in q.minAge..q.maxAge || (userAge >= 18 && q.minAge <= userAge && q.maxAge >= 99)
        }
    }

    fun filterByDifficulty(difficulty: DifficultyLevel): List<Question> {
        ensureLoadedSync()
        return _domainQuestions.filter { it.difficulty == difficulty }
    }

    fun filter(
        category: QuizCategory? = null,
        userAge: Int? = null,
        difficulty: DifficultyLevel? = null,
        excludedIds: Set<String> = emptySet()
    ): List<Question> {
        ensureLoadedSync()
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

    fun getCandidateQuestions(
        userAge: Int,
        category: QuizCategory,
        targetDifficulty: DifficultyLevel,
        excludedIds: Set<String> = emptySet(),
        excludedSignatures: Set<String> = emptySet()
    ): List<Question> {
        ensureLoadedSync()
        if (category == QuizCategory.MEMORY) {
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

        val dynamicQ = QuestionEngine.generateDynamicQuestion(category, userAge, targetDifficulty)
        return listOf(dynamicQ)
    }

    /**
     * Deterministic seeded question picker for Friend Challenges (same 6-char code = identical questions
     * & identical option order across devices, 100% offline) and shared Daily Brain Challenges.
     */
    fun getSeededQuestions(seed: Long, count: Int = 10): List<Question> {
        ensureLoadedSync()
        val stablePool = _domainQuestions
            .filter { it.type != "memory_interactive" }
            .sortedBy { it.id }
        if (stablePool.isEmpty()) return emptyList()
        val rng = kotlin.random.Random(seed)
        return stablePool.shuffled(rng)
            .take(count)
            .map { it.shuffledOptions(rng) }
    }

    fun getDailyChallengeQuestions(
        userAge: Int,
        initialDifficulty: DifficultyLevel,
        excludedSignatures: Set<String> = emptySet()
    ): List<Question> {
        ensureLoadedSync()
        return QuestionEngine.createDailyChallengeQuestions(
            userAge = userAge,
            initialDifficulty = initialDifficulty,
            staticPool = _domainQuestions,
            excludedSignatures = excludedSignatures
        )
    }

    fun getQuestionOfTheDay(userAge: Int): Question {
        ensureLoadedSync()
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
