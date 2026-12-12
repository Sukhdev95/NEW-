package com.example.ui.screens.result

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AttemptReviewItem
import com.example.data.model.UiState
import com.example.data.prefs.AppLanguage
import com.example.data.repository.AttemptResultBundle
import com.example.data.repository.CatalogRepository
import com.example.data.repository.TestRepository
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.formatDurationSeconds
import com.example.ui.components.formatIsoDate
import com.example.ui.components.formatMarks
import com.example.ui.theme.TestKoshTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    attemptId: String,
    testTitle: String,
    testRepository: TestRepository,
    language: AppLanguage,
    onBack: () -> Unit,
    onReviewAnswers: (attemptId: String, testTitle: String) -> Unit,
    onReattemptTest: (testId: String, title: String, durationMinutes: Int, totalMarks: Int) -> Unit,
    onOpenRevision: () -> Unit,
    onBackToHome: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<AttemptResultBundle>>(UiState.Loading) }

    LaunchedEffect(attemptId, reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { testRepository.loadAttemptResult(attemptId, testTitle) }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load result") },
            )
    }

    Scaffold(
        containerColor = tk.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tk.surface, titleContentColor = tk.primary),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("result_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(language.text("टेस्ट परिणाम", "Test Result")) },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(
                    message = language.text("परिणाम लोड नहीं हो सका।", "Could not load result."),
                    onRetry = { reloadKey++ },
                )
                is UiState.Success -> {
                    val bundle = state.data
                    val a = bundle.attempt
                    val totalQ = a.totalQuestions ?: 0
                    val correct = a.correctAnswers ?: 0
                    val wrong = a.wrongAnswers ?: 0
                    val skipped = a.unansweredQuestions ?: 0
                    val attempted = a.attemptedQuestions ?: (correct + wrong)
                    val obtained = a.obtainedMarks ?: 0.0
                    val totalMarks = a.totalMarks ?: 0.0
                    val pct = if (totalMarks > 0.0) (obtained / totalMarks) * 100.0 else 0.0
                    val accuracy = if (attempted > 0) (correct.toDouble() / attempted) * 100.0 else 0.0

                    val verdict = when {
                        pct >= 80.0 -> language.text("उत्कृष्ट प्रदर्शन!", "Outstanding Performance!")
                        pct >= 60.0 -> language.text("बहुत अच्छा प्रयास!", "Great Effort!")
                        pct >= 40.0 -> language.text("अच्छी शुरुआत, सुधार जारी रखें", "Good Progress, Keep Improving")
                        else -> language.text("रिवीजन से और बेहतर करें", "Needs Focused Revision")
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(tk.primary, tk.primary.copy(alpha = 0.85f))))
                                .padding(18.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = bundle.testTitle,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            val summary = "TestKosh Result - ${bundle.testTitle}\n" +
                                                "Score: ${formatMarks(obtained)}/${formatMarks(totalMarks)} (${String.format("%.1f", pct)}%)\n" +
                                                "Correct: $correct | Wrong: $wrong | Skipped: $skipped | Accuracy: ${String.format("%.1f", accuracy)}%"
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("TestKosh Result", summary))
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    language.text("स्कोर कार्ड कॉपी हो गया!", "Scorecard copied to clipboard!"),
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("copy_scorecard_button"),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy result", tint = Color.White)
                                    }
                                }
                                Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        text = verdict,
                                        color = tk.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = formatMarks(obtained),
                                        color = Color.White,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = " / ${formatMarks(totalMarks)} (${String.format("%.1f", pct)}%)",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(bottom = 5.dp),
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (pct / 100.0).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(10.dp)),
                                    color = tk.accent,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                )
                            }
                        }

                        // Segmented Correct / Wrong / Skipped bar
                        if (totalQ > 0) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = tk.surface),
                                border = BorderStroke(1.dp, tk.border),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        language.text("उत्तर विभाजन ($totalQ प्रश्न)", "Answer Breakdown ($totalQ Questions)"),
                                        fontWeight = FontWeight.Bold,
                                        color = tk.primary,
                                        fontSize = 13.5.sp,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    ) {
                                        if (correct > 0) Box(modifier = Modifier.weight(correct.toFloat()).height(10.dp).background(tk.success))
                                        if (wrong > 0) Box(modifier = Modifier.weight(wrong.toFloat()).height(10.dp).background(tk.error))
                                        if (skipped > 0) Box(modifier = Modifier.weight(skipped.toFloat()).height(10.dp).background(tk.border))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("✓ $correct ${language.text("सही", "Correct")}", fontSize = 12.sp, color = tk.success, fontWeight = FontWeight.Bold)
                                        Text("✗ $wrong ${language.text("गलत", "Wrong")}", fontSize = 12.sp, color = tk.error, fontWeight = FontWeight.Bold)
                                        Text("— $skipped ${language.text("छोड़े", "Skipped")}", fontSize = 12.sp, color = tk.textSecondary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatBox(language.text("सटीकता", "Accuracy"), "${String.format("%.1f", accuracy)}%", tk.accent, Modifier.weight(1f))
                            StatBox(language.text("लगा समय", "Time Taken"), formatDurationSeconds(a.timeTakenSeconds ?: 0), tk.info, Modifier.weight(1f))
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = tk.surface),
                            border = BorderStroke(1.dp, tk.border),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetaRow(language.text("प्रयास किए गए", "Attempted"), "$attempted / $totalQ")
                                MetaRow(language.text("सबमिट तिथि", "Submitted On"), formatIsoDate(a.submittedAt ?: a.createdAt))
                                MetaRow(
                                    language.text("नेगेटिव मार्किंग", "Negative Marking"),
                                    if (bundle.negativeMarking) "-${formatMarks(bundle.negativeMarks)}" else language.text("नहीं", "No"),
                                )
                            }
                        }

                        Button(
                            onClick = { onReviewAnswers(attemptId, bundle.testTitle) },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("review_answers_button"),
                        ) {
                            Icon(Icons.Rounded.RateReview, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(language.text("उत्तर और व्याख्या देखें", "Review Answers & Explanations"), fontWeight = FontWeight.Bold)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!a.testId.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        onReattemptTest(
                                            a.testId,
                                            bundle.testTitle,
                                            bundle.durationMinutes.coerceAtLeast(10),
                                            totalMarks.toInt().coerceAtLeast(1),
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("reattempt_test_button"),
                                ) {
                                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(language.text("फिर से दें", "Re-attempt"), fontSize = 13.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenRevision,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("open_revision_from_result_button"),
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(language.text("रिवीजन हब", "Revise"), fontSize = 13.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = onBackToHome,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_home_button"),
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(language.text("होम पर जाएँ", "Back to Home"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val tk = TestKoshTheme.colors
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, fontSize = 12.sp, color = tk.textSecondary)
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    val tk = TestKoshTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = tk.textSecondary)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tk.textPrimary)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnswerReviewScreen(
    attemptId: String,
    testTitle: String,
    testRepository: TestRepository,
    catalogRepository: CatalogRepository,
    onBack: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<List<AttemptReviewItem>>>(UiState.Loading) }
    var isHindi by remember { mutableStateOf(true) }
    var fontScale by remember { mutableFloatStateOf(1.0f) }
    var activeFilter by remember { mutableStateOf<String?>(null) }
    var onlyReview by remember { mutableStateOf(false) }
    var onlySaved by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var bookmarkedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(attemptId, reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { testRepository.loadAttemptReview(attemptId) }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load answer review") },
            )
        runCatching { catalogRepository.getBookmarkedQuestionIds() }
            .onSuccess { bookmarkedIds = it }
    }

    Scaffold(
        containerColor = tk.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tk.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("review_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(testTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    IconButton(onClick = { fontScale = (fontScale - 0.1f).coerceAtLeast(0.85f) }) {
                        Icon(Icons.Rounded.TextDecrease, contentDescription = "Decrease font size")
                    }
                    IconButton(onClick = { fontScale = (fontScale + 0.1f).coerceAtMost(1.35f) }) {
                        Icon(Icons.Rounded.TextIncrease, contentDescription = "Increase font size")
                    }
                    IconButton(
                        onClick = { isHindi = !isHindi },
                        modifier = Modifier.testTag("review_translate_button"),
                    ) {
                        Icon(Icons.Rounded.Translate, contentDescription = stringResource(R.string.translate_qa_cd))
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(
                    message = if (isHindi) "उत्तर समीक्षा लोड नहीं हो सकी।" else "Could not load answer review.",
                    onRetry = { reloadKey++ },
                )
                is UiState.Success -> {
                    val questions = state.data
                    val correctCount = questions.count { it.isCorrect }
                    val wrongCount = questions.count { !it.isCorrect && !it.selectedOptionId.isNullOrBlank() }
                    val skippedCount = questions.count { it.selectedOptionId.isNullOrBlank() }

                    val qLower = search.trim().lowercase()
                    val filtered = questions.filter { item ->
                        val status = when {
                            item.isCorrect -> "correct"
                            item.selectedOptionId.isNullOrBlank() -> "skipped"
                            else -> "wrong"
                        }
                        val matchStatus = activeFilter == null || status == activeFilter
                        val matchReview = !onlyReview || item.isMarkedForReview
                        val matchSaved = !onlySaved || bookmarkedIds.contains(item.questionId)
                        val matchQ = qLower.isEmpty() ||
                            item.localizedQuestion(isHindi).lowercase().contains(qLower) ||
                            item.localizedExplanation(isHindi).lowercase().contains(qLower)
                        matchStatus && matchReview && matchSaved && matchQ
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReviewCountChip(
                                    label = if (isHindi) "सही" else "Correct",
                                    count = correctCount,
                                    color = tk.success,
                                    selected = activeFilter == "correct",
                                    onClick = { activeFilter = if (activeFilter == "correct") null else "correct" },
                                    modifier = Modifier.weight(1f),
                                )
                                ReviewCountChip(
                                    label = if (isHindi) "गलत" else "Wrong",
                                    count = wrongCount,
                                    color = tk.error,
                                    selected = activeFilter == "wrong",
                                    onClick = { activeFilter = if (activeFilter == "wrong") null else "wrong" },
                                    modifier = Modifier.weight(1f),
                                )
                                ReviewCountChip(
                                    label = if (isHindi) "छोड़े" else "Skipped",
                                    count = skippedCount,
                                    color = tk.textSecondary,
                                    selected = activeFilter == "skipped",
                                    onClick = { activeFilter = if (activeFilter == "skipped") null else "skipped" },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text(if (isHindi) "प्रश्न या व्याख्या खोजें..." else "Search questions or explanations...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (search.isNotEmpty()) {
                                        IconButton(onClick = { search = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_search_cd))
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("review_search_input"),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = onlyReview,
                                    onClick = { onlyReview = !onlyReview },
                                    label = { Text(if (isHindi) "रिव्यू के लिए मार्क" else "Marked for Review") },
                                )
                                FilterChip(
                                    selected = onlySaved,
                                    onClick = { onlySaved = !onlySaved },
                                    label = { Text(if (isHindi) "सेव किए गए" else "Saved") },
                                )
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = if (isHindi) "कोई प्रश्न नहीं मिला" else "No matching questions",
                                    subtitle = if (isHindi) "फ़िल्टर या खोज हटाकर सभी प्रश्न देखें।" else "Clear filters or search to view all questions.",
                                    actionLabel = if (isHindi) "सभी प्रश्न दिखाएँ" else "Show All",
                                    onAction = {
                                        activeFilter = null
                                        onlyReview = false
                                        onlySaved = false
                                        search = ""
                                    },
                                )
                            }
                        } else {
                            itemsIndexed(filtered, key = { _, it -> it.questionId }) { _, item ->
                                val qNumber = questions.indexOf(item) + 1
                                val isSaved = bookmarkedIds.contains(item.questionId)
                                val statusColor = when {
                                    item.isCorrect -> tk.success
                                    item.selectedOptionId.isNullOrBlank() -> tk.textSecondary
                                    else -> tk.error
                                }
                                val statusText = when {
                                    item.isCorrect -> if (isHindi) "सही उत्तर" else "Correct"
                                    item.selectedOptionId.isNullOrBlank() -> if (isHindi) "अनुत्तरित" else "Skipped"
                                    else -> if (isHindi) "गलत उत्तर" else "Wrong"
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = tk.surface),
                                    border = BorderStroke(1.dp, tk.border),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = statusColor.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(20.dp),
                                            ) {
                                                Text(
                                                    text = "Q$qNumber • $statusText",
                                                    color = statusColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.weight(1f))
                                            Text(
                                                text = "${if (item.marksAwarded >= 0) "+" else ""}${formatMarks(item.marksAwarded)}",
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                                fontSize = 13.sp,
                                            )
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        runCatching {
                                                            catalogRepository.toggleBookmark(item.questionId, isSaved)
                                                        }.onSuccess { nowSaved ->
                                                            bookmarkedIds = if (nowSaved) bookmarkedIds + item.questionId else bookmarkedIds - item.questionId
                                                            snackbarHostState.showSnackbar(
                                                                if (nowSaved) "Saved to Saved Questions." else "Removed from Saved Questions.",
                                                            )
                                                        }
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                    contentDescription = stringResource(R.string.bookmark_cd),
                                                    tint = tk.accent,
                                                )
                                            }
                                        }

                                        Text(
                                            text = item.localizedQuestion(isHindi),
                                            fontSize = (16 * fontScale).sp,
                                            lineHeight = (22 * fontScale).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tk.primary,
                                        )

                                        if (!item.questionImageUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = item.questionImageUrl,
                                                contentDescription = "Question diagram",
                                                contentScale = ContentScale.FillWidth,
                                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)),
                                            )
                                        }

                                        item.options.forEach { opt ->
                                            val isCorrectOpt = opt.id == item.correctOptionId
                                            val isSelectedOpt = opt.id == item.selectedOptionId
                                            val optBg = when {
                                                isCorrectOpt -> tk.successSoft
                                                isSelectedOpt && !isCorrectOpt -> tk.errorSoft
                                                else -> tk.background
                                            }
                                            val optBorder = when {
                                                isCorrectOpt -> tk.success
                                                isSelectedOpt && !isCorrectOpt -> tk.error
                                                else -> tk.border
                                            }
                                            Surface(
                                                color = optBg,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, optBorder),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = opt.localizedText(isHindi),
                                                        fontSize = (14 * fontScale).sp,
                                                        color = tk.textPrimary,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    if (isCorrectOpt) {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct option", tint = tk.success, modifier = Modifier.size(18.dp))
                                                    } else if (isSelectedOpt) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Your wrong answer", tint = tk.error, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }

                                        val expl = item.localizedExplanation(isHindi)
                                        if (expl.isNotBlank()) {
                                            Surface(
                                                color = tk.infoSoft,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(
                                                        text = if (isHindi) "व्याख्या" else "Explanation",
                                                        fontWeight = FontWeight.Bold,
                                                        color = tk.info,
                                                        fontSize = 12.sp,
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(expl, fontSize = (13.5 * fontScale).sp, color = tk.textPrimary)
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
    }
}

@Composable
private fun ReviewCountChip(
    label: String,
    count: Int,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tk = TestKoshTheme.colors
    Surface(
        color = tk.surface,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) color else color.copy(alpha = 0.25f)),
        modifier = modifier.clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("$count", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(label, color = tk.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
