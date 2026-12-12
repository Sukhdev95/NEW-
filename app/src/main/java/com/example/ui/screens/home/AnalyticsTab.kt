package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PerformanceAnalyticsBundle
import com.example.data.model.SubjectAnalyticsItem
import com.example.data.model.TrendAttemptDto
import com.example.data.model.UiState
import com.example.data.prefs.AppLanguage
import com.example.data.repository.AnalyticsRevisionRepository
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.formatIsoDate
import com.example.ui.components.formatMarks
import com.example.ui.theme.TestKoshColors
import com.example.ui.theme.TestKoshTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    repository: AnalyticsRevisionRepository,
    language: AppLanguage,
    onBack: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UiState<PerformanceAnalyticsBundle>>(UiState.Loading) }

    fun load() {
        scope.launch {
            state = UiState.Loading
            state = runCatching { repository.loadPerformanceAnalytics() }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message ?: "Failed to load analytics") },
                )
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = tk.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tk.surface,
                    titleContentColor = tk.primary,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("analytics_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = tk.primary,
                        )
                    }
                },
                title = {
                    Text(
                        text = language.text("प्रदर्शन विश्लेषण", "Performance Analytics"),
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            AnalyticsTab(
                state = state,
                language = language,
                onRetry = ::load,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsTab(
    state: UiState<PerformanceAnalyticsBundle>,
    language: AppLanguage,
    onRetry: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    var trendLimit by remember { mutableIntStateOf(10) }
    var showAllSubjects by remember { mutableStateOf(false) }
    var showOnlyWeakTopics by remember { mutableStateOf(false) }
    var showAllTopics by remember { mutableStateOf(false) }

    when (state) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> ErrorStateView(
            message = language.text("एनालिटिक्स लोड नहीं हो सका।", "Could not load analytics."),
            retryLabel = language.text("पुनः प्रयास करें", "Retry"),
            onRetry = onRetry,
        )
        is UiState.Success -> {
            val bundle = state.data
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    AnalyticsHeroBanner(bundle = bundle, language = language)
                }

                if (bundle.topics.isEmpty() && bundle.trendAttempts.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = language.text("अभी प्रदर्शन का डेटा उपलब्ध नहीं है", "Performance data not available yet"),
                            subtitle = language.text(
                                "कुछ प्रश्न हल करने के बाद यहाँ Accuracy, विषय और टॉपिक रिपोर्ट दिखेगी।",
                                "Attempt some tests to unlock accuracy, subject, and topic insights.",
                            ),
                            icon = Icons.Rounded.Insights,
                        )
                    }
                } else {
                    if (bundle.topics.isNotEmpty()) {
                        item {
                            OverallPerformanceGrid(bundle = bundle, language = language)
                        }
                    }

                    item {
                        PerformanceTrendSection(
                            trendAttempts = bundle.trendAttempts,
                            limit = trendLimit,
                            onLimitChange = { trendLimit = it },
                            language = language,
                        )
                    }

                    if (bundle.strongestSubject != null && bundle.weakestSubject != null) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = language.text("आपकी तैयारी की स्थिति", "Your Learning Insights"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tk.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                InsightSubjectCard(
                                    label = language.text("सबसे मजबूत विषय", "Strongest Subject"),
                                    subject = bundle.strongestSubject,
                                    color = tk.success,
                                    isUp = true,
                                )
                                InsightSubjectCard(
                                    label = language.text("अधिक अभ्यास आवश्यक", "Needs More Practice"),
                                    subject = bundle.weakestSubject,
                                    color = tk.warning,
                                    isUp = false,
                                )
                            }
                        }
                    }

                    if (bundle.subjects.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = language.text("विषय के अनुसार प्रदर्शन", "Subject-wise Performance"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tk.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                val visibleSubjects = if (showAllSubjects) bundle.subjects else bundle.subjects.take(4)
                                visibleSubjects.forEach { subj ->
                                    SubjectPerformanceCard(subj)
                                }
                                if (bundle.subjects.size > 4) {
                                    TextButton(onClick = { showAllSubjects = !showAllSubjects }) {
                                        Icon(
                                            if (showAllSubjects) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (showAllSubjects) "Show fewer subjects" else "View all ${bundle.subjects.size} subjects"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (bundle.recommendedActions.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = language.text("सुधार के सुझाव", "Recommended Actions"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tk.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                bundle.recommendedActions.take(4).forEach { action ->
                                    Surface(
                                        color = if (action.isWarning) tk.warningSoft else tk.successSoft,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(
                                                action.title,
                                                fontWeight = FontWeight.Bold,
                                                color = if (action.isWarning) tk.warning else tk.success,
                                                fontSize = 14.sp,
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(action.subtitle, fontSize = 12.sp, color = tk.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (bundle.topics.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = language.text("टॉपिक के अनुसार प्रदर्शन", "Topic-wise Performance"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tk.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !showOnlyWeakTopics,
                                        onClick = { showOnlyWeakTopics = false },
                                        label = { Text(language.text("सभी टॉपिक", "All Topics")) },
                                    )
                                    FilterChip(
                                        selected = showOnlyWeakTopics,
                                        onClick = { showOnlyWeakTopics = true },
                                        label = { Text(language.text("अभ्यास आवश्यक", "Needs Practice")) },
                                    )
                                }
                                val list = if (showOnlyWeakTopics) bundle.weakTopics else bundle.topics
                                val visibleTopics = if (showAllTopics) list else list.take(5)
                                if (visibleTopics.isEmpty()) {
                                    Text(
                                        text = language.text("इस फ़िल्टर में कोई टॉपिक नहीं मिला।", "No topics match this filter yet."),
                                        color = tk.textMuted,
                                        fontSize = 12.5.sp,
                                    )
                                } else {
                                    visibleTopics.forEach { t ->
                                        val c = t.correctAnswers ?: 0
                                        val w = t.wrongAnswers ?: 0
                                        val att = c + w
                                        val acc = if (att == 0) 0.0 else (c.toDouble() / att) * 100.0
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(containerColor = tk.surface),
                                            border = BorderStroke(1.dp, tk.border),
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(t.topicName ?: "Topic", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                        Text(t.subjectName ?: "", fontSize = 11.5.sp, color = tk.textSecondary)
                                                    }
                                                    Text(
                                                        "${String.format("%.0f", acc)}%",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (acc >= 70) tk.success else if (acc >= 45) tk.accent else tk.error,
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                LinearProgressIndicator(
                                                    progress = { (acc / 100.0).toFloat().coerceIn(0f, 1f) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(4.dp)),
                                                    color = if (acc >= 70) tk.success else tk.primary,
                                                    trackColor = tk.border,
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    "✓ $c   ✗ $w   — ${t.unansweredQuestions ?: 0}",
                                                    fontSize = 11.5.sp,
                                                    color = tk.textSecondary,
                                                )
                                            }
                                        }
                                    }
                                    if (list.size > 5) {
                                        TextButton(onClick = { showAllTopics = !showAllTopics }) {
                                            Text(if (showAllTopics) "Show less" else "View all ${list.size} topics")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsHeroBanner(bundle: PerformanceAnalyticsBundle, language: AppLanguage) {
    val tk = TestKoshTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(tk.primary, tk.primary.copy(alpha = 0.85f))))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = language.text("प्रदर्शन विश्लेषण", "Performance Analytics"),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${bundle.totalQuestions} ${language.text("प्रश्न विश्लेषित", "Questions Analysed")}",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                )
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                CircularProgressIndicator(
                    progress = { (bundle.overallAccuracy / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    color = tk.accent,
                    trackColor = Color.White.copy(alpha = 0.2f),
                    strokeWidth = 6.dp,
                )
                Text(
                    text = if (bundle.totalAttempted == 0) "—" else "${bundle.overallAccuracy.toInt()}%",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun OverallPerformanceGrid(bundle: PerformanceAnalyticsBundle, language: AppLanguage) {
    val tk = TestKoshTheme.colors
    val cards = listOf(
        Triple(language.text("कुल प्रश्न", "Total Questions"), "${bundle.totalQuestions}", tk.primary),
        Triple(language.text("सटीकता", "Accuracy"), if (bundle.totalAttempted == 0) "—" else "${String.format("%.1f", bundle.overallAccuracy)}%", tk.accent),
        Triple(language.text("सही उत्तर", "Correct Answers"), "${bundle.totalCorrect}", tk.success),
        Triple(language.text("गलत उत्तर", "Wrong Answers"), "${bundle.totalWrong}", tk.error),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (label, valText, color) ->
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = tk.surface),
                        border = BorderStroke(1.dp, tk.border),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(valText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color)
                            Text(label, fontSize = 12.sp, color = tk.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PerformanceTrendSection(
    trendAttempts: List<TrendAttemptDto>,
    limit: Int,
    onLimitChange: (Int) -> Unit,
    language: AppLanguage,
) {
    val tk = TestKoshTheme.colors
    val recent = if (limit == 0) trendAttempts else trendAttempts.takeLast(limit)
    val scores = recent.map { t ->
        val max = t.totalMarks ?: 0.0
        val obt = t.obtainedMarks ?: 0.0
        if (max <= 0.0) 0.0 else (obt / max) * 100.0
    }
    val accuracies = recent.map { t ->
        val c = t.correctAnswers ?: 0
        val w = t.wrongAnswers ?: 0
        val att = c + w
        if (att == 0) null else (c.toDouble() / att) * 100.0
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = language.text("प्रदर्शन में बदलाव", "Performance Trend"),
                style = MaterialTheme.typography.titleMedium,
                color = tk.primary,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5 to "Last 5", 10 to "Last 10", 0 to "All").forEach { (k, lbl) ->
                    FilterChip(
                        selected = limit == k,
                        onClick = { onLimitChange(k) },
                        label = { Text(lbl) },
                        modifier = Modifier.testTag("trend_limit_$k"),
                    )
                }
            }
            if (scores.isEmpty()) {
                Text(
                    text = language.text("ट्रेंड देखने के लिए कम से कम 1 टेस्ट पूरा करें।", "Complete at least 1 test to view trend chart."),
                    color = tk.textMuted,
                    fontSize = 12.5.sp,
                )
            } else {
                PerformanceTrendCanvas(scores = scores, accuracies = accuracies, colors = tk)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TrendLegendItem(tk.primary, language.text("स्कोर %", "Score %"))
                    TrendLegendItem(tk.accent, language.text("सटीकता %", "Accuracy %"))
                }
                val best = scores.maxOrNull() ?: 0.0
                val low = scores.minOrNull() ?: 0.0
                val delta = if (scores.size >= 2) scores.last() - scores.first() else 0.0
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniTrendStat(language.text("सर्वश्रेष्ठ", "Best"), "${best.toInt()}%", tk.success, Modifier.weight(1f))
                    MiniTrendStat(language.text("न्यूनतम", "Lowest"), "${low.toInt()}%", tk.error, Modifier.weight(1f))
                    MiniTrendStat(
                        language.text("बदलाव", "Change"),
                        "${if (delta >= 0) "+" else ""}${delta.toInt()}%",
                        if (delta >= 0) tk.success else tk.error,
                        Modifier.weight(1f),
                    )
                }
                recent.reversed().take(4).forEach { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = t.testTitle ?: "Test",
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                            fontSize = 12.sp,
                        )
                        Text(
                            text = "${formatMarks(t.obtainedMarks ?: 0.0)}/${formatMarks(t.totalMarks ?: 0.0)} • ${formatIsoDate(t.submittedAt)}",
                            fontSize = 11.5.sp,
                            color = tk.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformanceTrendCanvas(
    scores: List<Double>,
    accuracies: List<Double?>,
    colors: TestKoshColors,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
    ) {
        val leftPad = 16f
        val rightPad = 16f
        val topPad = 14f
        val bottomPad = 14f
        val w = size.width - leftPad - rightPad
        val h = size.height - topPad - bottomPad

        for (i in 0..4) {
            val y = topPad + h * i / 4f
            drawLine(
                color = colors.border,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 2f,
            )
        }

        fun drawSeries(vals: List<Double?>, lineColor: Color) {
            var prev: Offset? = null
            vals.forEachIndexed { idx, v ->
                if (v == null) {
                    prev = null
                } else {
                    val x = if (vals.size == 1) leftPad + w / 2f else leftPad + w * idx / (vals.size - 1)
                    val bounded = v.coerceIn(0.0, 100.0).toFloat()
                    val y = topPad + h * (1f - bounded / 100f)
                    val pt = Offset(x, y)
                    prev?.let { p ->
                        drawLine(color = lineColor, start = p, end = pt, strokeWidth = 6f, cap = StrokeCap.Round)
                    }
                    drawCircle(color = lineColor, radius = 8f, center = pt)
                    prev = pt
                }
            }
        }

        drawSeries(scores, colors.primary)
        drawSeries(accuracies, colors.accent)
    }
}

@Composable
private fun TrendLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(18.dp).height(3.dp).background(color))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 12.sp)
    }
}

@Composable
private fun MiniTrendStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val tk = TestKoshTheme.colors
    Surface(color = tk.background, shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = color, fontSize = 14.sp)
            Text(label, fontSize = 10.5.sp, color = tk.textSecondary)
        }
    }
}

@Composable
private fun InsightSubjectCard(label: String, subject: SubjectAnalyticsItem, color: Color, isUp: Boolean) {
    val tk = TestKoshTheme.colors
    Surface(
        color = tk.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tk.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (isUp) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                contentDescription = null,
                tint = color,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontSize = 11.sp, color = tk.textSecondary)
                Text(subject.subjectName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = tk.textPrimary)
            }
            Text("${subject.accuracy.toInt()}%", fontWeight = FontWeight.ExtraBold, color = color, fontSize = 16.sp)
        }
    }
}

@Composable
private fun SubjectPerformanceCard(subject: SubjectAnalyticsItem) {
    val tk = TestKoshTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(subject.subjectName, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${String.format("%.1f", subject.accuracy)}%", fontWeight = FontWeight.Bold, color = tk.primary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (subject.accuracy / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = tk.primary,
                trackColor = tk.border,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "✓ ${subject.correctAnswers}   ✗ ${subject.wrongAnswers}   — ${subject.unansweredQuestions}",
                fontSize = 11.5.sp,
                color = tk.textSecondary,
            )
        }
    }
}
