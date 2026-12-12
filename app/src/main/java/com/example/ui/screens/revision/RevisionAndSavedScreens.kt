package com.example.ui.screens.revision

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.RevisionAnswerFeedback
import com.example.data.model.RevisionData
import com.example.data.model.RevisionQuestionItem
import com.example.data.model.SavedQuestionItem
import com.example.data.model.UiState
import com.example.data.repository.AnalyticsRevisionRepository
import com.example.data.repository.CatalogRepository
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.theme.TestKoshTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RevisionScreen(
    repository: AnalyticsRevisionRepository,
    onBack: () -> Unit,
    onOpenSavedQuestions: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<RevisionData>>(UiState.Loading) }
    var isHindi by remember { mutableStateOf(true) }
    var fontScale by remember { mutableFloatStateOf(1.0f) }
    var selectedFilter by remember { mutableStateOf("all") }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var selectedTopicId by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }

    val selectedOptions = remember { mutableStateMapOf<String, String>() }
    val feedbacks = remember { mutableStateMapOf<String, RevisionAnswerFeedback>() }
    val checkingIds = remember { mutableStateMapOf<String, Boolean>() }
    val sessionImproved = remember { mutableStateMapOf<String, RevisionQuestionItem>() }

    LaunchedEffect(reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { repository.loadRevisionQuestions() }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load revision queue") },
            )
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("revision_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text("Revision Hub", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { fontScale = (fontScale - 0.1f).coerceAtLeast(0.85f) }) {
                        Icon(Icons.Rounded.TextDecrease, contentDescription = "Decrease font")
                    }
                    IconButton(onClick = { fontScale = (fontScale + 0.1f).coerceAtMost(1.35f) }) {
                        Icon(Icons.Rounded.TextIncrease, contentDescription = "Increase font")
                    }
                    IconButton(onClick = onOpenSavedQuestions, modifier = Modifier.testTag("revision_saved_button")) {
                        Icon(Icons.Rounded.Bookmarks, contentDescription = "Saved Questions")
                    }
                    IconButton(
                        onClick = {
                            isHindi = !isHindi
                            scope.launch {
                                snackbarHostState.showSnackbar(if (isHindi) "भाषा हिंदी में बदली गई" else "Language switched to English")
                            }
                        },
                        modifier = Modifier.testTag("revision_translate_button"),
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
                    message = if (isHindi) "रिवीजन प्रश्न लोड नहीं हो सके।" else "Could not load revision questions.",
                    onRetry = { reloadKey++ },
                )
                is UiState.Success -> {
                    val data = state.data
                    val baseItems = when (selectedFilter) {
                        "wrong" -> data.items.filter { it.revisionStatus != "unanswered" && it.revisionStatus != "mastered" }
                        "unanswered" -> data.items.filter { it.revisionStatus == "unanswered" }
                        "mastered" -> {
                            val map = linkedMapOf<String, RevisionQuestionItem>()
                            data.masteredItems.forEach { map[it.questionId] = it }
                            data.items.filter { it.revisionStatus == "mastered" }.forEach { map[it.questionId] = it }
                            sessionImproved.forEach { (k, v) -> map[k] = v }
                            map.values.toList()
                        }
                        else -> data.items
                    }

                    val subjects = baseItems.mapNotNull { i ->
                        val id = i.subjectId
                        val name = i.subjectName
                        if (id != null && !name.isNullOrBlank()) id to name else null
                    }.distinctBy { it.first }

                    val topics = baseItems.filter { selectedSubjectId == null || it.subjectId == selectedSubjectId }
                        .mapNotNull { i ->
                            val id = i.topicId
                            val name = i.topicName
                            if (id != null && !name.isNullOrBlank()) id to name else null
                        }.distinctBy { it.first }

                    val qLower = search.trim().lowercase()
                    val visibleItems = baseItems.filter { item ->
                        val matchSubj = selectedSubjectId == null || item.subjectId == selectedSubjectId
                        val matchTopic = selectedTopicId == null || item.topicId == selectedTopicId
                        val matchQ = qLower.isEmpty() ||
                            item.localizedQuestion(isHindi).lowercase().contains(qLower) ||
                            item.subjectName.orEmpty().lowercase().contains(qLower) ||
                            item.topicName.orEmpty().lowercase().contains(qLower)
                        matchSubj && matchTopic && matchQ
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RevisionSummaryTile(
                                    label = if (isHindi) "गलत" else "Wrong",
                                    count = data.wrongCount,
                                    color = tk.error,
                                    selected = selectedFilter == "wrong",
                                    onClick = { selectedFilter = if (selectedFilter == "wrong") "all" else "wrong" },
                                    modifier = Modifier.weight(1f),
                                )
                                RevisionSummaryTile(
                                    label = if (isHindi) "छोड़े" else "Skipped",
                                    count = data.unansweredCount,
                                    color = tk.warning,
                                    selected = selectedFilter == "unanswered",
                                    onClick = { selectedFilter = if (selectedFilter == "unanswered") "all" else "unanswered" },
                                    modifier = Modifier.weight(1f),
                                )
                                RevisionSummaryTile(
                                    label = if (isHindi) "सुधरे" else "Improved",
                                    count = data.masteredCount + sessionImproved.size,
                                    color = tk.success,
                                    selected = selectedFilter == "mastered",
                                    onClick = { selectedFilter = if (selectedFilter == "mastered") "all" else "mastered" },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text(if (isHindi) "प्रश्न, विषय या टॉपिक खोजें..." else "Search question, subject, topic...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("revision_search_input"),
                            )
                            if (subjects.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterDropdownChip(
                                        label = subjects.firstOrNull { it.first == selectedSubjectId }?.second
                                            ?: if (isHindi) "सभी विषय" else "All Subjects",
                                        options = listOf(null to if (isHindi) "सभी विषय" else "All Subjects") + subjects,
                                        onSelect = {
                                            selectedSubjectId = it
                                            selectedTopicId = null
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    FilterDropdownChip(
                                        label = topics.firstOrNull { it.first == selectedTopicId }?.second
                                            ?: if (isHindi) "सभी टॉपिक" else "All Topics",
                                        options = listOf(null to if (isHindi) "सभी टॉपिक" else "All Topics") + topics,
                                        onSelect = { selectedTopicId = it },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        if (visibleItems.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = if (isHindi) "रिवीजन के लिए कोई प्रश्न नहीं" else "No questions to revise",
                                    subtitle = if (isHindi) "टेस्ट में गलत या छोड़े गए प्रश्न यहाँ दिखेंगे।" else "Wrong or skipped questions from your tests appear here.",
                                    icon = Icons.Rounded.AutoFixHigh,
                                )
                            }
                        } else {
                            items(visibleItems, key = { it.questionId }) { item ->
                                val selectedOpt = selectedOptions[item.questionId]
                                val feedback = feedbacks[item.questionId]
                                val isChecking = checkingIds[item.questionId] == true

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = tk.surface),
                                    border = BorderStroke(1.dp, tk.border),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = listOfNotNull(item.subjectName, item.topicName).joinToString(" • ").ifBlank { "Practice" },
                                                fontSize = 11.5.sp,
                                                color = tk.textSecondary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Surface(
                                                color = when (item.revisionStatus) {
                                                    "mastered" -> tk.successSoft
                                                    "unanswered" -> tk.warningSoft
                                                    else -> tk.errorSoft
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                            ) {
                                                Text(
                                                    text = when {
                                                        feedback?.isCorrect == true || item.revisionStatus == "mastered" -> if (isHindi) "सुधरा" else "Improved"
                                                        item.revisionStatus == "unanswered" -> if (isHindi) "छूटा" else "Skipped"
                                                        else -> if (isHindi) "गलत" else "Wrong"
                                                    },
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        feedback?.isCorrect == true || item.revisionStatus == "mastered" -> tk.success
                                                        item.revisionStatus == "unanswered" -> tk.warning
                                                        else -> tk.error
                                                    },
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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

                                        item.options.forEach { opt ->
                                            val isSelected = selectedOpt == opt.id
                                            val isCorrect = feedback?.correctOptionId == opt.id
                                            val bg = when {
                                                feedback != null && isCorrect -> tk.successSoft
                                                feedback != null && isSelected && !isCorrect -> tk.errorSoft
                                                isSelected -> tk.primarySoft
                                                else -> tk.background
                                            }
                                            val border = when {
                                                feedback != null && isCorrect -> tk.success
                                                feedback != null && isSelected && !isCorrect -> tk.error
                                                isSelected -> tk.primary
                                                else -> tk.border
                                            }
                                            Surface(
                                                color = bg,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, border),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable(enabled = !isChecking && feedback == null) {
                                                        selectedOptions[item.questionId] = opt.id
                                                        checkingIds[item.questionId] = true
                                                        scope.launch {
                                                            runCatching { repository.recordRevisionAnswer(item.questionId, opt.id) }
                                                                .onSuccess { fb ->
                                                                    feedbacks[item.questionId] = fb
                                                                    if (fb.isCorrect) sessionImproved[item.questionId] = item
                                                                }
                                                            checkingIds[item.questionId] = false
                                                        }
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = opt.localizedText(isHindi),
                                                        fontSize = (14 * fontScale).sp,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    if (isChecking && isSelected) {
                                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                    } else if (feedback != null && isCorrect) {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tk.success, modifier = Modifier.size(18.dp))
                                                    } else if (feedback != null && isSelected && !isCorrect) {
                                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = tk.error, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }

                                        if (feedback != null) {
                                            val expl = feedback.localizedExplanation(isHindi)
                                            if (expl.isNotBlank()) {
                                                Surface(color = tk.infoSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                                    Text(expl, fontSize = (13 * fontScale).sp, modifier = Modifier.padding(10.dp))
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    selectedOptions.remove(item.questionId)
                                                    feedbacks.remove(item.questionId)
                                                },
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isHindi) "दोबारा प्रयास करें" else "Practice Again", fontSize = 12.sp)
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SavedQuestionsScreen(
    catalogRepository: CatalogRepository,
    revisionRepository: AnalyticsRevisionRepository,
    onBack: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<List<SavedQuestionItem>>>(UiState.Loading) }
    var isHindi by remember { mutableStateOf(true) }
    var fontScale by remember { mutableFloatStateOf(1.0f) }
    var search by remember { mutableStateOf("") }
    var originFilter by remember { mutableStateOf("all") }
    var sortNewest by remember { mutableStateOf(true) }

    val selectedOptions = remember { mutableStateMapOf<String, String>() }
    val feedbacks = remember { mutableStateMapOf<String, RevisionAnswerFeedback>() }
    val revealedIds = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { catalogRepository.getSavedQuestions() }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load saved questions") },
            )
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("saved_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(if (isHindi) "सेव किए गए प्रश्न" else "Saved Questions") },
                actions = {
                    IconButton(onClick = { fontScale = (fontScale - 0.1f).coerceAtLeast(0.85f) }) {
                        Icon(Icons.Rounded.TextDecrease, contentDescription = "Decrease font")
                    }
                    IconButton(onClick = { fontScale = (fontScale + 0.1f).coerceAtMost(1.35f) }) {
                        Icon(Icons.Rounded.TextIncrease, contentDescription = "Increase font")
                    }
                    IconButton(onClick = { isHindi = !isHindi }, modifier = Modifier.testTag("saved_translate_button")) {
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
                    message = if (isHindi) "सेव प्रश्न लोड नहीं हो सके।" else "Could not load saved questions.",
                    onRetry = { reloadKey++ },
                )
                is UiState.Success -> {
                    val items = state.data
                    val qLower = search.trim().lowercase()
                    val filtered = items.filter { item ->
                        val matchOrigin = when (originFilter) {
                            "pyq" -> item.questionOrigin == "pyq"
                            "practice" -> item.questionOrigin != "pyq"
                            else -> true
                        }
                        val matchQ = qLower.isEmpty() ||
                            item.localizedQuestion(isHindi).lowercase().contains(qLower) ||
                            item.subjectName.lowercase().contains(qLower) ||
                            item.topicName.lowercase().contains(qLower)
                        matchOrigin && matchQ
                    }.let { if (sortNewest) it else it.reversed() }

                    if (items.isEmpty()) {
                        EmptyStateView(
                            title = if (isHindi) "अभी कोई प्रश्न सेव नहीं है" else "No saved questions yet",
                            subtitle = if (isHindi) "टेस्ट या रिवीजन के दौरान महत्वपूर्ण प्रश्नों को बुकमार्क करें।" else "Bookmark important questions during tests or review.",
                            icon = Icons.Rounded.Bookmarks,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    placeholder = { Text(if (isHindi) "सेव प्रश्न खोजें..." else "Search saved questions...") },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("saved_search_input"),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("all" to "All", "pyq" to "PYQ", "practice" to "Practice").forEach { (k, lbl) ->
                                        FilterChip(selected = originFilter == k, onClick = { originFilter = k }, label = { Text(lbl) })
                                    }
                                    FilterChip(
                                        selected = !sortNewest,
                                        onClick = { sortNewest = !sortNewest },
                                        label = { Text(if (sortNewest) "Newest First" else "Oldest First") },
                                    )
                                }
                            }

                            items(filtered, key = { it.questionId }) { item ->
                                val selectedOpt = selectedOptions[item.questionId]
                                val feedback = feedbacks[item.questionId]
                                val isRevealed = revealedIds[item.questionId] == true
                                val effectiveCorrectId = feedback?.correctOptionId ?: item.correctOptionId

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = tk.surface),
                                    border = BorderStroke(1.dp, tk.border),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = listOf(item.subjectName, item.topicName).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Saved" },
                                                fontSize = 11.5.sp,
                                                color = tk.textSecondary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        runCatching { catalogRepository.toggleBookmark(item.questionId, true) }
                                                            .onSuccess {
                                                                reloadKey++
                                                                snackbarHostState.showSnackbar("Bookmark removed")
                                                            }
                                                    }
                                                },
                                            ) {
                                                Icon(Icons.Rounded.BookmarkRemove, contentDescription = "Remove bookmark", tint = tk.error)
                                            }
                                        }

                                        Text(
                                            text = item.localizedQuestion(isHindi),
                                            fontSize = (16 * fontScale).sp,
                                            lineHeight = (22 * fontScale).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tk.primary,
                                        )

                                        item.options.forEach { opt ->
                                            val isSelected = selectedOpt == opt.id
                                            val showResult = feedback != null || isRevealed
                                            val isCorrect = effectiveCorrectId == opt.id
                                            val bg = when {
                                                showResult && isCorrect -> tk.successSoft
                                                showResult && isSelected && !isCorrect -> tk.errorSoft
                                                isSelected -> tk.primarySoft
                                                else -> tk.background
                                            }
                                            Surface(
                                                color = bg,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, if (showResult && isCorrect) tk.success else tk.border),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable(enabled = feedback == null) {
                                                        selectedOptions[item.questionId] = opt.id
                                                        scope.launch {
                                                            runCatching { revisionRepository.recordRevisionAnswer(item.questionId, opt.id) }
                                                                .onSuccess { feedbacks[item.questionId] = it }
                                                        }
                                                    },
                                            ) {
                                                Text(
                                                    text = opt.localizedText(isHindi),
                                                    fontSize = (14 * fontScale).sp,
                                                    modifier = Modifier.padding(12.dp),
                                                )
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (item.correctOptionId != null) {
                                                TextButton(onClick = { revealedIds[item.questionId] = !isRevealed }) {
                                                    Icon(
                                                        if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(if (isRevealed) "Hide Answer" else "Reveal Answer", fontSize = 12.sp)
                                                }
                                            }
                                            if (feedback != null || selectedOpt != null) {
                                                TextButton(
                                                    onClick = {
                                                        selectedOptions.remove(item.questionId)
                                                        feedbacks.remove(item.questionId)
                                                        revealedIds.remove(item.questionId)
                                                    },
                                                ) {
                                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Reset", fontSize = 12.sp)
                                                }
                                            }
                                        }

                                        val expl = feedback?.localizedExplanation(isHindi)?.takeIf { it.isNotBlank() }
                                            ?: item.localizedExplanation(isHindi)
                                        if ((feedback != null || isRevealed) && expl.isNotBlank()) {
                                            Surface(color = tk.infoSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                                Text(expl, fontSize = (13 * fontScale).sp, modifier = Modifier.padding(10.dp))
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
private fun RevisionSummaryTile(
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
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$count", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(label, color = tk.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FilterDropdownChip(
    label: String,
    options: List<Pair<String?, String>>,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(label, maxLines = 1, fontSize = 12.sp)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, title) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        expanded = false
                        onSelect(id)
                    },
                )
            }
        }
    }
}
