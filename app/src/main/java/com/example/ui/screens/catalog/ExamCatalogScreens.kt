package com.example.ui.screens.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.TestListItem
import com.example.data.model.TopicCatalogItem
import com.example.data.model.UiState
import com.example.data.prefs.AppLanguage
import com.example.data.repository.CatalogRepository
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.TestListCard
import com.example.ui.theme.TestKoshTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicSelectionScreen(
    subjectName: String,
    subjectDescription: String,
    subjectIds: List<String>,
    catalogRepository: CatalogRepository,
    language: AppLanguage,
    onBack: () -> Unit,
    onSelectTopic: (TopicCatalogItem) -> Unit,
) {
    val tk = TestKoshTheme.colors
    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<List<TopicCatalogItem>>>(UiState.Loading) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(subjectIds, reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { catalogRepository.loadTopics(subjectIds) }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load topics") },
            )
    }

    Scaffold(
        containerColor = tk.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tk.surface, titleContentColor = tk.primary),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("topics_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(subjectName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(
                    message = language.text("टॉपिक लोड नहीं हो सके।", "Could not load topics."),
                    onRetry = { reloadKey++ },
                )
                is UiState.Success -> {
                    val q = search.trim().lowercase()
                    val filtered = state.data.filter {
                        q.isEmpty() || it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
                    }
                    if (state.data.isEmpty()) {
                        EmptyStateView(
                            title = language.text("अभी कोई टॉपिक उपलब्ध नहीं है", "No topics available yet"),
                            subtitle = language.text("इस विषय में जल्द टॉपिक जोड़े जाएँगे।", "Topics for this subject will appear soon."),
                            icon = Icons.Outlined.Topic,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                if (subjectDescription.isNotBlank()) {
                                    Text(subjectDescription, style = MaterialTheme.typography.bodySmall, color = tk.textSecondary)
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    placeholder = { Text(language.text("टॉपिक खोजें...", "Search topics...")) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (search.isNotEmpty()) {
                                            IconButton(onClick = { search = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_search_cd))
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("topics_search_input"),
                                )
                            }
                            items(filtered, key = { it.name }) { topic ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().testTag("topic_card_${topic.name}"),
                                    onClick = { onSelectTopic(topic) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = tk.surface),
                                    border = BorderStroke(1.dp, tk.border),
                                ) {
                                    Row(modifier = Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(tk.primarySoft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Outlined.Topic, contentDescription = null, tint = tk.primary)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(topic.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            if (topic.description.isNotBlank()) {
                                                Text(topic.description, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, color = tk.textSecondary)
                                            }
                                        }
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = tk.textMuted, modifier = Modifier.size(14.dp))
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
fun TopicTestsScreen(
    subjectName: String,
    topicName: String,
    subjectIds: List<String>,
    topicIds: List<String>,
    catalogRepository: CatalogRepository,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenTest: (TestListItem) -> Unit,
) {
    val tk = TestKoshTheme.colors
    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<List<TestListItem>>>(UiState.Loading) }
    var search by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("all") }
    var selectedAttempt by remember { mutableStateOf("all") }

    LaunchedEffect(subjectIds, topicIds, reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { catalogRepository.loadTopicTests(subjectIds, topicIds) }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load topic tests") },
            )
    }

    Scaffold(
        containerColor = tk.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tk.surface, titleContentColor = tk.primary),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("topic_tests_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(topicName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(
                    message = language.text("टेस्ट लोड नहीं हो सके।", "Could not load tests."),
                    onRetry = { reloadKey++ },
                )
                is UiState.Success -> {
                    val tests = state.data
                    val q = search.trim().lowercase()
                    val filtered = tests.filter { t ->
                        val matchType = selectedType == "all" || t.testType == selectedType
                        val matchAttempt = when (selectedAttempt) {
                            "attempted" -> t.isAttempted
                            "unattempted" -> !t.isAttempted
                            else -> true
                        }
                        val matchQ = q.isEmpty() ||
                            t.displayTitle(language.isHindi).lowercase().contains(q) ||
                            t.description.lowercase().contains(q)
                        matchType && matchAttempt && matchQ
                    }

                    if (tests.isEmpty()) {
                        EmptyStateView(
                            title = language.text("अभी कोई टेस्ट उपलब्ध नहीं है", "No tests available yet"),
                            subtitle = language.text("इस टॉपिक के प्रकाशित टेस्ट यहाँ दिखाई देंगे।", "Published tests for this topic will appear here."),
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Brush.linearGradient(listOf(tk.primary, tk.primary.copy(alpha = 0.85f))))
                                        .padding(14.dp),
                                ) {
                                    Column {
                                        Text(topicName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                        Text(subjectName, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            language.text("${tests.size} प्रकाशित टेस्ट उपलब्ध", "${tests.size} Published Tests Available"),
                                            color = tk.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                            item {
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    placeholder = { Text(language.text("टेस्ट खोजें...", "Search tests...")) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("topic_tests_search_input"),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    listOf("all" to "All", "pyq" to "PYQ", "practice_test" to "Practice", "mixed" to "Mixed").forEach { (k, lbl) ->
                                        FilterChip(selected = selectedType == k, onClick = { selectedType = k }, label = { Text(lbl) })
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    listOf("all" to "All Status", "unattempted" to "Unattempted", "attempted" to "Attempted").forEach { (k, lbl) ->
                                        FilterChip(selected = selectedAttempt == k, onClick = { selectedAttempt = k }, label = { Text(lbl) })
                                    }
                                }
                            }
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        title = language.text("इस फ़िल्टर में कोई टेस्ट नहीं मिला", "No tests match these filters"),
                                        subtitle = language.text("कृपया फ़िल्टर बदलकर देखें।", "Try changing type, status, or search."),
                                        actionLabel = language.text("फ़िल्टर साफ़ करें", "Clear Filters"),
                                        onAction = {
                                            search = ""
                                            selectedType = "all"
                                            selectedAttempt = "all"
                                        },
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { test ->
                                    TestListCard(test = test, language = language, onClick = { onOpenTest(test) })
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
fun TestCategoryScreen(
    testType: String,
    titleHi: String,
    titleEn: String,
    descriptionHi: String,
    descriptionEn: String,
    catalogRepository: CatalogRepository,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenTest: (TestListItem) -> Unit,
) {
    val tk = TestKoshTheme.colors
    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<List<TestListItem>>>(UiState.Loading) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    val isPyq = testType == "pyq"
    val isCurrentAffairs = testType == "current_affairs"

    BackHandler(enabled = selectedFolder != null) {
        selectedFolder = null
    }

    LaunchedEffect(testType, reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { catalogRepository.loadPublishedTests(testType) }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load tests") },
            )
    }

    fun classifyPyqFolder(test: TestListItem): String {
        val hay = "${test.originalExamName.orEmpty()} ${test.title} ${test.titleHi} ${test.titleEn}".lowercase()
        return when {
            hay.contains("cet") -> "CET"
            hay.contains("ras") -> "RAS"
            hay.contains("reet") -> "REET"
            hay.contains("police") -> "Rajasthan Police"
            hay.contains("patwar") -> "Patwari"
            else -> "Other"
        }
    }

    fun classifyCaFolder(test: TestListItem): String {
        val hay = "${test.title} ${test.titleHi} ${test.titleEn} ${test.description}".lowercase()
        return if (hay.contains("rajasthan") || hay.contains("राजस्थान")) "Rajasthan" else "India"
    }

    Scaffold(
        containerColor = tk.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tk.surface, titleContentColor = tk.primary),
                navigationIcon = {
                    IconButton(
                        onClick = { if (selectedFolder != null) selectedFolder = null else onBack() },
                        modifier = Modifier.testTag("category_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = {
                    Text(
                        text = selectedFolder ?: language.text(titleHi, titleEn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(
                    message = language.text("टेस्ट लोड नहीं हो सके।", "Could not load tests."),
                    onRetry = { reloadKey++ },
                )
                is UiState.Success -> {
                    val tests = state.data
                    if ((isPyq || isCurrentAffairs) && selectedFolder == null) {
                        val folders = if (isPyq) {
                            listOf("CET", "RAS", "REET", "Rajasthan Police", "Patwari", "Other")
                        } else {
                            listOf("Rajasthan", "India")
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                Text(language.text(descriptionHi, descriptionEn), style = MaterialTheme.typography.bodySmall, color = tk.textSecondary)
                            }
                            items(folders) { folder ->
                                val count = tests.count { t ->
                                    if (isPyq) classifyPyqFolder(t) == folder else classifyCaFolder(t) == folder
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth().testTag("folder_card_$folder"),
                                    onClick = { selectedFolder = folder },
                                    shape = RoundedCornerShape(15.dp),
                                    colors = CardDefaults.cardColors(containerColor = tk.surface),
                                    border = BorderStroke(1.dp, tk.border),
                                ) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(tk.primarySoft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                if (isCurrentAffairs) Icons.Rounded.Public else Icons.Rounded.FolderOpen,
                                                contentDescription = null,
                                                tint = tk.primary,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(folder, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                            Text(
                                                language.text("$count टेस्ट उपलब्ध", "$count tests available"),
                                                fontSize = 12.sp,
                                                color = tk.textSecondary,
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = tk.textMuted, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        val folderFiltered = when {
                            isPyq && selectedFolder != null -> tests.filter { classifyPyqFolder(it) == selectedFolder }
                            isCurrentAffairs && selectedFolder != null -> tests.filter { classifyCaFolder(it) == selectedFolder }
                            else -> tests
                        }
                        val q = search.trim().lowercase()
                        val filtered = folderFiltered.filter { t ->
                            val matchQ = q.isEmpty() || t.displayTitle(language.isHindi).lowercase().contains(q)
                            val matchStatus = when (statusFilter) {
                                "attempted" -> t.isAttempted
                                "unattempted" -> !t.isAttempted
                                else -> true
                            }
                            matchQ && matchStatus
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    placeholder = { Text(language.text("टेस्ट खोजें...", "Search tests...")) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("category_search_input"),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("all" to "All", "unattempted" to "Unattempted", "attempted" to "Attempted").forEach { (k, lbl) ->
                                        FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(lbl) })
                                    }
                                }
                            }
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        title = language.text("कोई टेस्ट उपलब्ध नहीं है", "No tests available"),
                                        subtitle = language.text("जल्द ही नए टेस्ट जोड़े जाएँगे।", "New tests will be added here soon."),
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { test ->
                                    TestListCard(test = test, language = language, onClick = { onOpenTest(test) })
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
fun DailyQuizScreen(
    catalogRepository: CatalogRepository,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenTest: (TestListItem) -> Unit,
) {
    val tk = TestKoshTheme.colors
    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<List<TestListItem>>>(UiState.Loading) }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    LaunchedEffect(reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { catalogRepository.loadPublishedTests("daily_quiz") }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load daily quizzes") },
            )
    }

    Scaffold(
        containerColor = tk.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tk.surface, titleContentColor = tk.primary),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("daily_quiz_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(language.text("डेली क्विज", "Daily Quiz")) },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(
                    message = language.text("डेली क्विज लोड नहीं हो सकी।", "Could not load daily quizzes."),
                    onRetry = { reloadKey++ },
                )
                is UiState.Success -> {
                    val quizzes = state.data
                    val attemptedCount = quizzes.count { it.isAttempted }
                    val q = search.trim().lowercase()
                    val filtered = quizzes.filter { t ->
                        val matchQ = q.isEmpty() || t.displayTitle(language.isHindi).lowercase().contains(q)
                        val matchStatus = when (statusFilter) {
                            "attempted" -> t.isAttempted
                            "unattempted" -> !t.isAttempted
                            else -> true
                        }
                        matchQ && matchStatus
                    }

                    if (quizzes.isEmpty()) {
                        EmptyStateView(
                            title = language.text("अभी कोई डेली क्विज उपलब्ध नहीं है", "No daily quizzes yet"),
                            subtitle = language.text("नियमित अभ्यास के लिए जल्द क्विज आएँगी।", "Check back daily for new quizzes."),
                            icon = Icons.Rounded.Today,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                Surface(
                                    color = tk.primarySoft,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Today, contentDescription = null, tint = tk.primary, modifier = Modifier.size(28.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                language.text("दैनिक अभ्यास प्रगति", "Daily Quiz Progress"),
                                                fontWeight = FontWeight.Bold,
                                                color = tk.primary,
                                            )
                                            Text(
                                                "$attemptedCount / ${quizzes.size} ${language.text("क्विज हल किए गए", "quizzes completed")}",
                                                fontSize = 12.sp,
                                                color = tk.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    placeholder = { Text(language.text("क्विज खोजें...", "Search quizzes...")) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("daily_quiz_search_input"),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("all" to "All", "unattempted" to "Unattempted", "attempted" to "Attempted").forEach { (k, lbl) ->
                                        FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(lbl) })
                                    }
                                }
                            }
                            items(filtered, key = { it.id }) { quiz ->
                                TestListCard(test = quiz, language = language, onClick = { onOpenTest(quiz) })
                            }
                        }
                    }
                }
            }
        }
    }
}
