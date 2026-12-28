package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Question
import com.example.ui.MemoryPhase
import com.example.ui.QuizSessionState
import com.example.ui.components.AnimatedTimerBar
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedContainer
import com.example.ui.theme.ErrorRedContainerDark
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LocalIsDarkTheme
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
    onUseHint: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    var showExitDialog by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val successBg = if (isDark) SuccessGreenContainerDark else SuccessGreenContainer
    val successText = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
    val errorBg = if (isDark) ErrorRedContainerDark else ErrorRedContainer
    val errorText = if (isDark) Color(0xFFFECACA) else Color(0xFF991B1B)

    // Auto-scroll to top on every question or memory phase transition
    LaunchedEffect(quizState.currentIndex, quizState.memoryPhase) {
        scrollState.scrollTo(0)
    }

    BackHandler {
        showExitDialog = true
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

    val optionLetters = listOf("أ", "ب", "ج", "د")
    val isFavorite = favoriteQuestionIds.contains(currentQuestion.id)
    val canUseHint = !quizState.isAnswerSubmitted &&
        quizState.memoryPhase != MemoryPhase.MEMORIZING &&
        quizState.hintsRemaining > 0 &&
        quizState.eliminatedOptionIndices.isEmpty() &&
        currentQuestion.options.size >= 4
    val progressFraction = if (quizState.questions.isNotEmpty()) {
        (quizState.currentIndex + 1).toFloat() / quizState.questions.size.toFloat()
    } else 0f

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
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
                            modifier = Modifier.testTag("quiz_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "خروج",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${quizState.category.iconEmoji} ${quizState.category.titleAr}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Favorite Bookmark Toggle
                        IconButton(
                            onClick = { onToggleFavorite(currentQuestion) },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("quiz_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                tint = if (isFavorite) GoldYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Score Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = GoldYellow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = "${quizState.totalScoreAccumulated} نقطة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Question progress & Difficulty tier
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "السؤال ${quizState.currentIndex + 1} من ${quizState.questions.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 50/50 Hint Button
                        OutlinedButton(
                            onClick = onUseHint,
                            enabled = canUseHint,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (canUseHint) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 8.dp,
                                vertical = 2.dp
                            ),
                            modifier = Modifier
                                .height(28.dp)
                                .testTag("quiz_hint_button")
                        ) {
                            Text(
                                text = "💡 50/50 (${quizState.hintsRemaining})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        // Current Difficulty Pill
                        val diff = quizState.currentDifficulty
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(diff.colorHex).copy(alpha = if (isDark) 0.24f else 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${diff.iconEmoji} ${diff.titleAr}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) Color(diff.colorHex).copy(alpha = 0.95f) else Color(diff.colorHex)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Smooth Session Progress Bar
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (quizState.isPracticeMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🧘 وضع التدريب الهادئ (بلا مؤقت)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (quizState.isFavoritesReview) {
                            Text(
                                text = "⭐ الأسئلة المفضلة",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldYellow
                            )
                        }
                    }
                } else {
                    // Timer Bar
                    AnimatedTimerBar(
                        remainingSeconds = quizState.remainingTimeSeconds,
                        totalSeconds = quizState.totalTimeForQuestion
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Timer,
                            contentDescription = null,
                            tint = if (quizState.remainingTimeSeconds <= 5) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "${quizState.remainingTimeSeconds} ثانية",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (quizState.remainingTimeSeconds <= 5) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (quizState.remainingTimeSeconds <= 5) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Adaptive Message Banner (if triggered)
            AnimatedVisibility(
                visible = quizState.adaptiveMessage != null,
                enter = fadeIn() + slideInVertically()
            ) {
                quizState.adaptiveMessage?.let { msg ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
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
                    // Memory Phase: Memorizing (Items visible, question/options hidden)
                    if (phase == MemoryPhase.MEMORIZING && currentQuestion.memoryChallenge != null) {
                        val mem = currentQuestion.memoryChallenge
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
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
                                                        .size(60.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (posIdx == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                                                        .testTag("memory_grid_cell_1"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(if (posIdx == 1) icon else "", fontSize = 28.sp)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(60.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (posIdx == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                                                        .testTag("memory_grid_cell_0"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(if (posIdx == 0) icon else "", fontSize = 28.sp)
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(60.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (posIdx == 3) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                                                        .testTag("memory_grid_cell_3"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(if (posIdx == 3) icon else "", fontSize = 28.sp)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(60.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (posIdx == 2) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                                                        .testTag("memory_grid_cell_2"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(if (posIdx == 2) icon else "", fontSize = 28.sp)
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
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = item,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    fontSize = if (mem.memoryType == "number") 24.sp else 18.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // Countdown Badge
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
                        // Question Box Card (Recalling Phase)
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (currentQuestion.memoryChallenge != null) {
                                    Box(
                                        modifier = Modifier
                                            .padding(bottom = 12.dp)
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
                                        lineHeight = 30.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Option Buttons
                        currentQuestion.options.forEachIndexed { index, optionText ->
                            val isSelected = (quizState.selectedOptionIndex == index)
                            val isCorrectAnswer = (index == currentQuestion.correctIndex)
                            val isSubmitted = quizState.isAnswerSubmitted
                            val isEliminated = index in quizState.eliminatedOptionIndices && !isSubmitted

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
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                    MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = bgColor),
                                border = BorderStroke(
                                    if (isSubmitted && (isCorrectAnswer || isSelected)) 2.dp else 1.dp,
                                    borderColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .alpha(if (isEliminated) 0.35f else 1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isSubmitted && !isEliminated) {
                                        onSubmitAnswer(index)
                                    }
                                    .testTag("option_$index")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Letter Badge (أ ، ب ، ج ، د)
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(borderColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = optionLetters.getOrElse(index) { "${index + 1}" },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = textColor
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

                                    // Status Icon on submit
                                    if (isSubmitted) {
                                        if (isCorrectAnswer) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "صحيح",
                                                tint = SuccessGreen,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        } else if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "خاطئ",
                                                tint = ErrorRed,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Explanation & Next Button Card
            AnimatedVisibility(
                visible = quizState.isAnswerSubmitted,
                enter = fadeIn() + slideInVertically { 40 }
            ) {
                val latestResult = quizState.results.lastOrNull()
                val isCorrect = latestResult?.isCorrect == true

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCorrect) successBg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AppIcons.Lightbulb,
                                    contentDescription = null,
                                    tint = if (isCorrect) SuccessGreen else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (isCorrect) "إجابة صحيحة وممتازة! 🎉"
                                    else if (quizState.isTimedOut) "انتهى الوقت! ⏰"
                                    else "إجابة غير صحيحة 💡",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCorrect) successText else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (isCorrect && latestResult != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "+${latestResult.basePoints} نقطة أساسية ${if (latestResult.speedBonus > 0) "+ ${latestResult.speedBonus} سرعة ⚡" else ""}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = successText
                                )
                            }

                            if (quizState.lastSpeedTitleAr.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${quizState.lastSpeedTitleAr} (زمن الاستجابة: ${String.format(java.util.Locale.US, "%.1f", quizState.lastResponseTimeMs / 1000f)} ثانية)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCorrect) successText else MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = currentQuestion.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onNextQuestion,
                        shape = RoundedCornerShape(14.dp),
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
                            text = if (quizState.currentIndex + 1 < quizState.questions.size) "السؤال التالي ⬅️" else "عرض النتيجة النهائية 🏆",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
