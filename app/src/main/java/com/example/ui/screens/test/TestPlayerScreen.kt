package com.example.ui.screens.test

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.theme.TestKoshTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TestPlayerScreen(
    testTitle: String,
    totalMarks: Int,
    viewModel: TestPlayerViewModel,
    onExitDirectly: () -> Unit,
    onTestSubmitted: (attemptId: String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tk = TestKoshTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showExitDialog by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showPaletteSheet by remember { mutableStateOf(false) }
    var paletteFilter by remember { mutableStateOf("all") }
    var showTranslateHint by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(3500)
        showTranslateHint = false
    }

    LaunchedEffect(state.finalizedAttemptId) {
        state.finalizedAttemptId?.let { onTestSubmitted(it) }
    }

    LaunchedEffect(state.exitedDirectly) {
        if (state.exitedDirectly) onExitDirectly()
    }

    LaunchedEffect(state.submissionError) {
        state.submissionError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSubmissionError()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.flushPendingSaves()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = !state.isSubmitting) {
        if (!state.isAttemptReady) {
            onExitDirectly()
        } else {
            showExitDialog = true
        }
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
                    IconButton(
                        onClick = {
                            if (!state.isAttemptReady) onExitDirectly() else showExitDialog = true
                        },
                        modifier = Modifier.testTag("test_exit_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(testTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = viewModel::cycleFontScale,
                        modifier = Modifier.testTag("test_font_size_button"),
                    ) {
                        Icon(Icons.Rounded.FormatSize, contentDescription = stringResource(R.string.font_size_cd))
                    }
                    IconButton(
                        onClick = viewModel::toggleQuestionLanguage,
                        modifier = Modifier.testTag("test_translate_button"),
                    ) {
                        Icon(Icons.Rounded.Translate, contentDescription = stringResource(R.string.translate_qa_cd))
                    }
                    IconButton(
                        onClick = { showPaletteSheet = true },
                        modifier = Modifier.testTag("test_palette_button"),
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = "Question palette")
                    }
                },
            )
        },
        bottomBar = {
            if (state.isAttemptReady && state.questions.isNotEmpty()) {
                Surface(
                    color = tk.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = viewModel::previousQuestion,
                            enabled = state.currentIndex > 0 && !state.isSubmitting,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("test_prev_button"),
                        ) {
                            Text("Previous", maxLines = 1, fontSize = 12.5.sp)
                        }
                        Button(
                            onClick = { showSubmitDialog = true },
                            enabled = !state.isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = tk.accent, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("test_submit_button"),
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Text("Submit Test", maxLines = 1, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = viewModel::nextQuestion,
                            enabled = state.currentIndex < state.questions.lastIndex && !state.isSubmitting,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("test_next_button"),
                        ) {
                            Text("Next", maxLines = 1, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.attemptError != null -> ErrorStateView(
                    message = state.attemptError!!,
                    onRetry = viewModel::initialize,
                )
                !state.isAttemptReady || state.isLoadingQuestions -> LoadingStateView(
                    message = "टेस्ट तैयार हो रहा है...",
                )
                state.questionsError != null -> ErrorStateView(
                    message = state.questionsError!!,
                    onRetry = viewModel::initialize,
                )
                state.questions.isEmpty() -> EmptyStateView(
                    title = "इस Test में अभी कोई Question उपलब्ध नहीं है।",
                    subtitle = "कृपया वापस जाकर दूसरा टेस्ट चुनें।",
                    actionLabel = "वापस जाएँ",
                    onAction = onExitDirectly,
                )
                else -> {
                    val questions = state.questions
                    val q = questions[state.currentIndex]
                    val selectedOptionId = state.selectedAnswers[q.id]
                    val isMarked = state.markedForReview.contains(q.id)
                    val isBookmarked = state.bookmarkedIds.contains(q.id)
                    val isHindi = state.isQuestionHindi

                    Column(modifier = Modifier.fillMaxSize()) {
                        // Timer + Progress Header
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tk.primary)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Question ${state.currentIndex + 1} of ${questions.size}",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    color = if (state.remainingSeconds <= 300) tk.errorSoft else Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = if (state.remainingSeconds <= 300) tk.error else Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = formatTimer(state.remainingSeconds),
                                            color = if (state.remainingSeconds <= 300) tk.error else Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Marks: $totalMarks", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                Text(
                                    "Answered: ${state.selectedAnswers.size}/${questions.size}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (state.currentIndex + 1).toFloat() / questions.size.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(10.dp)),
                                color = tk.accent,
                                trackColor = Color.White.copy(alpha = 0.24f),
                            )
                        }

                        if (showTranslateHint) {
                            Surface(
                                color = tk.infoSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = tk.info, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "प्रश्न और विकल्पों की भाषा बदलने के लिए ऊपर Translate आइकन पर टैप करें।",
                                        fontSize = 11.5.sp,
                                        color = tk.textPrimary,
                                    )
                                }
                            }
                        }

                        // Summary strip
                        Surface(
                            color = tk.surface,
                            border = BorderStroke(1.dp, tk.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable { showPaletteSheet = true }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("✓ ${state.selectedAnswers.size} Answered", fontSize = 11.5.sp, color = tk.success, fontWeight = FontWeight.Bold)
                                Text("⚑ ${state.markedForReview.size} Review", fontSize = 11.5.sp, color = tk.warning, fontWeight = FontWeight.Bold)
                                Text(
                                    "○ ${questions.size - state.selectedAnswers.size} Left",
                                    fontSize = 11.5.sp,
                                    color = tk.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text("Palette ▾", fontSize = 11.5.sp, color = tk.primary, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Scrollable Question + Options
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Q${state.currentIndex + 1}. ${q.localizedText(isHindi)}",
                                fontSize = (18 * state.fontScale).sp,
                                lineHeight = (25 * state.fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                color = tk.primary,
                            )

                            if (!q.questionImageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = q.questionImageUrl,
                                    contentDescription = "Question diagram",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                            }

                            if (q.questionOrigin == "pyq" && (!q.originalExamName.isNullOrBlank() || q.originalExamYear != null)) {
                                Text(
                                    text = listOfNotNull(
                                        q.originalExamName?.takeIf { it.isNotBlank() },
                                        q.originalExamYear?.toString(),
                                    ).joinToString(" • "),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tk.textSecondary,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TextButton(
                                    onClick = { viewModel.toggleBookmark(q.id) },
                                    modifier = Modifier.testTag("test_bookmark_button"),
                                ) {
                                    Icon(
                                        if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = stringResource(R.string.bookmark_cd),
                                        tint = tk.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isBookmarked) "Saved" else "Save", fontSize = 12.sp)
                                }

                                TextButton(
                                    onClick = { viewModel.toggleMarkForReview(q.id) },
                                    modifier = Modifier.testTag("test_review_flag_button"),
                                ) {
                                    Icon(
                                        if (isMarked) Icons.Rounded.Flag else Icons.Outlined.Flag,
                                        contentDescription = "Mark for review",
                                        tint = tk.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isMarked) "Remove" else "Review", fontSize = 12.sp)
                                }

                                if (selectedOptionId != null) {
                                    TextButton(
                                        onClick = { viewModel.clearResponse(q.id) },
                                        modifier = Modifier.testTag("test_clear_response_button"),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reset", fontSize = 12.sp)
                                    }
                                }
                            }

                            Text(
                                text = if (isHindi) "अपना सही उत्तर चुनें:" else "Select the correct option:",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                            )

                            q.options.forEach { option ->
                                val isSelected = selectedOptionId == option.id
                                Surface(
                                    color = if (isSelected) tk.primarySoft else tk.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) tk.primary else tk.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.selectOption(q.id, option.id) }
                                        .testTag("test_option_${option.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { viewModel.selectOption(q.id, option.id) },
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = option.localizedText(isHindi),
                                            fontSize = (15 * state.fontScale).sp,
                                            lineHeight = (20 * state.fontScale).sp,
                                            color = tk.textPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPaletteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPaletteSheet = false },
            containerColor = tk.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Question Palette / प्रश्न सूची", fontWeight = FontWeight.Bold, color = tk.primary, fontSize = 16.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "All", "unanswered" to "Unanswered", "review" to "Review").forEach { (k, lbl) ->
                        FilterChip(selected = paletteFilter == k, onClick = { paletteFilter = k }, label = { Text(lbl) })
                    }
                }
                val visibleIndices = state.questions.indices.filter { idx ->
                    val qId = state.questions[idx].id
                    when (paletteFilter) {
                        "unanswered" -> !state.selectedAnswers.containsKey(qId)
                        "review" -> state.markedForReview.contains(qId)
                        else -> true
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    visibleIndices.forEach { idx ->
                        val qId = state.questions[idx].id
                        val isCurrent = idx == state.currentIndex
                        val isReview = state.markedForReview.contains(qId)
                        val isAnswered = state.selectedAnswers.containsKey(qId)
                        val bg = when {
                            isCurrent -> tk.primary
                            isReview -> tk.warning
                            isAnswered -> tk.success
                            else -> tk.background
                        }
                        val fg = if (isCurrent || isReview || isAnswered) Color.White else tk.textSecondary
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(
                                    width = if (isCurrent) 2.dp else 1.dp,
                                    color = if (isCurrent) tk.primary else tk.border,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    viewModel.goToQuestion(idx)
                                    showPaletteSheet = false
                                }
                                .testTag("palette_q_$idx"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${idx + 1}", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (state.showFiveMinuteWarning) {
        AlertDialog(
            onDismissRequest = viewModel::dismissFiveMinuteWarning,
            title = { Text("Time Warning!", color = tk.error) },
            text = { Text("आपके Test में केवल 5 मिनट शेष हैं। कृपया अपने बाकी Questions पूरे करें।") },
            confirmButton = {
                TextButton(onClick = viewModel::dismissFiveMinuteWarning) {
                    Text("Continue Test")
                }
            },
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Exit Test?") },
            text = {
                Text(
                    "क्या आप Test से बाहर जाना चाहते हैं? बाहर जाने पर यह Attempt Cancel हो जाएगा और अगली बार Test शुरुआत से शुरू होगा।",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        viewModel.cancelAndExit()
                    },
                    modifier = Modifier.testTag("confirm_exit_test_button"),
                ) {
                    Text("Exit Test", color = tk.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Continue Test")
                }
            },
        )
    }

    if (showSubmitDialog) {
        val total = state.questions.size
        val attempted = state.selectedAnswers.size
        val unanswered = total - attempted
        val reviewCount = state.markedForReview.size
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("Submit Test?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total Questions: $total\nAttempted: $attempted\nUnanswered: $unanswered\nMarked for Review: $reviewCount")
                    if (unanswered > 0) {
                        Text(
                            "कुछ Questions अभी भी Unanswered हैं। क्या आप फिर भी Test Submit करना चाहते हैं?",
                            color = tk.error,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Text("क्या आप Test Submit करना चाहते हैं?", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        viewModel.submitTest()
                    },
                    modifier = Modifier.testTag("confirm_submit_test_button"),
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

private fun formatTimer(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return String.format("%02d:%02d:%02d", h, m, s)
}
