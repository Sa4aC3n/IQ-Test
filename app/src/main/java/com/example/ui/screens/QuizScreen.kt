package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.Question
import com.example.ui.MemoryPhase
import com.example.ui.QuizSessionState
import com.example.ui.components.CircularCountdownTimer
import com.example.ui.components.FireworksOverlay
import com.example.ui.theme.AppIcons
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedContainer
import com.example.ui.theme.ErrorRedContainerDark
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LastSecondCrimson
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.SuccessGreenContainerDark

@Composable
fun QuizScreen(
    quizState: QuizSessionState,
    favoriteQuestionIds: Set<String> = emptySet(),
    onSubmitAnswer: (optionIndex: Int) -> Unit,
    onNextQuestion: () -> Unit,
    onExitQuiz: () -> Unit,
    onSkipMemorization: () -> Unit = {},
    onToggleFavorite: (Question) -> Unit = {},
    onUseHint: () -> Unit = {},
    onPauseQuiz: () -> Unit = {},
    onResumeQuiz: () -> Unit = {},
    onDismissBossIntro: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    var showExitDialog by remember { mutableStateOf(false) }
    var showZoomDialog by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val successBg = if (isDark) SuccessGreenContainerDark else SuccessGreenContainer
    val successText = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
    val errorBg = if (isDark) ErrorRedContainerDark else ErrorRedContainer
    val errorText = if (isDark) Color(0xFFFECACA) else Color(0xFF991B1B)

    val isLastSecondAtmosphere = !quizState.isPracticeMode &&
        !quizState.isPaused &&
        !quizState.isAnswerSubmitted &&
        quizState.memoryPhase != MemoryPhase.MEMORIZING &&
        quizState.remainingTimeSeconds in 1..ProgressionEngine.LAST_SECOND_THRESHOLD_SEC

    LaunchedEffect(quizState.currentIndex, quizState.memoryPhase) {
        scrollState.scrollTo(0)
    }

    BackHandler {
        if (quizState.isPaused) {
            onResumeQuiz()
        } else {
            showExitDialog = true
        }
    }

    // Skippable Cinematic Boss Intro Dialog
    if (quizState.showBossIntro) {
        AlertDialog(
            onDismissRequest = onDismissBossIntro,
            title = {
                Text(
                    text = "🐉 معركة العقل — مواجهة الزعيم",
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "استعد لمواجهة ٤ مراحل متصاعدة الصعوبة (متوسط ← صعب ← خبير ← عبقري) عبر ٨ أسئلة بوقت محدود.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "🏆 شرط الانتصار: ٦ إجابات صحيحة على الأقل • مكافأة الفوز: +${ProgressionEngine.BOSS_VICTORY_XP_BONUS} XP ووسام قاهر الزعماء!",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissBossIntro,
                    modifier = Modifier.testTag("boss_intro_start_button")
                ) {
                    Text("ابدأ المواجهة ⚔️", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBossIntro) {
                    Text("تخطي المقدمة")
                }
            }
        )
    }

    // Pause Dialog (freezes monotonic timer accurately)
    if (quizState.isPaused) {
        AlertDialog(
            onDismissRequest = onResumeQuiz,
            title = { Text("⏸️ تم إيقاف الاختبار مؤقتاً", fontWeight = FontWeight.Bold) },
            text = { Text("العداد الزمني متوقف الآن ولن يُحتسب عليك أي وقت إضافي. يمكنك استئناف اللعب أو حفظ الجلسة والعودة للرئيسية.") },
            confirmButton = {
                Button(
                    onClick = onResumeQuiz,
                    modifier = Modifier.testTag("resume_paused_quiz_button")
                ) {
                    Text("استئناف اللعب ▶️", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onResumeQuiz()
                    onExitQuiz()
                }) {
                    Text("حفظ والخروج")
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("إنهاء الاختبار؟", fontWeight = FontWeight.Bold) },
            text = { Text("هل تريد مغادرة الاختبار الحالي؟ يمكنك استكمال الجلسة لاحقاً من الشاشة الرئيسية.") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onExitQuiz()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("نعم، خروج")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("متابعة اللعب")
                }
            }
        )
    }

    val currentQuestion = quizState.questions.getOrNull(quizState.currentIndex)

    if (currentQuestion == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("جاري تحضير الأسئلة...")
        }
        return
    }

    if (showZoomDialog) {
        AlertDialog(
            onDismissRequest = { showZoomDialog = false },
            title = { Text("🔍 عرض السؤال بخط مكبّر", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = currentQuestion.questionText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 36.sp
                    ),
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(onClick = { showZoomDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    val optionLetters = listOf("أ", "ب", "ج", "د")
    val isFavorite = favoriteQuestionIds.contains(currentQuestion.id)
    val canUseHint = !quizState.isAnswerSubmitted &&
        !quizState.isPaused &&
        quizState.memoryPhase != MemoryPhase.MEMORIZING &&
        quizState.hintsRemaining > 0 &&
        quizState.eliminatedOptionIndices.isEmpty() &&
        currentQuestion.options.size >= 4
    val progressFraction = if (quizState.questions.isNotEmpty()) {
        (quizState.currentIndex + 1).toFloat() / quizState.questions.size.toFloat()
    } else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    // Row 1: Back, Pause, Title, Favorite, Score Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = { showExitDialog = true },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("quiz_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "خروج",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (!quizState.isPracticeMode) {
                                IconButton(
                                    onClick = onPauseQuiz,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("quiz_pause_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Pause,
                                        contentDescription = "إيقاف مؤقت",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = if (quizState.levelTitleAr.isNotBlank()) {
                                    "${if (quizState.activeLevelNumber != null) "🗺️" else quizState.category.iconEmoji} ${quizState.levelTitleAr}"
                                } else {
                                    "${quizState.category.iconEmoji} ${quizState.category.titleAr}"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { onToggleFavorite(currentQuestion) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("quiz_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                                    contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                    tint = if (isFavorite) GoldYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = GoldYellow,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.size(3.dp))
                                    Text(
                                        text = "${quizState.totalScoreAccumulated}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Row 2: Question index, Streak combo, 50/50 Hint, Difficulty Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "السؤال ${quizState.currentIndex + 1}/${quizState.questions.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (quizState.answerStreak >= 2) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GoldYellow.copy(alpha = 0.22f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "🔥 ×${quizState.answerStreak}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = onUseHint,
                                enabled = canUseHint,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (canUseHint) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("quiz_hint_button")
                            ) {
                                Text(
                                    text = "💡 50/50 (${quizState.hintsRemaining})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            val diff = quizState.currentDifficulty
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(diff.colorHex).copy(alpha = if (isDark) 0.28f else 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${diff.iconEmoji} ${diff.titleAr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) Color.White else Color(diff.colorHex),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Smooth Progress Bar
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (quizState.isBossBattle) NeonPurple else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isLastSecondAtmosphere) {
                            Brush.verticalGradient(
                                listOf(
                                    LastSecondCrimson.copy(alpha = if (isDark) 0.22f else 0.10f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        }
                    )
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Boss Battle Stage & HP Bar
                if (quizState.isBossBattle) {
                    val (stageNum, stageTitle) = ProgressionEngine.bossStageInfo(quizState.currentIndex)
                    val correctSoFar = quizState.results.count { it.isCorrect }
                    val bossHpFrac = ((quizState.questions.size - correctSoFar).toFloat() / quizState.questions.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = NeonPurple.copy(alpha = if (isDark) 0.24f else 0.10f)),
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stageTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = if (isDark) Color(0xFFE9D5FF) else NeonPurple
                                )
                                Text(
                                    text = "المرحلة $stageNum/4",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { bossHpFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = LastSecondCrimson,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }

                // Circular Countdown Timer Zone (or Calm Practice Pill)
                if (quizState.isPracticeMode) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (quizState.isFavoritesReview) "⭐ تدريب الأسئلة المفضلة (بلا مؤقت)"
                            else "🧘 وضع التدريب الهادئ (بلا مؤقت)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                } else if (quizState.memoryPhase != MemoryPhase.MEMORIZING) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularCountdownTimer(
                            remainingSeconds = quizState.remainingTimeSeconds,
                            totalSeconds = quizState.totalTimeForQuestion,
                            isPaused = quizState.isPaused,
                            size = 86.dp
                        )
                        if (isLastSecondAtmosphere) {
                            Spacer(modifier = Modifier.size(12.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LastSecondCrimson.copy(alpha = 0.16f))
                                    .border(1.dp, LastSecondCrimson, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "⏱️ تحدي آخر ثانية!\nأجب الآن لـ +15 XP",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = LastSecondCrimson,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else if (quizState.isTimeWarpMode) {
                            Spacer(modifier = Modifier.size(12.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CyberCyan.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "⏳ تقلّص الزمن\nالحد الحالي: ${quizState.totalTimeForQuestion}ث",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) CyberCyan else MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Adaptive or Streak Milestone Banner
                AnimatedVisibility(
                    visible = quizState.streakMilestoneMessage != null || quizState.adaptiveMessage != null,
                    enter = fadeIn() + slideInVertically()
                ) {
                    val bannerText = quizState.streakMilestoneMessage ?: quizState.adaptiveMessage
                    bannerText?.let { msg ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (quizState.streakMilestoneMessage != null) GoldYellow.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.tertiaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = Triple(quizState.currentIndex, currentQuestion.id, quizState.memoryPhase),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "quiz_question_transition"
                ) { (_, _, phase) ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Memory Phase: Memorizing
                        if (phase == MemoryPhase.MEMORIZING && currentQuestion.memoryChallenge != null) {
                            val mem = currentQuestion.memoryChallenge
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                ),
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "🧠 تحدي الذاكرة العاملة: احفظ الآن!",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "احفظ العناصر التالية بدقة، ستختفي بعد ثوانٍ لاختبار سرعة استرجاعك!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))

                                    if (mem.memoryType == "position" && mem.gridPositionIndex in 0..3) {
                                        val posIdx = mem.gridPositionIndex
                                        val icon = mem.itemsToMemorize.firstOrNull() ?: "⭐"
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(if (posIdx == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                                                            .testTag("memory_grid_cell_1"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(if (posIdx == 1) icon else "", fontSize = 30.sp)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(if (posIdx == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                                                            .testTag("memory_grid_cell_0"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(if (posIdx == 0) icon else "", fontSize = 30.sp)
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(if (posIdx == 3) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                                                            .testTag("memory_grid_cell_3"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(if (posIdx == 3) icon else "", fontSize = 30.sp)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(if (posIdx == 2) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                                                            .testTag("memory_grid_cell_2"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(if (posIdx == 2) icon else "", fontSize = 30.sp)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            mem.itemsToMemorize.forEach { item ->
                                                Box(
                                                    modifier = Modifier
                                                        .padding(horizontal = 5.dp, vertical = 4.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(MaterialTheme.colorScheme.surface)
                                                        .border(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                                            RoundedCornerShape(12.dp)
                                                        )
                                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        text = item,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        fontSize = if (mem.memoryType == "number") 24.sp else 17.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "⏳ يختفي خلال: ${quizState.memoryCountdownRemaining} ثانية",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Button(
                                        onClick = onSkipMemorization,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text("🚀 حفظت المحتوى! اسألني الآن", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            // Hero Question Card (tappable to zoom text for accessibility)
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isLastSecondAtmosphere) LastSecondCrimson.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.45f else 0.22f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 4.dp else 3.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { showZoomDialog = true }
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (currentQuestion.memoryChallenge != null) {
                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = 10.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "🧩 مرحلة الاسترجاع من الذاكرة",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }

                                    Text(
                                        text = currentQuestion.questionText,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            lineHeight = 31.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 4 Pro Interactive Answer Cards
                            currentQuestion.options.forEachIndexed { index, optionText ->
                                val isSelected = (quizState.selectedOptionIndex == index)
                                val isCorrectAnswer = (index == currentQuestion.correctIndex)
                                val isSubmitted = quizState.isAnswerSubmitted
                                val isEliminated = index in quizState.eliminatedOptionIndices && !isSubmitted

                                val interactionSource = remember(currentQuestion.id, index) { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()
                                val btnScale by animateFloatAsState(
                                    targetValue = when {
                                        reducedMotion -> 1f
                                        isPressed && !isSubmitted && !isEliminated -> 0.97f
                                        isSubmitted && isCorrectAnswer -> 1.02f
                                        else -> 1f
                                    },
                                    animationSpec = spring(stiffness = 550f),
                                    label = "opt_scale_$index"
                                )

                                val (bgColor, borderColor, textColor) = when {
                                    !isSubmitted && isSelected -> Triple(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    isSubmitted && isCorrectAnswer -> Triple(
                                        successBg,
                                        SuccessGreen,
                                        successText
                                    )
                                    isSubmitted && isSelected && !isCorrectAnswer -> Triple(
                                        errorBg,
                                        ErrorRed,
                                        errorText
                                    )
                                    else -> Triple(
                                        MaterialTheme.colorScheme.surface,
                                        MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.4f else 0.25f),
                                        MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = bgColor),
                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = if (isSubmitted && isCorrectAnswer) 5.dp else 1.5.dp
                                    ),
                                    border = BorderStroke(
                                        if (isSubmitted && (isCorrectAnswer || isSelected)) 2.2.dp else 1.dp,
                                        borderColor
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .defaultMinSize(minHeight = 58.dp)
                                        .scale(btnScale)
                                        .alpha(if (isEliminated) 0.34f else 1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(
                                            enabled = !isSubmitted && !isEliminated && !quizState.isPaused,
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) {
                                            onSubmitAnswer(index)
                                        }
                                        .testTag("option_$index")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSubmitted && isCorrectAnswer) SuccessGreen
                                                    else if (isSubmitted && isSelected) ErrorRed
                                                    else borderColor.copy(alpha = 0.22f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = optionLetters.getOrElse(index) { "${index + 1}" },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                                color = if (isSubmitted && (isCorrectAnswer || isSelected)) Color.White else textColor
                                            )
                                        }

                                        Spacer(modifier = Modifier.size(14.dp))

                                        Text(
                                            text = optionText,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = textColor,
                                            modifier = Modifier.weight(1f)
                                        )

                                        if (isSubmitted) {
                                            if (isCorrectAnswer) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "صحيح",
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            } else if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "خاطئ",
                                                    tint = ErrorRed,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Answer Feedback, Encouragement, XP/Last-Second Callout & Next CTA
                AnimatedVisibility(
                    visible = quizState.isAnswerSubmitted,
                    enter = fadeIn() + slideInVertically { 40 }
                ) {
                    val latestResult = quizState.results.lastOrNull()
                    val isCorrect = latestResult?.isCorrect == true

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCorrect) successBg.copy(alpha = 0.9f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = BorderStroke(
                                1.2.dp,
                                if (isCorrect) SuccessGreen.copy(alpha = 0.6f) else ErrorRed.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = AppIcons.Lightbulb,
                                        contentDescription = null,
                                        tint = if (isCorrect) SuccessGreen else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = quizState.encouragementMessage
                                            ?: if (isCorrect) "مذهل! إجابة صحيحة 🎉"
                                            else if (quizState.isTimedOut) "انتهى الوقت! ⏰"
                                            else "لا تستسلم، حاول مجدداً 💡",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = if (isCorrect) successText else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (isCorrect && latestResult != null) {
                                    Text(
                                        text = "+${latestResult.basePoints} نقطة ${if (latestResult.speedBonus > 0) "+ ${latestResult.speedBonus} سرعة ⚡" else ""} • +${quizState.lastQuestionXpEarned} XP",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = successText
                                    )
                                }

                                if (quizState.lastQuestionWasLastSecondSave) {
                                    Text(
                                        text = "⏱️ إنقاذ الثانية الأخيرة! +${ProgressionEngine.LAST_SECOND_SAVE_XP_BONUS} XP إضافية 🔥",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = GoldYellow
                                    )
                                }

                                if (quizState.lastSpeedTitleAr.isNotBlank()) {
                                    Text(
                                        text = "${quizState.lastSpeedTitleAr} (زمن الاستجابة: ${String.format(java.util.Locale.US, "%.1f", quizState.lastResponseTimeMs / 1000f)} ثانية)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCorrect) successText else MaterialTheme.colorScheme.primary
                                    )
                                }

                                Text(
                                    text = currentQuestion.explanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onNextQuestion,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("next_question_button")
                        ) {
                            Text(
                                text = if (quizState.currentIndex + 1 < quizState.questions.size) "السؤال التالي ⬅️"
                                else "عرض النتيجة النهائية 🏆",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Fireworks Particle Celebration Layer (non-blocking)
        FireworksOverlay(
            burstKey = quizState.fireworksBurstKey,
            isGrandCelebration = quizState.streakMilestoneMessage != null || quizState.lastQuestionWasLastSecondSave
        )
    }
}
