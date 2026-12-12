package com.example.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LeaderboardBundle
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardMetric
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.TestListItem
import com.example.data.model.UiState
import com.example.data.prefs.AppLanguage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.formatMarks
import com.example.ui.theme.TestKoshTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardTab(
    state: UiState<LeaderboardBundle>,
    period: LeaderboardPeriod,
    metric: LeaderboardMetric,
    selectedTestId: String?,
    testsState: UiState<List<TestListItem>>,
    language: AppLanguage,
    onSelectPeriod: (LeaderboardPeriod) -> Unit,
    onSelectMetric: (LeaderboardMetric) -> Unit,
    onSelectTestFilter: (String?) -> Unit,
    onRetry: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showTestPickerSheet by remember { mutableStateOf(false) }
    var showXpRulesDialog by remember { mutableStateOf(false) }
    var inspectedEntry by remember { mutableStateOf<RankedEntry?>(null) }

    val availableTests = remember(testsState) {
        (testsState as? UiState.Success)?.data.orEmpty()
    }
    val selectedTestTitle = remember(availableTests, selectedTestId, language.isHindi) {
        if (selectedTestId == null) {
            null
        } else {
            availableTests.firstOrNull { it.id == selectedTestId }?.displayTitle(language.isHindi)
        }
    }

    when (state) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> ErrorStateView(
            message = language.text(
                "लीडरबोर्ड लोड नहीं हो सका। कृपया पुनः प्रयास करें।",
                "Could not load leaderboard. Please try again.",
            ),
            retryLabel = language.text("पुनः प्रयास करें", "Retry"),
            onRetry = onRetry,
        )
        is UiState.Success -> {
            val bundle = state.data

            val rankedEntries by remember(bundle.entries, metric) {
                derivedStateOf {
                    val sorted = when (metric) {
                        LeaderboardMetric.XP -> bundle.entries.sortedWith(
                            compareByDescending<LeaderboardEntry> { it.xpPoints }
                                .thenByDescending { it.percentage }
                                .thenByDescending { it.accuracy }
                                .thenByDescending { it.testsCompleted }
                        )
                        LeaderboardMetric.SCORE -> bundle.entries.sortedWith(
                            compareByDescending<LeaderboardEntry> { it.percentage }
                                .thenByDescending { it.xpPoints }
                                .thenByDescending { it.accuracy }
                        )
                        LeaderboardMetric.ACCURACY -> bundle.entries.sortedWith(
                            compareByDescending<LeaderboardEntry> { it.accuracy }
                                .thenByDescending { it.totalCorrect }
                                .thenByDescending { it.xpPoints }
                        )
                    }
                    sorted.mapIndexed { idx, entry ->
                        RankedEntry(displayRank = idx + 1, entry = entry)
                    }
                }
            }

            val myRanked by remember(rankedEntries, bundle.myEntry) {
                derivedStateOf {
                    rankedEntries.firstOrNull { it.entry.isCurrentUser }
                        ?: bundle.myEntry?.let { RankedEntry(displayRank = it.rank.coerceAtLeast(1), entry = it) }
                }
            }

            val leaderValue = remember(rankedEntries, metric) {
                val top = rankedEntries.firstOrNull()?.entry
                when (metric) {
                    LeaderboardMetric.XP -> (top?.xpPoints ?: 1).toFloat().coerceAtLeast(1f)
                    LeaderboardMetric.SCORE -> (top?.percentage ?: 100.0).toFloat().coerceAtLeast(1f)
                    LeaderboardMetric.ACCURACY -> (top?.accuracy ?: 100.0).toFloat().coerceAtLeast(1f)
                }
            }

            val filteredEntries by remember(rankedEntries, searchQuery) {
                derivedStateOf {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) rankedEntries
                    else rankedEntries.filter { it.entry.displayName.lowercase().contains(q) }
                }
            }

            val showPodium = searchQuery.isBlank() && rankedEntries.isNotEmpty()
            val listEntries = if (showPodium && rankedEntries.size > 3) {
                filteredEntries.drop(3)
            } else if (showPodium) {
                emptyList()
            } else {
                filteredEntries
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "hero_standing") {
                        LeaderboardHeroCard(
                            myRanked = myRanked,
                            totalParticipants = bundle.totalParticipants,
                            metric = metric,
                            language = language,
                            onRefresh = onRetry,
                            onShowXpRules = { showXpRulesDialog = true },
                            onInspectSelf = { myRanked?.let { inspectedEntry = it } },
                        )
                    }

                    item(key = "period_switcher") {
                        PeriodSegmentedControl(
                            selected = period,
                            language = language,
                            onSelect = onSelectPeriod,
                        )
                    }

                    item(key = "metric_and_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MetricFilterChip(
                                    selected = metric == LeaderboardMetric.XP,
                                    label = language.text("XP रैंक", "XP Points"),
                                    icon = Icons.Rounded.Bolt,
                                    testTag = "leaderboard_metric_xp",
                                    onClick = { onSelectMetric(LeaderboardMetric.XP) },
                                )
                                MetricFilterChip(
                                    selected = metric == LeaderboardMetric.SCORE,
                                    label = language.text("स्कोर %", "Score %"),
                                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                    testTag = "leaderboard_metric_score",
                                    onClick = { onSelectMetric(LeaderboardMetric.SCORE) },
                                )
                                MetricFilterChip(
                                    selected = metric == LeaderboardMetric.ACCURACY,
                                    label = language.text("सटीकता %", "Accuracy %"),
                                    icon = Icons.Rounded.Speed,
                                    testTag = "leaderboard_metric_accuracy",
                                    onClick = { onSelectMetric(LeaderboardMetric.ACCURACY) },
                                )
                                FilterChip(
                                    selected = selectedTestId != null,
                                    onClick = { showTestPickerSheet = true },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.FilterList,
                                            contentDescription = stringResource(R.string.leaderboard_filter_test_cd),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = selectedTestTitle ?: language.text("सभी टेस्ट", "All Tests"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 150.dp),
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = tk.primarySoft,
                                        selectedLabelColor = tk.primary,
                                        selectedLeadingIconColor = tk.primary,
                                    ),
                                    modifier = Modifier.testTag("leaderboard_test_filter_chip"),
                                )
                                IconButton(
                                    onClick = {
                                        searchVisible = !searchVisible
                                        if (!searchVisible) searchQuery = ""
                                    },
                                    modifier = Modifier.testTag("leaderboard_search_toggle_button"),
                                ) {
                                    Icon(
                                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.leaderboard_search_cd),
                                        tint = if (searchVisible) tk.primary else tk.textSecondary,
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = searchVisible,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            language.text(
                                                "छात्र का नाम खोजें...",
                                                "Search aspirant by name...",
                                            ),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Search, contentDescription = null)
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = stringResource(R.string.clear_search_cd),
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("leaderboard_search_input"),
                                )
                            }
                        }
                    }

                    if (!bundle.isGlobalRpcAvailable) {
                        item(key = "global_sync_notice") {
                            GlobalLeaderboardNoticeCard(language = language)
                        }
                    }

                    if (rankedEntries.isEmpty()) {
                        item(key = "empty_leaderboard") {
                            EmptyStateView(
                                title = language.text(
                                    "इस अवधि में कोई रैंक डेटा नहीं मिला",
                                    "No rankings for this filter yet",
                                ),
                                subtitle = language.text(
                                    "लीडरबोर्ड पर अपनी रैंक बनाने के लिए कम से कम एक टेस्ट सबमिट करें।",
                                    "Complete and submit a test to appear on the TestKosh leaderboard.",
                                ),
                                icon = Icons.Outlined.EmojiEvents,
                            )
                        }
                    } else {
                        if (showPodium) {
                            item(key = "podium_section") {
                                TopThreePodium(
                                    topThree = rankedEntries.take(3),
                                    metric = metric,
                                    language = language,
                                    onInspectEntry = { inspectedEntry = it },
                                )
                            }
                        }

                        if (listEntries.isNotEmpty()) {
                            item(key = "list_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (showPodium) {
                                            language.text("अन्य शीर्ष प्रतियोगी", "All Aspirant Rankings")
                                        } else {
                                            language.text("खोज परिणाम", "Search Results")
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tk.primary,
                                    )
                                    Text(
                                        text = language.text(
                                            "${filteredEntries.size} प्रतियोगी",
                                            "${filteredEntries.size} participants",
                                        ),
                                        fontSize = 11.5.sp,
                                        color = tk.textSecondary,
                                    )
                                }
                            }

                            itemsIndexed(
                                items = listEntries,
                                key = { _, item -> "${item.entry.userId}_${metric.name}" },
                            ) { _, ranked ->
                                LeaderboardRankRow(
                                    ranked = ranked,
                                    metric = metric,
                                    leaderValue = leaderValue,
                                    language = language,
                                    onClick = { inspectedEntry = ranked },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        } else if (searchQuery.isNotBlank() && filteredEntries.isEmpty()) {
                            item(key = "no_search_match") {
                                Surface(
                                    color = tk.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tk.border),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = language.text(
                                            "\"$searchQuery\" नाम का कोई प्रतियोगी नहीं मिला।",
                                            "No aspirant matched \"$searchQuery\".",
                                        ),
                                        color = tk.textSecondary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTestPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTestPickerSheet = false },
            sheetState = sheetState,
            containerColor = tk.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = language.text("टेस्ट के अनुसार लीडरबोर्ड चुनें", "Filter Leaderboard by Test"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tk.primary,
                )
                Surface(
                    color = if (selectedTestId == null) tk.primarySoft else tk.background,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selectedTestId == null) tk.primary else tk.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelectTestFilter(null)
                            showTestPickerSheet = false
                        }
                        .testTag("test_filter_option_all"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = tk.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = language.text("सभी टेस्ट (समग्र रैंक)", "All Tests (Overall Standing)"),
                                fontWeight = FontWeight.Bold,
                                color = tk.textPrimary,
                            )
                            Text(
                                text = language.text(
                                    "सभी प्रकाशित टेस्ट का संयुक्त स्कोर",
                                    "Combined XP and marks across every test",
                                ),
                                fontSize = 12.sp,
                                color = tk.textSecondary,
                            )
                        }
                        if (selectedTestId == null) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tk.primary)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(availableTests, key = { _, test -> test.id }) { _, test ->
                        val isSelected = selectedTestId == test.id
                        Surface(
                            color = if (isSelected) tk.primarySoft else tk.surface,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, if (isSelected) tk.primary else tk.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable {
                                    onSelectTestFilter(test.id)
                                    showTestPickerSheet = false
                                }
                                .testTag("test_filter_option_${test.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = if (isSelected) tk.primary else tk.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = test.displayTitle(language.isHindi),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${test.totalQuestions} Qs • ${formatMarks(test.totalMarks)} ${language.text("अंक", "Marks")}",
                                        fontSize = 11.5.sp,
                                        color = tk.textSecondary,
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tk.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedEntry?.let { target ->
        val myCurrent = (state as? UiState.Success)?.data?.myEntry
        RankerDetailBottomSheet(
            target = target,
            myEntry = myCurrent,
            language = language,
            onDismiss = { inspectedEntry = null },
        )
    }

    if (showXpRulesDialog) {
        AlertDialog(
            onDismissRequest = { showXpRulesDialog = false },
            icon = {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tk.accent)
            },
            title = {
                Text(
                    language.text("TestKosh XP और रैंक नियम", "How TestKosh XP Works"),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    XpRuleLine(
                        title = "+25 XP",
                        desc = language.text("हर टेस्ट सबमिट करने पर", "Every submitted test attempt"),
                    )
                    XpRuleLine(
                        title = "+10 XP",
                        desc = language.text("प्रत्येक प्राप्त अंक पर", "Per positive mark scored"),
                    )
                    XpRuleLine(
                        title = "+5 XP",
                        desc = language.text("प्रत्येक सही उत्तर पर", "Per correct question answer"),
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = tk.border)
                    Text(
                        text = language.text(
                            "आप XP Points, Score %, या Accuracy % के आधार पर कभी भी रैंकिंग बदलकर अपनी तुलना कर सकते हैं।",
                            "Switch between XP Points, Score %, and Accuracy % anytime to compare performance from every angle.",
                        ),
                        fontSize = 12.sp,
                        color = tk.textSecondary,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showXpRulesDialog = false },
                    modifier = Modifier.testTag("close_xp_rules_button"),
                ) {
                    Text(language.text("समझ गया", "Got It"))
                }
            },
        )
    }
}

private data class RankedEntry(
    val displayRank: Int,
    val entry: LeaderboardEntry,
)

private data class TierInfo(
    val labelHi: String,
    val labelEn: String,
    val nextXpTarget: Int,
    val prevXpFloor: Int,
)

private fun tierForXp(xp: Int): TierInfo = when {
    xp < 250 -> TierInfo("नौसिखिया", "Rookie", 250, 0)
    xp < 1000 -> TierInfo("अभ्यासी", "Scholar", 1000, 250)
    xp < 2500 -> TierInfo("विजेता", "Achiever", 2500, 1000)
    xp < 5000 -> TierInfo("महारथी", "Master", 5000, 2500)
    else -> TierInfo("शीर्ष रैंकर", "Legend", (xp + 1000), 5000)
}

private fun formatMetricValue(entry: LeaderboardEntry, metric: LeaderboardMetric): String = when (metric) {
    LeaderboardMetric.XP -> "${entry.xpPoints} XP"
    LeaderboardMetric.SCORE -> "${String.format("%.1f", entry.percentage)}%"
    LeaderboardMetric.ACCURACY -> "${String.format("%.1f", entry.accuracy)}%"
}

private fun metricRawNumber(entry: LeaderboardEntry, metric: LeaderboardMetric): Float = when (metric) {
    LeaderboardMetric.XP -> entry.xpPoints.toFloat()
    LeaderboardMetric.SCORE -> entry.percentage.toFloat().coerceIn(0f, 100f)
    LeaderboardMetric.ACCURACY -> entry.accuracy.toFloat().coerceIn(0f, 100f)
}

@Composable
private fun LeaderboardHeroCard(
    myRanked: RankedEntry?,
    totalParticipants: Int,
    metric: LeaderboardMetric,
    language: AppLanguage,
    onRefresh: () -> Unit,
    onShowXpRules: () -> Unit,
    onInspectSelf: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val myEntry = myRanked?.entry
    val tier = tierForXp(myEntry?.xpPoints ?: 0)
    val xpRange = (tier.nextXpTarget - tier.prevXpFloor).coerceAtLeast(1)
    val xpProgress = (((myEntry?.xpPoints ?: 0) - tier.prevXpFloor).toFloat() / xpRange).coerceIn(0f, 1f)
    val animatedXpProgress by animateFloatAsState(
        targetValue = xpProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "xp_tier_progress",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tk.primary,
                        tk.primary.copy(alpha = 0.90f),
                        tk.accent.copy(alpha = 0.85f),
                    ),
                ),
            )
            .clickable(enabled = myRanked != null, onClick = onInspectSelf)
            .testTag("leaderboard_hero_card"),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.92f, size.height * 0.15f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.minDimension * 0.36f,
                center = Offset(size.width * 0.08f, size.height * 0.95f),
            )
        }

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = tk.rankGoldSoft,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = language.text(tier.labelHi, tier.labelEn),
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onShowXpRules,
                    modifier = Modifier.testTag("leaderboard_xp_info_button"),
                ) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = stringResource(R.string.leaderboard_help_cd),
                        tint = Color.White,
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("leaderboard_refresh_button"),
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.leaderboard_refresh_cd),
                        tint = Color.White,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = language.text("आपकी वर्तमान स्थिति", "Your Standing"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                    )
                    AnimatedContent(
                        targetState = myRanked,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "hero_rank_text",
                    ) { ranked ->
                        if (ranked == null) {
                            Text(
                                text = language.text("रैंक अभी सक्रिय नहीं", "Unranked"),
                                color = Color.White,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        } else {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "#${ranked.displayRank}",
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "/ $totalParticipants",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(bottom = 5.dp),
                                )
                            }
                        }
                    }
                    if (myEntry != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${myEntry.xpPoints} XP • ${myEntry.testsCompleted} ${language.text("टेस्ट", "Tests")} • ${formatMetricValue(myEntry, metric)}",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp)) {
                    CircularProgressIndicator(
                        progress = { ((myEntry?.accuracy ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxSize(),
                        color = tk.rankGoldSoft,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        strokeWidth = 6.dp,
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (myEntry == null) "—" else "${myEntry.accuracy.roundToInt()}%",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = language.text("सटीकता", "Acc"),
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 9.5.sp,
                        )
                    }
                }
            }

            if (myEntry != null) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = language.text("अगले लेवल की प्रगति", "Next Tier Progress"),
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 11.sp,
                        )
                        Text(
                            text = "${myEntry.xpPoints} / ${tier.nextXpTarget} XP",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedXpProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = tk.rankGoldSoft,
                        trackColor = Color.White.copy(alpha = 0.2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodSegmentedControl(
    selected: LeaderboardPeriod,
    language: AppLanguage,
    onSelect: (LeaderboardPeriod) -> Unit,
) {
    val tk = TestKoshTheme.colors
    val options = listOf(
        LeaderboardPeriod.WEEKLY to language.text("साप्ताहिक", "Weekly"),
        LeaderboardPeriod.MONTHLY to language.text("मासिक", "Monthly"),
        LeaderboardPeriod.ALL_TIME to language.text("ऑल टाइम", "All Time"),
    )
    Surface(
        color = tk.surfaceSoft,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, tk.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { (periodOption, label) ->
                val isSelected = selected == periodOption
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) tk.primary else Color.Transparent,
                    animationSpec = tween(220),
                    label = "period_bg_${periodOption.name}",
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) tk.onPrimary else tk.textSecondary,
                    animationSpec = tween(220),
                    label = "period_text_${periodOption.name}",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .clickable { onSelect(periodOption) }
                        .testTag("leaderboard_period_${periodOption.rpcValue}"),
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricFilterChip(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = tk.primarySoft,
            selectedLabelColor = tk.primary,
            selectedLeadingIconColor = tk.primary,
        ),
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
private fun TopThreePodium(
    topThree: List<RankedEntry>,
    metric: LeaderboardMetric,
    language: AppLanguage,
    onInspectEntry: (RankedEntry) -> Unit,
) {
    val tk = TestKoshTheme.colors
    val scaleAnim = remember { Animatable(0.88f) }
    LaunchedEffect(topThree.firstOrNull()?.entry?.userId, metric) {
        scaleAnim.snapTo(0.88f)
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scaleAnim.value)
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = tk.rankGold,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = language.text("शीर्ष विजेता मंच", "Champions Podium"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tk.primary,
                    )
                }
                Text(
                    text = language.text("तुलना के लिए टैप करें", "Tap to compare"),
                    fontSize = 11.sp,
                    color = tk.textMuted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (second != null) {
                        PodiumColumn(
                            ranked = second,
                            metric = metric,
                            medalColor = tk.rankSilver,
                            medalSoft = tk.rankSilverSoft,
                            pedestalHeight = 58.dp,
                            avatarSize = 50.dp,
                            isChampion = false,
                            language = language,
                            onClick = { onInspectEntry(second) },
                        )
                    }
                }
                Box(modifier = Modifier.weight(1.12f)) {
                    if (first != null) {
                        PodiumColumn(
                            ranked = first,
                            metric = metric,
                            medalColor = tk.rankGold,
                            medalSoft = tk.rankGoldSoft,
                            pedestalHeight = 78.dp,
                            avatarSize = 62.dp,
                            isChampion = true,
                            language = language,
                            onClick = { onInspectEntry(first) },
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (third != null) {
                        PodiumColumn(
                            ranked = third,
                            metric = metric,
                            medalColor = tk.rankBronze,
                            medalSoft = tk.rankBronzeSoft,
                            pedestalHeight = 46.dp,
                            avatarSize = 48.dp,
                            isChampion = false,
                            language = language,
                            onClick = { onInspectEntry(third) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    ranked: RankedEntry,
    metric: LeaderboardMetric,
    medalColor: Color,
    medalSoft: Color,
    pedestalHeight: Dp,
    avatarSize: Dp,
    isChampion: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val entry = ranked.entry
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(top = 4.dp)
            .testTag("podium_rank_${ranked.displayRank}"),
    ) {
        if (isChampion) {
            Icon(
                imageVector = Icons.Rounded.MilitaryTech,
                contentDescription = language.text("शीर्ष रैंक 1", "Rank 1 Champion"),
                tint = medalColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(medalSoft)
                .border(2.5.dp, medalColor, CircleShape),
        ) {
            Text(
                text = entry.initials,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isChampion) 18.sp else 15.sp,
                color = medalColor,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (entry.isCurrentUser) {
                "${entry.displayName} (${language.text("आप", "You")})"
            } else {
                entry.displayName
            },
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (entry.isCurrentUser) tk.primary else tk.textPrimary,
        )

        Spacer(modifier = Modifier.height(3.dp))

        Surface(
            color = medalSoft,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = formatMetricValue(entry, metric),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = medalColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeight)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            medalColor.copy(alpha = 0.24f),
                            medalSoft.copy(alpha = 0.7f),
                        ),
                    ),
                )
                .border(
                    width = 1.dp,
                    color = medalColor.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                ),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "#${ranked.displayRank}",
                    fontSize = if (isChampion) 20.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = medalColor,
                )
                Text(
                    text = "${entry.testsCompleted} ${language.text("टेस्ट", "tests")}",
                    fontSize = 10.sp,
                    color = tk.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRankRow(
    ranked: RankedEntry,
    metric: LeaderboardMetric,
    leaderValue: Float,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tk = TestKoshTheme.colors
    val entry = ranked.entry
    val barFraction = (metricRawNumber(entry, metric) / leaderValue).coerceIn(0.05f, 1f)
    val animatedBar by animateFloatAsState(
        targetValue = barFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "rank_row_bar_${entry.userId}",
    )

    val badgeColor = when (ranked.displayRank) {
        1 -> tk.rankGold
        2 -> tk.rankSilver
        3 -> tk.rankBronze
        else -> if (entry.isCurrentUser) tk.primary else tk.textSecondary
    }
    val badgeBg = when (ranked.displayRank) {
        1 -> tk.rankGoldSoft
        2 -> tk.rankSilverSoft
        3 -> tk.rankBronzeSoft
        else -> if (entry.isCurrentUser) tk.primarySoft else tk.surfaceSoft
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("leaderboard_row_${entry.userId}"),
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (entry.isCurrentUser) tk.primarySoft.copy(alpha = 0.45f) else tk.surface,
        ),
        border = BorderStroke(
            width = if (entry.isCurrentUser) 1.5.dp else 1.dp,
            color = if (entry.isCurrentUser) tk.primary else tk.border,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
            ) {
                Text(
                    text = "#${ranked.displayRank}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (entry.isCurrentUser) tk.primary else tk.surfaceSoft),
            ) {
                Text(
                    text = entry.initials,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (entry.isCurrentUser) tk.onPrimary else tk.primary,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = entry.displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = tk.textPrimary,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.isCurrentUser) {
                        Surface(
                            color = tk.primary,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = language.text("आप", "YOU"),
                                color = tk.onPrimary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "${entry.testsCompleted} ${language.text("टेस्ट", "tests")} • " +
                        "${String.format("%.1f", entry.accuracy)}% ${language.text("सटीकता", "acc")}",
                    fontSize = 11.5.sp,
                    color = tk.textSecondary,
                )

                LinearProgressIndicator(
                    progress = { animatedBar },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (entry.isCurrentUser) tk.primary else tk.accent,
                    trackColor = tk.border,
                    strokeCap = StrokeCap.Round,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatMetricValue(entry, metric),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = if (entry.isCurrentUser) tk.primary else tk.textPrimary,
                )
                Text(
                    text = "${formatMarks(entry.totalObtainedMarks)}/${formatMarks(entry.totalMaxMarks)}",
                    fontSize = 10.5.sp,
                    color = tk.textMuted,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RankerDetailBottomSheet(
    target: RankedEntry,
    myEntry: LeaderboardEntry?,
    language: AppLanguage,
    onDismiss: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val entry = target.entry
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val avgMinutes = (entry.avgTimeSeconds / 60).coerceAtLeast(0)
    val avgRemSec = (entry.avgTimeSeconds % 60).coerceAtLeast(0)
    val avgTimeText = if (entry.avgTimeSeconds <= 0) "—" else "${avgMinutes}m ${avgRemSec}s"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tk.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(tk.primarySoft)
                        .border(2.dp, tk.primary, CircleShape),
                ) {
                    Text(
                        text = entry.initials,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = tk.primary,
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = entry.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (entry.isCurrentUser) {
                            Surface(color = tk.primary, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = language.text("आप", "YOU"),
                                    color = tk.onPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    val tier = tierForXp(entry.xpPoints)
                    Text(
                        text = "#${target.displayRank} • ${language.text(tier.labelHi, tier.labelEn)} • ${entry.xpPoints} XP",
                        fontSize = 13.sp,
                        color = tk.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailMetricTile(
                    icon = Icons.Rounded.Star,
                    label = language.text("औसत स्कोर", "Score %"),
                    value = "${String.format("%.1f", entry.percentage)}%",
                    accent = tk.primary,
                    modifier = Modifier.weight(1f),
                )
                DetailMetricTile(
                    icon = Icons.Rounded.Speed,
                    label = language.text("सटीकता", "Accuracy"),
                    value = "${String.format("%.1f", entry.accuracy)}%",
                    accent = tk.success,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailMetricTile(
                    icon = Icons.Rounded.Quiz,
                    label = language.text("कुल टेस्ट", "Tests Done"),
                    value = "${entry.testsCompleted}",
                    accent = tk.info,
                    modifier = Modifier.weight(1f),
                )
                DetailMetricTile(
                    icon = Icons.Rounded.Timer,
                    label = language.text("औसत समय", "Avg Time"),
                    value = avgTimeText,
                    accent = tk.accent,
                    modifier = Modifier.weight(1f),
                )
            }

            if (myEntry != null && !entry.isCurrentUser) {
                Surface(
                    color = tk.surfaceSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tk.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = language.text("आपसे तुलना", "Head-to-Head vs You"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = tk.primary,
                        )
                        ComparisonBarRow(
                            label = "XP",
                            leftLabel = "${entry.displayName.split(" ").first()}: ${entry.xpPoints}",
                            rightLabel = "${language.text("आप", "You")}: ${myEntry.xpPoints}",
                            leftVal = entry.xpPoints.toFloat(),
                            rightVal = myEntry.xpPoints.toFloat(),
                        )
                        ComparisonBarRow(
                            label = language.text("सटीकता", "Accuracy"),
                            leftLabel = "${entry.accuracy.roundToInt()}%",
                            rightLabel = "${myEntry.accuracy.roundToInt()}%",
                            leftVal = entry.accuracy.toFloat(),
                            rightVal = myEntry.accuracy.toFloat(),
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("close_ranker_detail_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(language.text("बंद करें", "Close"))
            }
        }
    }
}

@Composable
private fun DetailMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val tk = TestKoshTheme.colors
    Surface(
        color = tk.background,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tk.border),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = tk.textPrimary)
                Text(label, fontSize = 11.sp, color = tk.textSecondary)
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    leftLabel: String,
    rightLabel: String,
    leftVal: Float,
    rightVal: Float,
) {
    val tk = TestKoshTheme.colors
    val total = (leftVal + rightVal).coerceAtLeast(1f)
    val leftRatio = (leftVal / total).coerceIn(0.15f, 0.85f)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(leftLabel, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = tk.accent)
            Text(label, fontSize = 11.sp, color = tk.textMuted)
            Text(rightLabel, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = tk.primary)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp)),
        ) {
            Box(modifier = Modifier.weight(leftRatio).fillMaxSize().background(tk.accent))
            Box(modifier = Modifier.weight(1f - leftRatio).fillMaxSize().background(tk.primary))
        }
    }
}

@Composable
private fun GlobalLeaderboardNoticeCard(language: AppLanguage) {
    val tk = TestKoshTheme.colors
    Surface(
        color = tk.infoSoft,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tk.info.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_global_notice_card"),
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = tk.info,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = language.text("व्यक्तिगत रैंक लाइव है", "Live Personal Standing"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = tk.info,
                )
                Text(
                    text = language.text(
                        "अभी आपका वास्तविक XP और स्कोर दिखाया जा रहा है। सभी छात्रों की ग्लोबल रैंकिंग के लिए Supabase पर 009_leaderboard_rpc.sql लागू करें।",
                        "Showing your real XP and test score. Deploy 009_leaderboard_rpc.sql on Supabase to display cross-student rankings.",
                    ),
                    fontSize = 11.5.sp,
                    color = tk.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun XpRuleLine(title: String, desc: String) {
    val tk = TestKoshTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = tk.accentSoft, shape = RoundedCornerShape(8.dp)) {
            Text(
                text = title,
                color = tk.accent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Text(desc, fontSize = 13.sp, color = tk.textPrimary)
    }
}
