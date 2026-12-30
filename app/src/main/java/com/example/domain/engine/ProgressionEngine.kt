package com.example.domain.engine

import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
import com.example.domain.model.AchievementRarity
import com.example.domain.model.CampaignLevelSpec
import com.example.domain.model.CognitiveAxisScore
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.LeagueTier
import com.example.domain.model.NeuralProfileSnapshot
import com.example.domain.model.PlayerLevelSpec
import com.example.domain.model.PlayerLevelStatus
import com.example.domain.model.QuizCategory
import kotlin.random.Random

/**
 * Pure, deterministic core game progression, XP, 10-level accuracy-gated ranking,
 * 6-league tiering, Time Warp curve, Friend Seed generator, and Neural Intelligence / Coach engine.
 */
object ProgressionEngine {

    const val LAST_SECOND_THRESHOLD_SEC = 3
    const val LAST_SECOND_SAVE_XP_BONUS = 15
    const val NEW_RECORD_XP_BONUS = 50
    const val BOSS_VICTORY_XP_BONUS = 150
    const val MAX_STREAK_XP_BONUS = 20

    val levels: List<PlayerLevelSpec> = listOf(
        PlayerLevelSpec(1, "المبتدئ", "بداية رحلة الذكاء والاستكشاف", "🐣", 0, 0, 0, 0xFF10B981),
        PlayerLevelSpec(2, "المستكشف", "خطوات واثقة نحو التميز", "🧭", 250, 45, 1, 0xFF06B6D4),
        PlayerLevelSpec(3, "الذكي", "سرعة بديهة وتفكير منظم", "💡", 600, 50, 3, 0xFF3B82F6),
        PlayerLevelSpec(4, "المتقدم", "قدرات تحليلية واستنتاج قوي", "⚡", 1100, 55, 5, 0xFF6366F1),
        PlayerLevelSpec(5, "المحترف", "إتقان عالٍ للمنطق والذاكرة", "🎯", 1800, 60, 8, 0xFF8B5CF6),
        PlayerLevelSpec(6, "العبقري", "عقلية حادة في حل الألغاز المعقدة", "🧠", 2800, 65, 12, 0xFFA855F7),
        PlayerLevelSpec(7, "النخبة", "صفوة المفكرين وأبطال التحديات", "💠", 4200, 70, 18, 0xFFEC4899),
        PlayerLevelSpec(8, "الأسطورة", "سجل استثنائي ودقة لافتة", "🔥", 6000, 75, 25, 0xFFF97316),
        PlayerLevelSpec(9, "العبقري الخارق", "أداء ذهني فائق الاتساق والسرعة", "🚀", 8500, 80, 35, 0xFFF59E0B),
        PlayerLevelSpec(10, "سيد العقول", "القمة العليا في اختبر ذكاءك", "👑", 12000, 85, 50, 0xFFEAB308)
    )

    /**
     * 10 Structured Playable Campaign Levels with genuine escalating difficulty,
     * clear passing accuracy requirements, star thresholds, and first-clear XP rewards.
     */
    val campaignLevels: List<CampaignLevelSpec> = listOf(
        CampaignLevelSpec(
            levelNumber = 1,
            titleAr = "بوابة المبتدئ",
            subtitleAr = "أساسيات المنطق والملاحظة السريعة",
            iconEmoji = "🐣",
            questionCount = 10,
            difficultyPlan = List(8) { DifficultyLevel.EASY } + List(2) { DifficultyLevel.MEDIUM },
            passThresholdPct = 60,
            firstClearXpBonus = 60,
            accentColorHex = 0xFF10B981
        ),
        CampaignLevelSpec(
            levelNumber = 2,
            titleAr = "طريق المستكشف",
            subtitleAr = "توسيع المعرفة واكتشاف الأنماط",
            iconEmoji = "🧭",
            questionCount = 10,
            difficultyPlan = List(5) { DifficultyLevel.EASY } + List(5) { DifficultyLevel.MEDIUM },
            passThresholdPct = 60,
            firstClearXpBonus = 80,
            accentColorHex = 0xFF06B6D4
        ),
        CampaignLevelSpec(
            levelNumber = 3,
            titleAr = "تحدي الذكي",
            subtitleAr = "حساب ذهني وتفكير منظم",
            iconEmoji = "💡",
            questionCount = 10,
            difficultyPlan = List(2) { DifficultyLevel.EASY } + List(7) { DifficultyLevel.MEDIUM } + listOf(DifficultyLevel.HARD),
            passThresholdPct = 60,
            firstClearXpBonus = 100,
            accentColorHex = 0xFF3B82F6
        ),
        CampaignLevelSpec(
            levelNumber = 4,
            titleAr = "مرحلة المتقدم",
            subtitleAr = "استنتاج منطقي وتحليل أعمق",
            iconEmoji = "⚡",
            questionCount = 10,
            difficultyPlan = List(5) { DifficultyLevel.MEDIUM } + List(5) { DifficultyLevel.HARD },
            passThresholdPct = 60,
            firstClearXpBonus = 120,
            accentColorHex = 0xFF6366F1
        ),
        CampaignLevelSpec(
            levelNumber = 5,
            titleAr = "اختبار المحترف",
            subtitleAr = "دقة أعلى عبر مجالات متنوعة",
            iconEmoji = "🎯",
            questionCount = 10,
            difficultyPlan = List(2) { DifficultyLevel.MEDIUM } + List(6) { DifficultyLevel.HARD } + List(2) { DifficultyLevel.EXPERT },
            passThresholdPct = 70,
            firstClearXpBonus = 150,
            accentColorHex = 0xFF8B5CF6
        ),
        CampaignLevelSpec(
            levelNumber = 6,
            titleAr = "ميدان العبقري",
            subtitleAr = "ألغاز ذكاء وروابط غير تقليدية",
            iconEmoji = "🧠",
            questionCount = 10,
            difficultyPlan = List(5) { DifficultyLevel.HARD } + List(5) { DifficultyLevel.EXPERT },
            passThresholdPct = 70,
            firstClearXpBonus = 180,
            accentColorHex = 0xFFA855F7
        ),
        CampaignLevelSpec(
            levelNumber = 7,
            titleAr = "برج النخبة",
            subtitleAr = "سرعة بديهة تحت تحدٍ عالٍ",
            iconEmoji = "💠",
            questionCount = 10,
            difficultyPlan = List(2) { DifficultyLevel.HARD } + List(6) { DifficultyLevel.EXPERT } + List(2) { DifficultyLevel.GENIUS },
            passThresholdPct = 70,
            firstClearXpBonus = 210,
            accentColorHex = 0xFFEC4899
        ),
        CampaignLevelSpec(
            levelNumber = 8,
            titleAr = "عرين الأسطورة",
            subtitleAr = "متتاليات معقدة ومسائل خبراء",
            iconEmoji = "🔥",
            questionCount = 10,
            difficultyPlan = List(5) { DifficultyLevel.EXPERT } + List(5) { DifficultyLevel.GENIUS },
            passThresholdPct = 70,
            firstClearXpBonus = 250,
            accentColorHex = 0xFFF97316
        ),
        CampaignLevelSpec(
            levelNumber = 9,
            titleAr = "قمة العبقري الخارق",
            subtitleAr = "اتساق ذهني فائق ودقة صارمة",
            iconEmoji = "🚀",
            questionCount = 10,
            difficultyPlan = List(2) { DifficultyLevel.EXPERT } + List(8) { DifficultyLevel.GENIUS },
            passThresholdPct = 80,
            firstClearXpBonus = 300,
            accentColorHex = 0xFFF59E0B
        ),
        CampaignLevelSpec(
            levelNumber = 10,
            titleAr = "تاج سيد العقول",
            subtitleAr = "التحدي النهائي الأعظم في اختبر ذكاءك",
            iconEmoji = "👑",
            questionCount = 10,
            difficultyPlan = List(10) { DifficultyLevel.GENIUS },
            passThresholdPct = 80,
            firstClearXpBonus = 400,
            accentColorHex = 0xFFEAB308
        )
    )

    fun getCampaignLevel(levelNumber: Int): CampaignLevelSpec? =
        campaignLevels.find { it.levelNumber == levelNumber }

    fun getNextCampaignLevel(currentLevelNumber: Int): CampaignLevelSpec? =
        campaignLevels.find { it.levelNumber == currentLevelNumber + 1 }

    fun isLevelPassed(percentage: Int, passThresholdPct: Int): Boolean =
        percentage >= passThresholdPct

    fun calculateLevelStars(percentage: Int, passThresholdPct: Int): Int = when {
        percentage < passThresholdPct -> 0
        percentage >= 90 -> 3
        percentage >= 75 -> 2
        else -> 1
    }

    val correctEncouragementsAr: List<String> = listOf(
        "مذهل! إجابة صحيحة.",
        "عبقري!",
        "أحسنت، واصل التقدم!",
        "أداء استثنائي!",
        "أنت تقترب من القمة!"
    )

    val wrongEncouragementsAr: List<String> = listOf(
        "حظاً سعيداً في المرة القادمة.",
        "لا تستسلم، حاول مجدداً.",
        "التعلم يبدأ من المحاولة.",
        "اقتربت، حاول مرة أخرى."
    )

    fun pickEncouragement(isCorrect: Boolean, seedIndex: Int): String {
        val list = if (isCorrect) correctEncouragementsAr else wrongEncouragementsAr
        return list[Math.floorMod(seedIndex, list.size)]
    }

    /**
     * Accuracy-gated 10-level evaluation:
     * Reaching a higher level requires meeting XP, minimum overall accuracy, AND completed quizzes.
     */
    fun computeLevelStatus(
        xp: Int,
        totalCorrect: Int,
        totalAnswered: Int,
        quizzesCompleted: Int
    ): PlayerLevelStatus {
        val safeXp = xp.coerceAtLeast(0)
        val accuracyPct = if (totalAnswered > 0) {
            ((totalCorrect.toDouble() / totalAnswered.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0

        var achieved = levels.first()
        for (spec in levels) {
            if (safeXp >= spec.requiredXp && accuracyPct >= spec.minAccuracyPct && quizzesCompleted >= spec.minQuizzes) {
                achieved = spec
            } else {
                break
            }
        }

        val next = levels.getOrNull(achieved.level) // 1-indexed level -> next index in 0-indexed list
        val fraction = if (next == null) {
            1f
        } else {
            val span = (next.requiredXp - achieved.requiredXp).coerceAtLeast(1)
            ((safeXp - achieved.requiredXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        return PlayerLevelStatus(
            current = achieved,
            next = next,
            xpProgressFraction = fraction,
            currentXp = safeXp,
            currentAccuracyPct = accuracyPct,
            currentQuizzes = quizzesCompleted,
            meetsNextXp = next == null || safeXp >= next.requiredXp,
            meetsNextAccuracy = next == null || accuracyPct >= next.minAccuracyPct,
            meetsNextQuizzes = next == null || quizzesCompleted >= next.minQuizzes
        )
    }

    fun getLevelSpec(level: Int): PlayerLevelSpec {
        return levels.find { it.level == level } ?: levels.first()
    }

    /**
     * Balanced XP calculation per answered question:
     * Accuracy & difficulty matter most; speed adds bounded bonus; streak adds capped combo XP;
     * Last Second Save (1..3s left) grants a thrilling +15 XP bonus.
     */
    fun calculateQuestionXp(
        isCorrect: Boolean,
        difficulty: DifficultyLevel,
        remainingSeconds: Int,
        totalSeconds: Int,
        isPracticeMode: Boolean,
        newAnswerStreak: Int
    ): Pair<Int, Boolean> {
        if (!isCorrect) return 0 to false
        val baseXp = when (difficulty) {
            DifficultyLevel.EASY -> 12
            DifficultyLevel.MEDIUM -> 18
            DifficultyLevel.HARD -> 26
            DifficultyLevel.EXPERT -> 34
            DifficultyLevel.GENIUS -> 44
        }
        val speedXp = if (!isPracticeMode && totalSeconds > 0) {
            val ratio = (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
            (baseXp * 0.25f * ratio).toInt()
        } else 0
        val streakBonus = calculateStreakXpBonus(newAnswerStreak)
        val isLastSecondSave = !isPracticeMode && totalSeconds >= 7 && remainingSeconds in 1..LAST_SECOND_THRESHOLD_SEC
        val lastSecondXp = if (isLastSecondSave) LAST_SECOND_SAVE_XP_BONUS else 0
        return (baseXp + speedXp + streakBonus + lastSecondXp) to isLastSecondSave
    }

    fun calculateStreakXpBonus(answerStreak: Int): Int {
        val raw = when {
            answerStreak >= 20 -> 20
            answerStreak >= 10 -> 15
            answerStreak >= 5 -> 10
            answerStreak >= 3 -> 5
            else -> 0
        }
        return raw.coerceAtMost(MAX_STREAK_XP_BONUS)
    }

    fun streakMilestoneLabel(answerStreak: Int): String? = when (answerStreak) {
        3 -> "🔥 سلسلة رائعة! 3 إجابات متتالية (+5 XP)"
        5 -> "⚡ اشتعال ذهني! 5 إجابات متتالية (+10 XP)"
        10 -> "🚀 تفوق ساحق! 10 إجابات متتالية (+15 XP)"
        20 -> "👑 أسطورة التركيز! 20 إجابة متتالية (+20 XP)"
        else -> null
    }

    /**
     * Time Warp shrinking timer curve across a 10-question session:
     * 20s -> 15s -> 10s -> 7s
     */
    fun timeWarpSecondsForIndex(index: Int): Int = when {
        index <= 1 -> 20
        index <= 4 -> 15
        index <= 7 -> 10
        else -> 7
    }

    /**
     * Boss Battle (معركة العقل) escalating 4-stage plan across 8 questions:
     * Stage 1 (Q0-Q1): MEDIUM, Stage 2 (Q2-Q3): HARD, Stage 3 (Q4-Q5): EXPERT, Final Boss (Q6-Q7): GENIUS
     */
    val bossBattleDifficultyPlan: List<DifficultyLevel> = listOf(
        DifficultyLevel.MEDIUM, DifficultyLevel.MEDIUM,
        DifficultyLevel.HARD, DifficultyLevel.HARD,
        DifficultyLevel.EXPERT, DifficultyLevel.EXPERT,
        DifficultyLevel.GENIUS, DifficultyLevel.GENIUS
    )

    fun bossStageInfo(index: Int): Pair<Int, String> = when {
        index <= 1 -> 1 to "المرحلة ١: بوابة التحدي"
        index <= 3 -> 2 to "المرحلة ٢: اختبار المنطق"
        index <= 5 -> 3 to "المرحلة ٣: حارس النخبة"
        else -> 4 to "المواجهة النهائية: الزعيم الأسطوري 🐉"
    }

    fun computeLeague(xp: Int, totalCorrect: Int, totalAnswered: Int): LeagueTier {
        val accuracyPct = if (totalAnswered > 0) {
            ((totalCorrect.toDouble() / totalAnswered.toDouble()) * 100.0).toInt()
        } else 0
        var tier = LeagueTier.BRONZE
        for (candidate in LeagueTier.entries) {
            if (xp >= candidate.minXp && accuracyPct >= candidate.minAccuracyPct) {
                tier = candidate
            }
        }
        return tier
    }

    fun achievementRarity(id: String): AchievementRarity = when (id) {
        "first_quiz", "ten_correct", "first_record" -> AchievementRarity.COMMON
        "speed_demon", "daily_master", "accuracy_90", "last_second_hero" -> AchievementRarity.RARE
        "perfect_score", "streak_3", "genius_level", "hundred_correct", "daily_7", "pro_tier" -> AchievementRarity.EPIC
        "scholar_1000", "boss_slayer", "elite_league" -> AchievementRarity.LEGENDARY
        else -> AchievementRarity.COMMON
    }

    /**
     * Deterministic Friend Seed Code (6 alphanumeric chars, e.g. IQ-7K4M2P).
     * Any two devices using the same code generate the exact same 10-question sequence offline!
     */
    private const val SEED_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generateFriendChallengeCode(random: Random = Random.Default): String {
        val body = buildString(6) {
            repeat(6) { append(SEED_ALPHABET[random.nextInt(SEED_ALPHABET.length)]) }
        }
        return "IQ-$body"
    }

    fun normalizeChallengeCode(raw: String): String? {
        val cleaned = raw.uppercase()
            .replace("IQ-", "")
            .replace("[^A-Z0-9]".toRegex(), "")
        if (cleaned.length < 4) return null
        return "IQ-${cleaned.take(6)}"
    }

    fun seedFromCode(code: String): Long {
        var h = 1125899906842597L
        for (ch in code.uppercase()) {
            h = 31L * h + ch.code.toLong()
        }
        return h
    }

    /**
     * Computes 7-Axis Neural Intelligence Profile + Brain Evolution energies +
     * Intelligence Signature + Local Offline Brain Coach recommendation
     * strictly from real local database history (no clinical IQ claims).
     */
    fun buildNeuralProfile(
        profile: UserProfileEntity,
        history: List<QuizHistoryEntity>,
        mistakesCount: Int
    ): NeuralProfileSnapshot {
        val totalQ = profile.totalQuestionsAnswered
        val overallAcc = if (totalQ > 0) {
            (profile.correctAnswersCount.toFloat() / totalQ.toFloat()).coerceIn(0.15f, 1f)
        } else 0.45f

        fun categoryAccuracy(vararg keywords: String): Float {
            val matched = history.filter { h -> keywords.any { k -> h.categoryName.contains(k) } }
            val qSum = matched.sumOf { it.totalQuestions }
            val cSum = matched.sumOf { it.correctCount }
            return if (qSum >= 3) (cSum.toFloat() / qSum.toFloat()).coerceIn(0.20f, 1f)
            else (overallAcc * 0.92f).coerceIn(0.25f, 0.95f)
        }

        val memoryScore = if (history.any { it.categoryName.contains("الذاكرة") }) {
            categoryAccuracy("الذاكرة")
        } else {
            val base = 0.45f + (profile.quizzesCompleted.coerceAtMost(20) * 0.02f)
            (base - (mistakesCount.coerceAtMost(10) * 0.02f)).coerceIn(0.30f, 0.96f)
        }

        val speedScore = when {
            history.isNotEmpty() -> {
                val avgSecPerQ = history.take(15).mapNotNull { h ->
                    if (h.totalQuestions > 0) h.timeSpentSeconds.toFloat() / h.totalQuestions.toFloat() else null
                }.average().toFloat().takeIf { !it.isNaN() } ?: 10f
                when {
                    avgSecPerQ <= 3.5f -> 0.95f
                    avgSecPerQ <= 5.5f -> 0.85f
                    avgSecPerQ <= 8.5f -> 0.72f
                    avgSecPerQ <= 12f -> 0.60f
                    else -> 0.48f
                }
            }
            profile.bestScore >= 120 -> 0.80f
            else -> 0.45f
        }

        val logicScore = categoryAccuracy("ذكاء", "منطق", "شامل")
        val mathScore = categoryAccuracy("رياضيات", "حساب")
        val visualSpatialScore = ((logicScore * 0.55f) + (memoryScore * 0.45f)).coerceIn(0.25f, 0.98f)
        val patternScore = ((logicScore * 0.6f) + (mathScore * 0.4f)).coerceIn(0.25f, 0.98f)
        val focusScore = (0.35f + (profile.currentStreakDays.coerceAtMost(10) * 0.055f) + (overallAcc * 0.15f))
            .coerceIn(0.35f, 0.98f)

        val axes = listOf(
            CognitiveAxisScore("memory", "الذاكرة", "🧩", memoryScore, (memoryScore * 100).toInt(), 0xFF8B5CF6),
            CognitiveAxisScore("speed", "سرعة الاستجابة", "⚡", speedScore, (speedScore * 100).toInt(), 0xFFF59E0B),
            CognitiveAxisScore("logic", "الاستنتاج المنطقي", "🧠", logicScore, (logicScore * 100).toInt(), 0xFF3B82F6),
            CognitiveAxisScore("math", "التفكير الرياضي", "🔢", mathScore, (mathScore * 100).toInt(), 0xFF06B6D4),
            CognitiveAxisScore("spatial", "الذكاء البصري", "🔷", visualSpatialScore, (visualSpatialScore * 100).toInt(), 0xFF14B8A6),
            CognitiveAxisScore("patterns", "الأنماط", "✨", patternScore, (patternScore * 100).toInt(), 0xFFEC4899),
            CognitiveAxisScore("focus", "التركيز والثبات", "🔥", focusScore, (focusScore * 100).toInt(), 0xFF10B981)
        )

        val avgRatio = axes.map { it.ratio }.average().toFloat()
        val bpi = 85 + (avgRatio * 40).toInt()
        val (rankTitle, rankEmoji) = when {
            bpi >= 120 -> "أداء تدريبي فائق" to "🚀"
            bpi >= 110 -> "مفكر تحليلي متقدم" to "🧠"
            bpi >= 100 -> "عقل متوقد ونشط" to "💡"
            else -> "طاقة ذهنية صاعدة" to "🌱"
        }

        val confidence = when {
            totalQ >= 100 -> "ثقة عالية"
            totalQ >= 30 -> "ثقة متوسطة"
            totalQ > 0 -> "عينة أولية"
            else -> "ابدأ أول اختبار"
        }

        val strongest = axes.maxBy { it.ratio }
        val weakest = axes.minBy { it.ratio }

        val recommendedCat = when (weakest.id) {
            "memory", "spatial" -> QuizCategory.MEMORY
            "math" -> QuizCategory.MATH
            "logic", "patterns" -> QuizCategory.INTELLIGENCE
            "speed" -> QuizCategory.COMPREHENSIVE
            else -> QuizCategory.SCIENCE
        }

        val signatureTitle = when (strongest.id) {
            "speed" -> "بصمة البديهة الخاطفة ⚡"
            "memory" -> "بصمة الذاكرة الفوتوغرافية 🧩"
            "logic", "patterns" -> "بصمة المحلل الاستراتيجي 🧠"
            "math" -> "بصمة العقل الرياضي 🔢"
            "focus" -> "بصمة التركيز الفولاذي 🔥"
            else -> "بصمة المفكر المتوازن ✨"
        }

        val signatureSummary = if (totalQ == 0) {
            "أكمل أول اختبار لبناء بصمتك الإدراكية وتنشيط مناطق خريطة تطور العقل."
        } else {
            "نقطة قوتك الأبرز هي «${strongest.titleAr}» (${strongest.percent}٪)، وأفضل فرصة للتطور حالياً هي «${weakest.titleAr}» (${weakest.percent}٪)."
        }

        val weeklyTip = when {
            mistakesCount >= 5 -> "خطة الأسبوع: ابدأ بمراجعة $mistakesCount أخطاء سابقة، ثم العب جلستين في قسم «${recommendedCat.titleAr}»."
            weakest.id == "speed" -> "خطة الأسبوع: جرّب جلستين من «ومضات الاسترجاع 7ث» أو «تقلّص الزمن» لرفع سرعة الاستجابة."
            weakest.id == "memory" -> "خطة الأسبوع: خصص 5 دقائق يومياً لقسم «تحدي الذاكرة» لتقوية الذاكرة العاملة."
            else -> "خطة الأسبوع: حافظ على التحدي اليومي وخُض «معركة العقل (الزعيم)» مع تدريب في «${recommendedCat.titleAr}»."
        }

        return NeuralProfileSnapshot(
            axes = axes,
            brainPowerIndex = bpi,
            rankTitleAr = rankTitle,
            rankEmoji = rankEmoji,
            sampleSizeQuestions = totalQ,
            confidenceLabelAr = confidence,
            signatureTitleAr = signatureTitle,
            signatureSummaryAr = signatureSummary,
            topStrengthAr = "${strongest.iconEmoji} ${strongest.titleAr} (${strongest.percent}٪)",
            focusAreaAr = "${weakest.iconEmoji} ${weakest.titleAr} (${weakest.percent}٪)",
            recommendedCategory = recommendedCat,
            weeklyTrainingTipAr = weeklyTip
        )
    }
}
