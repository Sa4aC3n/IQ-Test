package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import com.example.data.questionBank.QuestionPackInfo
import com.example.ui.components.SubtleGeometricOrnament
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.GoldYellowContainerDark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeGradient
import com.example.ui.theme.SuccessGreenContainerDark
import com.example.data.local.UserProfileEntity
import com.example.domain.model.AgeGroupTier
import com.example.ui.ScreenDestination
import com.example.util.GameSoundEffect

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    userProfile: UserProfileEntity?,
    currentScreen: ScreenDestination,
    packSummaries: List<QuestionPackInfo> = emptyList(),
    isThinkingLoopPlaying: Boolean = false,
    onNavigateTab: (ScreenDestination) -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onUpdateSettings: (sound: Boolean, vibration: Boolean, darkMode: Boolean, dailyReminder: Boolean) -> Unit,
    onUpdateSoundVolume: (volume: Float) -> Unit = {},
    onUpdateAudioPreferences: (sfxEnabled: Boolean, sfxVolume: Float, musicEnabled: Boolean, musicVolume: Float, masterMuted: Boolean) -> Unit = { _, _, _, _, _ -> },
    onPreviewSoundEffect: (GameSoundEffect) -> Unit = {},
    onToggleThinkingLoopPreview: () -> Unit = {},
    onUpdateThemeMode: (themeMode: String) -> Unit = {},
    onSelectThemePalette: (paletteId: String) -> Unit = {},
    onTestNotification: () -> Unit = {},
    onPlayReminderSound: () -> Unit = {},
    onExportBackupClick: () -> Unit = {},
    onImportBackupClick: () -> Unit = {},
    onImportQuestionPackClick: () -> Unit = {},
    onResetProgress: () -> Unit,
    onClearAllData: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val profile = userProfile ?: UserProfileEntity(
        name = "البطل الذكي",
        birthYear = 2012,
        birthMonth = 1,
        birthDay = 1,
        calculatedAge = 12,
        ageGroup = 3
    )

    val context = LocalContext.current

    val ageTier = remember(profile.calculatedAge) {
        AgeGroupTier.fromAge(profile.calculatedAge)
    }

    var showResetDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("إعادة ضبط التقدم؟", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم إعادة تعيين النقاط والأوسمة وسجل الاختبارات إلى الصفر مع الاحتفاظ ببياناتك الشخصية.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("إعادة الضبط", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("حذف جميع البيانات؟", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم مسح الاسم وتاريخ الميلاد والتقدم بالكامل والبدء من جديد.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف نهائي", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🧠", fontSize = 24.sp)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("عن تطبيق اختبر ذكاءك", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "منصة تفاعلية رائدة لتدريب الدماغ، وتنشيط الذاكرة العاملة، وزيادة سرعة استرجاع البيانات والبديهة باللغة العربية.",
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp
                    )

                    Text(
                        text = "المميزات الرئيسية:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "• 🧠 تحدي الذاكرة العاملة ثنائي الطور (طور الحفظ ثم طور الاسترجاع الحقيقي لمنع التخمين).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• ⚡ قياس دقيق لزمن الاستجابة بالمللي ثانية ومكافآت نقاط لسرعة البديهة.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• 📊 مصفوفة الذكاء العصبي الخماسية (5D Radar) ومؤشر القوة الذهنية BPI.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• ⚡ وضع ومضات الاسترجاع الفائق (Blitz Neural Challenge) بتوقيت ٧ ثوانٍ.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• 📚 9 مجالات معرفية شاملة مع بنوك أسئلة موثقة ومولد ذكي متكيف مع العمر.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• 🎨 5 سمات لونية فاخرة وزخارف هادئة مريحة للعين وقابلة للتخصيص.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• 🔒 خصوصية تامة وعمل محلي 100% دون إنترنت وبدون تسجيل دخول أو سحابة.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "الإصدار: ${BuildConfig.VERSION_NAME} (نسخة الإنتاج الرسمية)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("إغلاق", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("⚖️", fontSize = 24.sp)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("شروط الاستخدام", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "مرحباً بك في تطبيق «اختبر ذكاءك». يُرجى قراءة شروط الاستخدام التالية:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "١. ترخيص الاستخدام الشخصي:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "يُمنح المستخدم ترخيصاً شخصياً مجانياً وغير حصري لاستخدام التطبيق بهدف التدريب المعرفي وتطوير القدرات الذهنية والثقافية.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "٢. حقوق الملكية الفكرية:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "جميع المحتويات البرمجية، وتصميمات واجهة المستخدم، وبنوك الأسئلة، وخوارزميات التدريب والتكيف الذهني مملوكة للمطور ومحمية بحقوق الملكية الفكرية.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "٣. طبيعة القياسات والمؤشرات:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "مؤشر BPI ونتائج سرعة الاسترجاع هي أدوات تحفيزية وتعليمية لتدريب الدماغ ولا تُعد تشخيصاً طبياً أو نفسياً معتمداً.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "٤. التحديثات والتعديلات:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "يحق لإدارة التطبيق تحديث وتحسين بنوك الأسئلة وميزات التطبيق بشكل دوري لضمان أفضل تجربة للمستخدمين.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showTermsDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("موافق وإغلاق", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🛡️", fontSize = 24.sp)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("سياسة الخصوصية وأمان البيانات", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "نحن نولي خصوصية بياناتك اهتماماً مطلقاً. التطبيق مبني بالكامل على مبدأ الخصوصية أولاً (Privacy by Design):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "١. انعدام جمع البيانات (Zero Data Collection):",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "لا يقوم التطبيق بجمع أو إرسال أو مشاركة أي بيانات شخصية أو سجلات استخدام أو نتائج إلى أي خوادم أو أطراف ثالثة نهائياً.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "٢. تخزين محلي بالكامل (100% Offline):",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "جميع بيانات ملفك الشخصي ونقاطك وإحصائياتك وأوسمتك تُحفظ حصرياً داخل ذاكرة هاتفك وقاعدة بيانات SQLite/Room المحلية.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "٣. بدون حسابات أو تسجيل دخول:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "لا نطلب منك بريداً إلكترونياً أو رقم هاتف أو إنشاء كلمة سر، التطبيق جاهز للاستخدام الفوري محلياً.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "٤. تحكم كامل في بياناتك:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "يمكنك في أي وقت تصفير تقدمك أو حذف جميع بياناتك نهائياً من زر إدارة البيانات داخل شاشة الإعدادات بضغطة زر واحدة.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("فهمت ذلك", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                val itemColors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )

                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.Home,
                    onClick = { onNavigateTab(ScreenDestination.Home) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "الرئيسية") },
                    label = { Text("الرئيسية") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_home")
                )
                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.Rewards,
                    onClick = { onNavigateTab(ScreenDestination.Rewards) },
                    icon = { Icon(AppIcons.MilitaryTech, contentDescription = "المكافآت") },
                    label = { Text("المكافآت") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_rewards")
                )
                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.History,
                    onClick = { onNavigateTab(ScreenDestination.History) },
                    icon = { Icon(AppIcons.History, contentDescription = "الإحصائيات") },
                    label = { Text("السجل") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_history")
                )
                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.Settings,
                    onClick = { onNavigateTab(ScreenDestination.Settings) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "الإعدادات") },
                    label = { Text("الإعدادات") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_settings")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "الإعدادات ⚙️",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            // User Profile Card with Edit Button
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(ageTier.badgeColor).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = ageTier.iconEmoji, fontSize = 26.sp)
                    }

                    Spacer(modifier = Modifier.size(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${profile.calculatedAge} سنة • ${ageTier.titleAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateToEditProfile,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("تعديل")
                    }
                }
            }

            // Futuristic Theme Color Palette Picker Card
            val gradientColors = LocalThemeGradient.current
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(gradientColors.first().copy(alpha = 0.4f), gradientColors.last().copy(alpha = 0.15f))
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SubtleGeometricOrnament(
                        modifier = Modifier.matchParentSize(),
                        tint = gradientColors.first(),
                        alpha = 0.05f
                    )

                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "ألوان وستايل التطبيق 🎨",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "اختر التنسيق اللوني المفضل مع الزخارف الهادئة والتدرجات الانسيابية:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Palette Horizontal Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppThemePalette.entries.forEach { pal ->
                                val isSelected = (profile.themePaletteId == pal.id)
                                val borderStroke = if (isSelected) {
                                    BorderStroke(2.dp, pal.primaryColorLight)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                }

                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) pal.primaryColorLight.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.surface
                                    ),
                                    border = borderStroke,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectThemePalette(pal.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(pal.gradientColors)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.size(8.dp))

                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(text = pal.iconEmoji, fontSize = 14.sp)
                                                Spacer(modifier = Modifier.size(4.dp))
                                                Text(
                                                    text = pal.titleAr,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isSelected) pal.primaryColorLight else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Text(
                                                text = pal.subtitleAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Toggles Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "المنظومة الصوتية والتجربة 🎧",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Master Mute Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "كتم جميع الأصوات (Mute)",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "إيقاف فوري للمؤثرات وموسيقى التفكير مع احترام الوضع الصامت للهاتف",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile.isMasterMuted,
                            onCheckedChange = { muted ->
                                onUpdateAudioPreferences(
                                    profile.isSoundEnabled,
                                    profile.soundVolume,
                                    profile.isAmbientMusicEnabled,
                                    profile.musicVolume,
                                    muted
                                )
                            },
                            modifier = Modifier.testTag("switch_master_mute")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Sound Effects Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Column {
                                Text(
                                    text = "المؤثرات الصوتية (SFX)",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "أصوات الإجابات المتنوعة، العد التنازلي، والفوز",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = profile.isSoundEnabled && !profile.isMasterMuted,
                            enabled = !profile.isMasterMuted,
                            onCheckedChange = { isChecked ->
                                onUpdateSettings(isChecked, profile.isVibrationEnabled, profile.isDarkMode, profile.isDailyReminderEnabled)
                                onUpdateAudioPreferences(
                                    isChecked,
                                    profile.soundVolume,
                                    profile.isAmbientMusicEnabled,
                                    profile.musicVolume,
                                    profile.isMasterMuted
                                )
                            },
                            modifier = Modifier.testTag("switch_sound")
                        )
                    }

                    // Independent Sound Effects Volume Slider
                    if (profile.isSoundEnabled && !profile.isMasterMuted) {
                        var sliderVal by remember(profile.soundVolume) { mutableStateOf(profile.soundVolume) }
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "مستوى صوت المؤثرات",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${(sliderVal * 100).toInt()}٪",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = sliderVal,
                                onValueChange = { sliderVal = it },
                                onValueChangeFinished = {
                                    onUpdateSoundVolume(sliderVal)
                                    onUpdateAudioPreferences(
                                        profile.isSoundEnabled,
                                        sliderVal,
                                        profile.isAmbientMusicEnabled,
                                        profile.musicVolume,
                                        profile.isMasterMuted
                                    )
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("slider_sound_volume")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Background Thinking/Suspense Music Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(text = "🎼", fontSize = 20.sp)
                            Spacer(modifier = Modifier.size(12.dp))
                            Column {
                                Text(
                                    text = "موسيقى التفكير والترقب",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "تكات ساعة هادئة وموسيقى ترقب تتوقف فور الإجابة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = profile.isAmbientMusicEnabled && !profile.isMasterMuted,
                            enabled = !profile.isMasterMuted,
                            onCheckedChange = { musicOn ->
                                onUpdateAudioPreferences(
                                    profile.isSoundEnabled,
                                    profile.soundVolume,
                                    musicOn,
                                    profile.musicVolume,
                                    profile.isMasterMuted
                                )
                            },
                            modifier = Modifier.testTag("switch_music")
                        )
                    }

                    // Independent Background Music Volume Slider
                    if (profile.isAmbientMusicEnabled && !profile.isMasterMuted) {
                        var musicSliderVal by remember(profile.musicVolume) { mutableStateOf(profile.musicVolume) }
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "مستوى صوت موسيقى التفكير",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${(musicSliderVal * 100).toInt()}٪",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = musicSliderVal,
                                onValueChange = { musicSliderVal = it },
                                onValueChangeFinished = {
                                    onUpdateAudioPreferences(
                                        profile.isSoundEnabled,
                                        profile.soundVolume,
                                        profile.isAmbientMusicEnabled,
                                        musicSliderVal,
                                        profile.isMasterMuted
                                    )
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("slider_music_volume")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Interactive Audio Studio Preview Panel (Preview every bundled OGG sound!)
                    var showSoundPreviews by remember { mutableStateOf(false) }
                    val previewableEffects = remember {
                        listOf(
                            GameSoundEffect.CORRECT_ANSWER,
                            GameSoundEffect.WRONG_ANSWER,
                            GameSoundEffect.ANSWER_SELECT,
                            GameSoundEffect.QUESTION_START,
                            GameSoundEffect.QUESTION_REVEAL,
                            GameSoundEffect.COUNTDOWN_TICK,
                            GameSoundEffect.LAST_SECOND_HEARTBEAT,
                            GameSoundEffect.TIME_UP,
                            GameSoundEffect.DRUM_ROLL,
                            GameSoundEffect.LEVEL_COMPLETE,
                            GameSoundEffect.VICTORY,
                            GameSoundEffect.ACHIEVEMENT_UNLOCKED,
                            GameSoundEffect.BUTTON_CLICK,
                            GameSoundEffect.GAME_OVER
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showSoundPreviews = !showSoundPreviews }
                                .padding(vertical = 2.dp)
                                .testTag("toggle_sound_previews"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🎛️ استوديو معاينة المؤثرات الصوتية (OGG محلي)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showSoundPreviews) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                contentDescription = if (showSoundPreviews) "إخفاء" else "عرض",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (showSoundPreviews) {
                            Text(
                                text = "اضغط على أي مؤثر لتجربته فوراً (الإجابة الصحيحة والخاطئة والفوز تتغير عشوائياً كل مرة):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Thinking Loop Preview Toggle
                            OutlinedButton(
                                onClick = onToggleThinkingLoopPreview,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("preview_sfx_thinking_loop")
                            ) {
                                Text(
                                    text = if (isThinkingLoopPlaying) "⏹️ إيقاف معاينة موسيقى التفكير والترقب"
                                    else "▶️ معاينة موسيقى التفكير والترقب (Loop)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                previewableEffects.forEach { effect ->
                                    OutlinedButton(
                                        onClick = { onPreviewSoundEffect(effect) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("preview_sfx_${effect.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = "${effect.emoji} ${effect.titleAr}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Vibration Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Vibration,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Text(
                                text = "الاهتزاز والتفاعل اللمسي",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = profile.isVibrationEnabled,
                            onCheckedChange = { isChecked ->
                                onUpdateSettings(profile.isSoundEnabled, isChecked, profile.isDarkMode, profile.isDailyReminderEnabled)
                            },
                            modifier = Modifier.testTag("switch_vibration")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Daily Reminder Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Column {
                                Text(
                                    text = "تذكير التحدي اليومي",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "إشعار تشجيعي بنغمة خاصة عند عدم إكمال التحدي",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = profile.isDailyReminderEnabled,
                            onCheckedChange = { isChecked ->
                                onUpdateSettings(profile.isSoundEnabled, profile.isVibrationEnabled, profile.isDarkMode, isChecked)
                            },
                            modifier = Modifier.testTag("switch_daily_reminder")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3-Way Theme Mode Selector (Follow System / Light / Dark)
                    Text(
                        text = "مظهر التطبيق",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val activeMode = profile.themeMode.ifBlank { if (profile.isDarkMode) "DARK" else "SYSTEM" }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            Triple("SYSTEM", "تلقائي", AppIcons.BrightnessAuto),
                            Triple("LIGHT", "فاتح", AppIcons.LightMode),
                            Triple("DARK", "داكن", AppIcons.DarkMode)
                        )
                        modes.forEach { (modeKey, label, iconVec) ->
                            val selected = activeMode.equals(modeKey, ignoreCase = true)
                            val tag = "theme_mode_${modeKey.lowercase()}"
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onUpdateThemeMode(modeKey)
                                    }
                                    .testTag(tag)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Notification Tone & Testing Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "نغمة الإشعار المخصصة 🎵",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "تم دمج نغمة تشجيعية نقية ومضغوطة بصيغة OGG عالية الجودة لتنبيهك لتحدي اليوم حتى والتطبيق مغلق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPlayReminderSound,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_play_sound_preview"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("سماع النغمة", fontSize = 13.sp)
                        }

                        Button(
                            onClick = onTestNotification,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_send_test_notification"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("تجربة الإشعار", fontSize = 13.sp)
                        }
                    }
                }
            }

            // Offline Modular Question Bank Packs & Local JSON Import Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val totalPackQuestions = packSummaries.sumOf { it.count }
                    Text(
                        text = "بنك الأسئلة المحلي (${if (totalPackQuestions > 0) "$totalPackQuestions سؤال" else "مدمج"}) 📚",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "يعمل بالكامل دون إنترنت، ويمكنك استيراد حزم أسئلة JSON إضافية من جهازك مع فحص تلقائي للصحة والتكرار.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (packSummaries.isNotEmpty()) {
                        packSummaries.forEach { pack ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (pack.isUserImported) "📥 ${pack.titleAr}" else "📦 ${pack.titleAr}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${pack.count} سؤال",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onImportQuestionPackClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_import_question_pack")
                    ) {
                        Icon(AppIcons.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("استيراد حزمة أسئلة JSON محلياً")
                    }
                }
            }

            // Data Management Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "إدارة البيانات والنسخ الاحتياطي المحلي",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportBackupClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_export_backup")
                        ) {
                            Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("تصدير نسخة", fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = onImportBackupClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_import_backup")
                        ) {
                            Icon(AppIcons.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("استعادة نسخة", fontSize = 13.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("إعادة ضبط التقدم والنقاط", color = MaterialTheme.colorScheme.onSurface)
                    }

                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("حذف جميع البيانات والبدء من جديد", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // 1. Two Small Cards Side-by-Side: About App & Update App
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: عن التطبيق
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showAboutDialog = true }
                        .testTag("btn_about_app_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🧠", fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "عن التطبيق",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "الوصف والمميزات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Card 2: تحديث التطبيق
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            openPlayStoreForApp(context)
                        }
                        .testTag("btn_update_app_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF1E3A5F) else Color(0xFFD1E1FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.SystemUpdate,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFFDBEAFE) else Color(0xFF001D36),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "تحديث التطبيق",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "متجر Google Play",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 2. Container Card with 2 Sub-cards: Share App & Rate App
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(gradientColors.first().copy(alpha = 0.35f), gradientColors.last().copy(alpha = 0.15f))
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SubtleGeometricOrnament(
                        modifier = Modifier.matchParentSize(),
                        tint = gradientColors.first(),
                        alpha = 0.04f
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🌟", fontSize = 18.sp)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "المشاركة والتقييم",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ساهم في نشر المعرفة وشارك تجربتك مع أصدقائك ومجتمعك:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Sub-card A: مشاركة التطبيق
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        shareApp(context)
                                    }
                                    .testTag("btn_share_app_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "مشاركة التطبيق",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "تحدَّ أصدقاءك 📢",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Sub-card B: تقييم التطبيق
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        openPlayStoreForApp(context)
                                    }
                                    .testTag("btn_rate_app_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(if (isDark) GoldYellowContainerDark else Color(0xFFFEF3C7)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "تقييم التطبيق",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "رأيك يهمنا بـ 5 ⭐",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Legal & Privacy Pages: Terms of Use & Privacy Policy
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "القانونية والخصوصية 📄",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Row A: شروط الاستخدام
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showTermsDialog = true }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("legal_terms_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Gavel,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.size(12.dp))
                            Text(
                                text = "شروط الاستخدام",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Row B: سياسة الخصوصية
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showPrivacyDialog = true }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("legal_privacy_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) SuccessGreenContainerDark else Color(0xFFD1FAE5)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.PrivacyTip,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.size(12.dp))
                            Text(
                                text = "سياسة الخصوصية",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun openPlayStoreForApp(context: android.content.Context) {
    val packageName = context.packageName
    try {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
        try {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "تعذر فتح متجر Google Play أو المتصفح على هذا الجهاز.",
                Toast.LENGTH_SHORT
            ).show()
        }
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "تعذر فتح متجر Google Play حالياً.",
            Toast.LENGTH_SHORT
        ).show()
    }
}

private fun shareApp(context: android.content.Context) {
    try {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "تطبيق اختبر ذكاءك 🧠")
            putExtra(
                Intent.EXTRA_TEXT,
                "🧠 جرّب تطبيق «اختبر ذكاءك» المذهل لتنشيط الذاكرة العاملة وسرعة استرجاع البيانات بدون إنترنت وبكامل الخصوصية!\nحمّله الآن من متجر Google Play:\nhttps://play.google.com/store/apps/details?id=${context.packageName}"
            )
        }
        val chooser = Intent.createChooser(shareIntent, "مشاركة تطبيق اختبر ذكاءك عبر").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "لا يوجد تطبيق متاح لمشاركة النص على هذا الجهاز.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
