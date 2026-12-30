package com.example.domain.model

enum class QuizCategory(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val iconEmoji: String,
    val lightColor: Long,
    val darkColor: Long
) {
    INTELLIGENCE(
        id = "intelligence",
        titleAr = "ذكاء ومنطق",
        descriptionAr = "ألغاز بصرية، أنماط، واستنتاجات ذكية",
        iconEmoji = "🧠",
        lightColor = 0xFF6366F1,
        darkColor = 0xFF818CF8
    ),
    RELIGION(
        id = "religion",
        titleAr = "إسلاميات ودين",
        descriptionAr = "القرآن، السيرة النبوية، والأخلاق الفاضلة",
        iconEmoji = "🕌",
        lightColor = 0xFF10B981,
        darkColor = 0xFF34D399
    ),
    MATH(
        id = "math",
        titleAr = "رياضيات وحساب",
        descriptionAr = "عمليات، ألغاز أرقام، وتفكير رياضي",
        iconEmoji = "🔢",
        lightColor = 0xFFF59E0B,
        darkColor = 0xFFFBBF24
    ),
    SCIENCE(
        id = "science",
        titleAr = "علوم واكتشافات",
        descriptionAr = "الفضاء، جسم الإنسان، والفيزياء الممتعة",
        iconEmoji = "🔬",
        lightColor = 0xFF06B6D4,
        darkColor = 0xFF22D3EE
    ),
    GENERAL(
        id = "general",
        titleAr = "معلومات عامة",
        descriptionAr = "ثقافة متنوعة ومعارف من حول العالم",
        iconEmoji = "🌍",
        lightColor = 0xFF8B5CF6,
        darkColor = 0xFFA78BFA
    ),
    HISTORY(
        id = "history",
        titleAr = "تاريخ وحضارات",
        descriptionAr = "أحداث تاريخية وقصص الشعوب القديمة",
        iconEmoji = "📜",
        lightColor = 0xFFD97706,
        darkColor = 0xFFF59E0B
    ),
    GEOGRAPHY(
        id = "geography",
        titleAr = "جغرافيا وعواصم",
        descriptionAr = "خرائط، بحار، عواصم، ومعالم كبرى",
        iconEmoji = "🗺️",
        lightColor = 0xFF14B8A6,
        darkColor = 0xFF2DD4BF
    ),
    ARABIC_LANG(
        id = "arabic_lang",
        titleAr = "لغة عربية وأدب",
        descriptionAr = "معاني الكلمات، أضداد، وشعر وبلاغة",
        iconEmoji = "📖",
        lightColor = 0xFFEC4899,
        darkColor = 0xFFF472B6
    ),
    MEMORY(
        id = "memory",
        titleAr = "تحدي الذاكرة",
        descriptionAr = "تذكر الأنماط، الألوان، الكلمات، والأرقام",
        iconEmoji = "🧩",
        lightColor = 0xFF8B5CF6,
        darkColor = 0xFFA78BFA
    ),
    COMPREHENSIVE(
        id = "comprehensive",
        titleAr = "اختبار شامل",
        descriptionAr = "تحدي منوع يخلط جميع المجالات بذكاء",
        iconEmoji = "✨",
        lightColor = 0xFF3B82F6,
        darkColor = 0xFF60A5FA
    );

    companion object {
        fun fromId(id: String): QuizCategory =
            entries.find { it.id == id } ?: COMPREHENSIVE
    }
}

/**
 * 5-Tier Real Difficulty Progression:
 * EASY -> MEDIUM -> HARD -> EXPERT -> GENIUS (Master)
 * Enum names EASY/MEDIUM/HARD/GENIUS remain preserved for Room & backup compatibility.
 */
enum class DifficultyLevel(
    val titleAr: String,
    val iconEmoji: String,
    val basePoints: Int,
    val timeLimitSeconds: Int,
    val colorHex: Long
) {
    EASY(
        titleAr = "سهل",
        iconEmoji = "🟢",
        basePoints = 10,
        timeLimitSeconds = 30,
        colorHex = 0xFF10B981
    ),
    MEDIUM(
        titleAr = "متوسط",
        iconEmoji = "🟡",
        basePoints = 20,
        timeLimitSeconds = 30,
        colorHex = 0xFFF59E0B
    ),
    HARD(
        titleAr = "صعب",
        iconEmoji = "🟠",
        basePoints = 30,
        timeLimitSeconds = 40,
        colorHex = 0xFFF97316
    ),
    EXPERT(
        titleAr = "خبير",
        iconEmoji = "🟣",
        basePoints = 40,
        timeLimitSeconds = 50,
        colorHex = 0xFF8B5CF6
    ),
    GENIUS(
        titleAr = "للعباقرة",
        iconEmoji = "🔴",
        basePoints = 50,
        timeLimitSeconds = 60,
        colorHex = 0xFFEF4444
    );

    fun nextLevel(): DifficultyLevel = when (this) {
        EASY -> MEDIUM
        MEDIUM -> HARD
        HARD -> EXPERT
        EXPERT -> GENIUS
        GENIUS -> GENIUS
    }

    fun prevLevel(): DifficultyLevel = when (this) {
        GENIUS -> EXPERT
        EXPERT -> HARD
        HARD -> MEDIUM
        MEDIUM -> EASY
        EASY -> EASY
    }
}

enum class QuizGameMode(val titleAr: String, val iconEmoji: String) {
    STANDARD("اختبار قياسي", "✨"),
    LEVEL_CAMPAIGN("رحلة المستويات", "🗺️"),
    DAILY_CHALLENGE("التحدي اليومي", "🎯"),
    PRACTICE("التدريب الهادئ", "🧘"),
    BLITZ("ومضات الاسترجاع الفائق", "⚡"),
    BOSS_BATTLE("معركة العقل (الزعيم)", "🐉"),
    TIME_WARP("تحدي تقلّص الزمن", "⏳"),
    MISTAKES_REVIEW("مراجعة الأخطاء", "🎯"),
    FAVORITES_REVIEW("الأسئلة المفضلة", "⭐"),
    FRIEND_SEED("تحدي صديق مشترك", "🤝")
}

data class CampaignLevelSpec(
    val levelNumber: Int,
    val titleAr: String,
    val subtitleAr: String,
    val iconEmoji: String,
    val questionCount: Int,
    val difficultyPlan: List<DifficultyLevel>,
    val passThresholdPct: Int,
    val firstClearXpBonus: Int,
    val accentColorHex: Long
)

data class LevelCompletionOutcome(
    val levelNumber: Int,
    val levelTitleAr: String,
    val passed: Boolean,
    val starsEarned: Int,
    val percentage: Int,
    val passThresholdPct: Int,
    val nextLevelNumber: Int?,
    val nextLevelTitleAr: String?,
    val newlyUnlockedNextLevel: Boolean,
    val nextLevelIsUnlocked: Boolean,
    val firstClearBonusXp: Int,
    val isFinalLevel: Boolean
)

enum class AchievementRarity(
    val titleAr: String,
    val colorHex: Long
) {
    COMMON("عادي", 0xFF10B981),
    RARE("نادر", 0xFF3B82F6),
    EPIC("ملحمي", 0xFF8B5CF6),
    LEGENDARY("أسطوري", 0xFFF59E0B)
}

enum class LeagueTier(
    val id: String,
    val titleAr: String,
    val iconEmoji: String,
    val minXp: Int,
    val minAccuracyPct: Int,
    val colorHex: Long,
    val rewardDescAr: String
) {
    BRONZE(
        id = "bronze",
        titleAr = "الدوري البرونزي",
        iconEmoji = "🥉",
        minXp = 0,
        minAccuracyPct = 0,
        colorHex = 0xFFCD7F32,
        rewardDescAr = "بوابة التحدي والانطلاق"
    ),
    SILVER(
        id = "silver",
        titleAr = "الدوري الفضي",
        iconEmoji = "🥈",
        minXp = 600,
        minAccuracyPct = 50,
        colorHex = 0xFF94A3B8,
        rewardDescAr = "شارة فضية + مكافأة صعود"
    ),
    GOLD(
        id = "gold",
        titleAr = "الدوري الذهبي",
        iconEmoji = "🥇",
        minXp = 1800,
        minAccuracyPct = 60,
        colorHex = 0xFFF59E0B,
        rewardDescAr = "تاج ذهبي + لقب منافس متقدم"
    ),
    PLATINUM(
        id = "platinum",
        titleAr = "الدوري البلاتيني",
        iconEmoji = "💠",
        minXp = 4000,
        minAccuracyPct = 68,
        colorHex = 0xFF06B6D4,
        rewardDescAr = "إطار بلاتيني لامع"
    ),
    DIAMOND(
        id = "diamond",
        titleAr = "الدوري الماسي",
        iconEmoji = "💎",
        minXp = 7500,
        minAccuracyPct = 75,
        colorHex = 0xFF3B82F6,
        rewardDescAr = "وسام ماسي نادر"
    ),
    ELITE(
        id = "elite",
        titleAr = "دوري النخبة",
        iconEmoji = "👑",
        minXp = 12000,
        minAccuracyPct = 82,
        colorHex = 0xFF8B5CF6,
        rewardDescAr = "قاعة أساطير العقول + التاج الملكي"
    );

    fun nextLeague(): LeagueTier? = entries.getOrNull(ordinal + 1)

    companion object {
        fun fromId(id: String): LeagueTier = entries.find { it.id == id } ?: BRONZE
    }
}

data class PlayerLevelSpec(
    val level: Int,
    val nameAr: String,
    val subtitleAr: String,
    val iconEmoji: String,
    val requiredXp: Int,
    val minAccuracyPct: Int,
    val minQuizzes: Int,
    val colorHex: Long
)

data class PlayerLevelStatus(
    val current: PlayerLevelSpec,
    val next: PlayerLevelSpec?,
    val xpProgressFraction: Float,
    val currentXp: Int,
    val currentAccuracyPct: Int,
    val currentQuizzes: Int,
    val meetsNextXp: Boolean,
    val meetsNextAccuracy: Boolean,
    val meetsNextQuizzes: Boolean
)

data class CognitiveAxisScore(
    val id: String,
    val titleAr: String,
    val iconEmoji: String,
    val ratio: Float,
    val percent: Int,
    val colorHex: Long
)

data class NeuralProfileSnapshot(
    val axes: List<CognitiveAxisScore>,
    val brainPowerIndex: Int,
    val rankTitleAr: String,
    val rankEmoji: String,
    val sampleSizeQuestions: Int,
    val confidenceLabelAr: String,
    val signatureTitleAr: String,
    val signatureSummaryAr: String,
    val topStrengthAr: String,
    val focusAreaAr: String,
    val recommendedCategory: QuizCategory,
    val weeklyTrainingTipAr: String
)

enum class AgeGroupTier(
    val levelNumber: Int,
    val titleAr: String,
    val subtitleAr: String,
    val iconEmoji: String,
    val minAge: Int,
    val maxAge: Int,
    val badgeColor: Long
) {
    JUNIOR(
        levelNumber = 1,
        titleAr = "المبتدئون الصغار",
        subtitleAr = "من 5 إلى 7 سنوات",
        iconEmoji = "🐣",
        minAge = 5,
        maxAge = 7,
        badgeColor = 0xFF10B981
    ),
    YOUNG(
        levelNumber = 2,
        titleAr = "المبتدئون الأذكياء",
        subtitleAr = "من 8 إلى 10 سنوات",
        iconEmoji = "⭐",
        minAge = 8,
        maxAge = 10,
        badgeColor = 0xFFF59E0B
    ),
    INTERMEDIATE(
        levelNumber = 3,
        titleAr = "المستوى المتوسط",
        subtitleAr = "من 11 إلى 13 سنة",
        iconEmoji = "🧠",
        minAge = 11,
        maxAge = 13,
        badgeColor = 0xFF6366F1
    ),
    ADVANCED(
        levelNumber = 4,
        titleAr = "المستوى المتقدم",
        subtitleAr = "من 14 إلى 17 سنة",
        iconEmoji = "🔥",
        minAge = 14,
        maxAge = 17,
        badgeColor = 0xFFEC4899
    ),
    GENIUS(
        levelNumber = 5,
        titleAr = "مستوى العباقرة",
        subtitleAr = "18 سنة فما فوق",
        iconEmoji = "🏆",
        minAge = 18,
        maxAge = 120,
        badgeColor = 0xFF8B5CF6
    );

    companion object {
        fun fromAge(age: Int): AgeGroupTier {
            return when {
                age <= 7 -> JUNIOR
                age in 8..10 -> YOUNG
                age in 11..13 -> INTERMEDIATE
                age in 14..17 -> ADVANCED
                else -> GENIUS
            }
        }

        fun fromLevel(level: Int): AgeGroupTier {
            return entries.find { it.levelNumber == level } ?: INTERMEDIATE
        }
    }
}

data class MemoryChallengeData(
    val memoryType: String, // "sequence", "number", "word", "position", "color"
    val itemsToMemorize: List<String>,
    val displayDurationSeconds: Int = 4,
    val promptQuestion: String,
    val gridPositionIndex: Int = -1
)

data class Question(
    val id: String,
    val questionText: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val category: QuizCategory,
    val difficulty: DifficultyLevel,
    val minAge: Int,
    val maxAge: Int,
    val subCategory: String = "",
    val type: String = "multiple_choice", // "multiple_choice" or "memory_interactive"
    val source: String = "fixed", // "fixed" or "generated"
    val memoryChallenge: MemoryChallengeData? = null
) {
    fun shuffledOptions(random: kotlin.random.Random = kotlin.random.Random.Default): Question {
        if (options.size <= 1) return this
        val indexedOptions = options.mapIndexed { idx, text -> idx to text }
        val shuffled = indexedOptions.shuffled(random)
        val newCorrectIndex = shuffled.indexOfFirst { it.first == correctIndex }
        return this.copy(
            options = shuffled.map { it.second },
            correctIndex = if (newCorrectIndex >= 0) newCorrectIndex else 0
        )
    }
}

data class QuestionAnswerResult(
    val question: Question,
    val selectedIndex: Int,
    val isCorrect: Boolean,
    val timeSpentSeconds: Int,
    val basePoints: Int,
    val speedBonus: Int,
    val difficultyAtTime: DifficultyLevel,
    val xpEarned: Int = 0,
    val isLastSecondSave: Boolean = false
) {
    val totalPoints: Int get() = if (isCorrect) basePoints + speedBonus else 0
}

data class QuizEvaluation(
    val ratingEmoji: String,
    val ratingTitle: String,
    val motivationalMessage: String,
    val percentage: Int
) {
    companion object {
        fun calculate(correctCount: Int, totalCount: Int): QuizEvaluation {
            val percentage = if (totalCount > 0) ((correctCount.toDouble() / totalCount) * 100).toInt() else 0
            return when {
                percentage >= 90 -> QuizEvaluation(
                    ratingEmoji = "🏆",
                    ratingTitle = "عبقري استثنائي!",
                    motivationalMessage = "أداء مذهل وذكاء خارق! لقد أثبت أنك تستحق لقب العبقري عن جدارة.",
                    percentage = percentage
                )
                percentage >= 75 -> QuizEvaluation(
                    ratingEmoji = "🔥",
                    ratingTitle = "ممتاز جدًا!",
                    motivationalMessage = "نتيجة رائعة تدل على تركيز عالٍ وسرعة بديهة ممتازة. استمر في التميز!",
                    percentage = percentage
                )
                percentage >= 60 -> QuizEvaluation(
                    ratingEmoji = "⭐",
                    ratingTitle = "جيد جدًا!",
                    motivationalMessage = "أداء جيد جدًا ومعلومات قوية، ومع المزيد من التمرين ستصل إلى القمة.",
                    percentage = percentage
                )
                percentage >= 40 -> QuizEvaluation(
                    ratingEmoji = "👍",
                    ratingTitle = "جيد، حاول مجددًا!",
                    motivationalMessage = "بداية طيبة ومحاولة جيدة. يمكنك تحقيق نتيجة أعلى مع بعض التركيز.",
                    percentage = percentage
                )
                else -> QuizEvaluation(
                    ratingEmoji = "💪",
                    ratingTitle = "لا تستسلم!",
                    motivationalMessage = "كل خطأ هو فرصة لتعلم معلومة جديدة ومفيدة. كرر المحاولة وستفاجئ نفسك!",
                    percentage = percentage
                )
            }
        }
    }
}
