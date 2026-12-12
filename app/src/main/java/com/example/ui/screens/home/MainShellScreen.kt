package com.example.ui.screens.home

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AttemptHistoryItem
import com.example.data.model.DashboardData
import com.example.data.model.SubjectCatalogItem
import com.example.data.model.TestListItem
import com.example.data.model.UiState
import com.example.data.prefs.AppLanguage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.TestKoshWordmark
import com.example.ui.components.formatIsoDate
import com.example.ui.components.formatMarks
import com.example.ui.theme.TestKoshTheme
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShellScreen(
    viewModel: HomeViewModel,
    language: AppLanguage,
    widthSizeClass: WindowWidthSizeClass,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCategory: (testType: String, titleHi: String, titleEn: String, descHi: String, descEn: String) -> Unit,
    onOpenCurrentAffairs: () -> Unit,
    onOpenDailyQuiz: () -> Unit,
    onOpenRevision: () -> Unit,
    onOpenSavedQuestions: () -> Unit,
    onOpenSubject: (SubjectCatalogItem) -> Unit,
    onOpenTestInstructions: (TestListItem) -> Unit,
    onOpenResult: (attemptId: String, testTitle: String) -> Unit,
    onOpenAnswerReview: (attemptId: String, testTitle: String) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSupport: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showExitDialog by remember { mutableStateOf(false) }

    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()
    val myTestsState by viewModel.myTestsState.collectAsStateWithLifecycle()
    val myResultsState by viewModel.myResultsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val leaderboardPeriod by viewModel.leaderboardPeriod.collectAsStateWithLifecycle()
    val leaderboardMetric by viewModel.leaderboardMetric.collectAsStateWithLifecycle()
    val selectedLeaderboardTestId by viewModel.selectedLeaderboardTestId.collectAsStateWithLifecycle()

    BackHandler {
        if (selectedTab != 0) {
            selectedTab = 0
        } else {
            showExitDialog = true
        }
    }

    val navItems = listOf(
        Triple(language.text("होम", "Home"), Icons.Outlined.Home, Icons.Rounded.Home),
        Triple(language.text("विषय", "Subjects"), Icons.Outlined.MenuBook, Icons.Rounded.MenuBook),
        Triple(language.text("मेरे टेस्ट", "My Tests"), Icons.Outlined.Assignment, Icons.Rounded.Assignment),
        Triple(language.text("परिणाम", "Results"), Icons.Outlined.Analytics, Icons.Rounded.Analytics),
        Triple(language.text("लीडरबोर्ड", "Leaderboard"), Icons.Outlined.EmojiEvents, Icons.Rounded.EmojiEvents),
    )

    val useRail = widthSizeClass == WindowWidthSizeClass.Expanded

    Scaffold(
        containerColor = tk.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tk.surface,
                    titleContentColor = tk.primary,
                ),
                title = {
                    TestKoshWordmark(
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("home_logo_button"),
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            onOpenNotifications()
                        },
                        modifier = Modifier.testTag("notifications_button"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = tk.error, contentColor = Color.White) {
                                        Text(if (unreadCount > 99) "99+" else "$unreadCount")
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = stringResource(R.string.notifications_cd),
                                tint = tk.primary,
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("profile_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = stringResource(R.string.profile_cd),
                            tint = tk.primary,
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!useRail) {
                NavigationBar(containerColor = tk.surface) {
                    navItems.forEachIndexed { index, (label, icon, selectedIcon) ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == index) selectedIcon else icon,
                                    contentDescription = label,
                                )
                            },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp) },
                            modifier = Modifier.testTag("bottom_nav_$index"),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (useRail) {
                NavigationRail(containerColor = tk.surface) {
                    Spacer(modifier = Modifier.height(12.dp))
                    navItems.forEachIndexed { index, (label, icon, selectedIcon) ->
                        NavigationRailItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == index) selectedIcon else icon,
                                    contentDescription = label,
                                )
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("rail_nav_$index"),
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (selectedTab) {
                    0 -> HomeDashboardTab(
                        state = dashboardState,
                        language = language,
                        onRetry = viewModel::loadDashboard,
                        onOpenCategory = onOpenCategory,
                        onOpenCurrentAffairs = onOpenCurrentAffairs,
                        onOpenDailyQuiz = onOpenDailyQuiz,
                        onOpenRevision = onOpenRevision,
                        onOpenSavedQuestions = onOpenSavedQuestions,
                        onGoToAnalyticsTab = onOpenAnalytics,
                        onOpenResult = onOpenResult,
                        onOpenSupport = onOpenSupport,
                    )
                    1 -> SubjectsTab(
                        state = subjectsState,
                        language = language,
                        onRetry = viewModel::loadSubjects,
                        onSelectSubject = onOpenSubject,
                    )
                    2 -> MyTestsTab(
                        state = myTestsState,
                        language = language,
                        onRetry = viewModel::loadMyTests,
                        onOpenTest = onOpenTestInstructions,
                    )
                    3 -> MyResultsTab(
                        state = myResultsState,
                        language = language,
                        onRetry = viewModel::loadMyResults,
                        onOpenResult = onOpenResult,
                        onOpenReview = onOpenAnswerReview,
                    )
                    4 -> LeaderboardTab(
                        state = leaderboardState,
                        period = leaderboardPeriod,
                        metric = leaderboardMetric,
                        selectedTestId = selectedLeaderboardTestId,
                        testsState = myTestsState,
                        language = language,
                        onSelectPeriod = viewModel::setLeaderboardPeriod,
                        onSelectMetric = viewModel::setLeaderboardMetric,
                        onSelectTestFilter = viewModel::setLeaderboardTestFilter,
                        onRetry = viewModel::loadLeaderboard,
                    )
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(language.text("ऐप बंद करें?", "Exit TestKosh?")) },
            text = {
                Text(
                    language.text(
                        "क्या आप TestKosh ऐप से बाहर निकलना चाहते हैं?",
                        "Do you want to exit the TestKosh app?",
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        (context as? Activity)?.finish()
                    },
                    modifier = Modifier.testTag("confirm_exit_app_button"),
                ) {
                    Text(language.text("हाँ, बाहर निकलें", "Exit"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(language.text("नहीं", "Cancel"))
                }
            },
        )
    }
}

@Composable
private fun HomeDashboardTab(
    state: UiState<DashboardData>,
    language: AppLanguage,
    onRetry: () -> Unit,
    onOpenCategory: (String, String, String, String, String) -> Unit,
    onOpenCurrentAffairs: () -> Unit,
    onOpenDailyQuiz: () -> Unit,
    onOpenRevision: () -> Unit,
    onOpenSavedQuestions: () -> Unit,
    onGoToAnalyticsTab: () -> Unit,
    onOpenResult: (String, String) -> Unit,
    onOpenSupport: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    var tipOffset by rememberSaveable { mutableIntStateOf(0) }

    when (state) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> ErrorStateView(
            message = language.text("Dashboard का Data लोड नहीं हो सका।", "Could not load dashboard data."),
            retryLabel = language.text("पुनः प्रयास करें", "Retry"),
            onRetry = onRetry,
        )
        is UiState.Success -> {
            val data = state.data
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item { WelcomeCard(data = data, language = language) }
                item {
                    QuickAccessCard(
                        language = language,
                        onOpenCategory = onOpenCategory,
                        onOpenCurrentAffairs = onOpenCurrentAffairs,
                        onOpenDailyQuiz = onOpenDailyQuiz,
                        onOpenRevision = onOpenRevision,
                        onOpenSavedQuestions = onOpenSavedQuestions,
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = language.text("आपकी Performance", "Your Performance"),
                            style = MaterialTheme.typography.titleMedium,
                            color = tk.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        PerformanceKpiGrid(data = data, language = language)
                        OutlinedButton(
                            onClick = onGoToAnalyticsTab,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("view_detailed_performance_button"),
                        ) {
                            Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(language.text("विस्तृत Performance देखें", "View Detailed Performance"))
                        }
                    }
                }
                item { StudyStreakCard(data = data, language = language) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = language.text("हाल के परिणाम", "Recent Results"),
                            style = MaterialTheme.typography.titleMedium,
                            color = tk.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        if (data.recentAttempts.isEmpty()) {
                            Surface(
                                color = tk.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, tk.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = language.text(
                                        "अभी तक कोई टेस्ट सबमिट नहीं हुआ है। ऊपर से अभ्यास शुरू करें!",
                                        "No submitted tests yet. Pick a category above to begin!",
                                    ),
                                    color = tk.textSecondary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                data.recentAttempts.forEach { attempt ->
                                    RecentAttemptRow(
                                        attempt = attempt,
                                        language = language,
                                        onClick = { onOpenResult(attempt.id, attempt.displayTitle(language.isHindi)) },
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    StudyTipCard(
                        language = language,
                        tipOffset = tipOffset,
                        onNextTip = { tipOffset++ },
                    )
                }
                item {
                    SupportQuickBannerCard(
                        language = language,
                        onClick = onOpenSupport,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeCard(data: DashboardData, language: AppLanguage) {
    val tk = TestKoshTheme.colors
    val displayName = data.studentName.ifBlank { language.text("विद्यार्थी", "Student") }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(tk.primary, tk.primary.copy(alpha = 0.85f)))
            )
            .padding(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = language.text("नमस्कार, $displayName!", "Welcome, $displayName!"),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = language.text("आज की तैयारी, कल की सफलता।", "Prepare today, succeed tomorrow."),
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = tk.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = language.text("Streak: ${data.currentStreak} दिन", "Streak: ${data.currentStreak}d"),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = language.text(
                            "आज: ${data.todayTests} टेस्ट • ${data.todayQuestions} प्रश्न",
                            "Today: ${data.todayTests} tests • ${data.todayQuestions} Qs",
                        ),
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAccessCard(
    language: AppLanguage,
    onOpenCategory: (String, String, String, String, String) -> Unit,
    onOpenCurrentAffairs: () -> Unit,
    onOpenDailyQuiz: () -> Unit,
    onOpenRevision: () -> Unit,
    onOpenSavedQuestions: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = language.text("त्वरित अभ्यास", "Quick Access"),
                style = MaterialTheme.typography.titleMedium,
                color = tk.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = language.text("अपनी तैयारी के अनुसार अभ्यास का प्रकार चुनें।", "Choose a practice category to continue."),
                style = MaterialTheme.typography.bodySmall,
                color = tk.textSecondary,
            )
            val tiles = listOf(
                Triple(
                    Icons.Rounded.HistoryEdu,
                    language.text("PYQ", "PYQ"),
                    language.text("पिछले वर्षों के प्रश्न", "Previous Year Qs"),
                ) to {
                    onOpenCategory(
                        "pyq",
                        "पिछले वर्षों के प्रश्न",
                        "Previous Year Questions",
                        "पिछली परीक्षाओं के प्रश्नों का अभ्यास करें।",
                        "Practice questions from previous exams.",
                    )
                },
                Triple(
                    Icons.Rounded.FactCheck,
                    language.text("MCQ Practice", "MCQ Practice"),
                    language.text("विषयवार अभ्यास", "Topic-wise Practice"),
                ) to {
                    onOpenCategory(
                        "practice_test",
                        "MCQ अभ्यास",
                        "MCQ Practice",
                        "विभिन्न विषयों के MCQ टेस्ट हल करें।",
                        "Solve MCQ tests across subjects.",
                    )
                },
                Triple(
                    Icons.Rounded.Newspaper,
                    language.text("करेंट अफेयर्स", "Current Affairs"),
                    language.text("समसामयिक घटनाएँ", "Latest Topics"),
                ) to onOpenCurrentAffairs,
                Triple(
                    Icons.Rounded.Today,
                    language.text("डेली क्विज", "Daily Quiz"),
                    language.text("रोज़ाना टेस्ट", "Daily Test"),
                ) to onOpenDailyQuiz,
                Triple(
                    Icons.Rounded.AutoFixHigh,
                    language.text("रिवीजन हब", "Revision Hub"),
                    language.text("गलत व छूटे प्रश्न", "Wrong & Skipped"),
                ) to onOpenRevision,
                Triple(
                    Icons.Rounded.Bookmarks,
                    language.text("सेव प्रश्न", "Saved Questions"),
                    language.text("बुकमार्क संग्रह", "Bookmarked Qs"),
                ) to onOpenSavedQuestions,
            )

            tiles.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEachIndexed { colIdx, (meta, action) ->
                        Surface(
                            color = tk.background,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable(onClick = action)
                                .testTag("quick_tile_${rowIdx}_$colIdx"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(meta.first, contentDescription = null, tint = tk.primary, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = meta.second,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = tk.primary,
                                    )
                                    Text(
                                        text = meta.third,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 10.sp,
                                        color = tk.textSecondary,
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                    contentDescription = null,
                                    tint = tk.accent,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformanceKpiGrid(data: DashboardData, language: AppLanguage) {
    val tk = TestKoshTheme.colors
    val items = listOf(
        Triple(language.text("कुल टेस्ट", "Tests Taken"), "${data.totalTests}", tk.primary),
        Triple(language.text("सटीकता", "Accuracy"), "${String.format("%.1f", data.accuracy)}%", tk.accent),
        Triple(language.text("औसत स्कोर", "Avg Score"), "${String.format("%.1f", data.averagePercentage)}%", tk.success),
        Triple(language.text("सही उत्तर", "Correct Qs"), "${data.correctAnswers}/${data.attemptedQuestions}", tk.info),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (label, value, color) ->
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = tk.surface),
                        border = BorderStroke(1.dp, tk.border),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(label, fontSize = 12.sp, color = tk.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyStreakCard(data: DashboardData, language: AppLanguage) {
    val tk = TestKoshTheme.colors
    val maxQ = (data.lastSevenDays.maxOfOrNull { it.questions } ?: 1).coerceAtLeast(1)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = tk.accent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = language.text("7-दिन की स्टडी स्ट्रीक", "7-Day Study Streak"),
                    style = MaterialTheme.typography.titleSmall,
                    color = tk.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = language.text("सर्वश्रेष्ठ: ${data.longestStreak} दिन", "Best: ${data.longestStreak}d"),
                    fontSize = 11.sp,
                    color = tk.textSecondary,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                data.lastSevenDays.forEach { day ->
                    val fraction = if (day.questions == 0) 0.1f else (day.questions.toFloat() / maxQ).coerceIn(0.18f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (day.questions > 0) {
                            Text("${day.questions}", fontSize = 9.sp, color = tk.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height((48 * fraction).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        day.questions > 0 -> tk.primary
                                        day.isToday -> tk.accentSoft
                                        else -> tk.border
                                    },
                                ),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = day.dayLabel.take(3),
                            fontSize = 10.sp,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (day.isToday) tk.primary else tk.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentAttemptRow(
    attempt: AttemptHistoryItem,
    language: AppLanguage,
    onClick: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_attempt_${attempt.id}"),
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tk.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AssignmentTurnedIn, contentDescription = null, tint = tk.primary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attempt.displayTitle(language.isHindi),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
                Text(
                    text = formatIsoDate(attempt.submittedAt ?: attempt.startedAt),
                    fontSize = 11.5.sp,
                    color = tk.textSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${formatMarks(attempt.obtainedMarks)} / ${formatMarks(attempt.totalMarks)}",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (attempt.obtainedMarks < 0) tk.error else tk.primary,
            )
        }
    }
}

@Composable
private fun StudyTipCard(
    language: AppLanguage,
    tipOffset: Int,
    onNextTip: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val tips = listOf(
        "रोज़ कम से कम 1 डेली क्विज दें और अपनी Study Streak बनाए रखें।" to
            "Attempt at least 1 Daily Quiz every day to keep your study streak alive.",
        "हर टेस्ट के बाद रिवीजन हब में गलत प्रश्नों को दोबारा हल करें — यही स्कोर बढ़ाता है।" to
            "Re-solve wrong questions in Revision Hub after every test — that drives score growth.",
        "नेगेटिव मार्किंग वाले पेपर में तुक्का न लगाएँ; पहले पक्के प्रश्न हल करें।" to
            "Avoid guessing in negative-marking papers; lock in your certain answers first.",
        "कठिन और महत्वपूर्ण प्रश्नों को बुकमार्क करें ताकि परीक्षा से पहले त्वरित रिवीजन हो सके।" to
            "Bookmark tricky questions so you can do rapid revision right before the exam.",
        "पिछले वर्षों के प्रश्न (PYQ) हल करने से परीक्षा पैटर्न और महत्वपूर्ण टॉपिक साफ होते हैं।" to
            "Solving PYQ papers reveals real exam patterns and high-weightage topics.",
        "एनालिटिक्स में अपने सबसे कमजोर विषय की पहचान करें और आज उसी के 15 प्रश्न हल करें।" to
            "Check Analytics for your weakest subject and practice 15 focused questions today.",
    )
    val index = (LocalDate.now().dayOfMonth + tipOffset) % tips.size
    val tip = tips[index]

    Surface(
        color = tk.goldSoft,
        shape = RoundedCornerShape(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onNextTip)
            .testTag("study_tip_card"),
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = tk.accent, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = language.text("आज की तैयारी टिप", "Daily Study Tip"),
                    color = tk.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = language.text(tip.first, tip.second),
                    color = tk.warning,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = tk.accent, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SupportQuickBannerCard(
    language: AppLanguage,
    onClick: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    Surface(
        color = tk.primarySoft,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, tk.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_support_banner_card"),
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(tk.primary),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = stringResource(R.string.support_cd),
                    tint = tk.onPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = language.text("कोई कमी दिखी या सुझाव है?", "Found a bug or have feedback?"),
                    color = tk.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = language.text(
                        "गलत प्रश्न, ऐप बग या नया सुझाव यहाँ भेजें",
                        "Report issues, wrong questions, or share ideas",
                    ),
                    color = tk.textSecondary,
                    fontSize = 11.5.sp,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = tk.primary,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = language.text("पूछें", "Ask"),
                    color = tk.onPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}
