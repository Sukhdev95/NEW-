package com.example.ui.screens.home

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AttemptHistoryItem
import com.example.data.model.SubjectCatalogItem
import com.example.data.model.TestListItem
import com.example.data.model.UiState
import com.example.data.prefs.AppLanguage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.TestListCard
import com.example.ui.components.formatDurationSeconds
import com.example.ui.components.formatIsoDate
import com.example.ui.components.formatMarks
import com.example.ui.components.testTypeBackground
import com.example.ui.components.testTypeLabel
import com.example.ui.theme.TestKoshTheme

@Composable
fun SubjectsTab(
    state: UiState<List<SubjectCatalogItem>>,
    language: AppLanguage,
    onRetry: () -> Unit,
    onSelectSubject: (SubjectCatalogItem) -> Unit,
) {
    val tk = TestKoshTheme.colors
    var search by remember { mutableStateOf("") }

    when (state) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> ErrorStateView(
            message = language.text("विषय सूची लोड नहीं हो सकी।", "Could not load subjects."),
            retryLabel = language.text("पुनः प्रयास करें", "Retry"),
            onRetry = onRetry,
        )
        is UiState.Success -> {
            val query = search.trim().lowercase()
            val filtered = state.data.filter {
                query.isEmpty() ||
                    it.name.lowercase().contains(query) ||
                    it.description.lowercase().contains(query)
            }
            if (state.data.isEmpty()) {
                EmptyStateView(
                    title = language.text("अभी कोई विषय उपलब्ध नहीं है", "No subjects available yet"),
                    subtitle = language.text("सक्रिय विषय यहाँ दिखाई देंगे।", "Active subjects will appear here."),
                    icon = Icons.Outlined.MenuBook,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            text = language.text("विषय चुनें", "Browse by Subject"),
                            style = MaterialTheme.typography.titleLarge,
                            color = tk.primary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text(language.text("विषय खोजें...", "Search subjects...")) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (search.isNotEmpty()) {
                                    IconButton(onClick = { search = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_search_cd))
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subjects_search_input"),
                        )
                    }
                    items(filtered, key = { it.name }) { subject ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subject_card_${subject.name}"),
                            onClick = { onSelectSubject(subject) },
                            shape = RoundedCornerShape(15.dp),
                            colors = CardDefaults.cardColors(containerColor = tk.surface),
                            border = BorderStroke(1.dp, tk.border),
                        ) {
                            Row(
                                modifier = Modifier.padding(15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tk.primarySoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = tk.primary)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = subject.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tk.textPrimary,
                                    )
                                    if (subject.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = subject.description,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tk.textSecondary,
                                        )
                                    }
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                    contentDescription = null,
                                    tint = tk.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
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
fun MyTestsTab(
    state: UiState<List<TestListItem>>,
    language: AppLanguage,
    onRetry: () -> Unit,
    onOpenTest: (TestListItem) -> Unit,
) {
    val tk = TestKoshTheme.colors
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var typeFilter by remember { mutableStateOf("all") }
    var negativeFilter by remember { mutableStateOf("all") }
    var sortBy by remember { mutableStateOf("newest") }
    var showFilterSheet by remember { mutableStateOf(false) }

    when (state) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> ErrorStateView(
            message = language.text("टेस्ट लोड नहीं हो सके।", "Could not load tests."),
            retryLabel = language.text("पुनः प्रयास करें", "Retry"),
            onRetry = onRetry,
        )
        is UiState.Success -> {
            val q = search.trim().lowercase()
            val filtered = state.data.filter { t ->
                val matchesQ = q.isEmpty() ||
                    t.displayTitle(language.isHindi).lowercase().contains(q) ||
                    t.description.lowercase().contains(q)
                val matchesStatus = when (statusFilter) {
                    "attempted" -> t.isAttempted
                    "unattempted" -> !t.isAttempted
                    else -> true
                }
                val matchesType = typeFilter == "all" || t.testType.equals(typeFilter, ignoreCase = true)
                val matchesNeg = when (negativeFilter) {
                    "yes" -> t.negativeMarking
                    "no" -> !t.negativeMarking
                    else -> true
                }
                matchesQ && matchesStatus && matchesType && matchesNeg
            }.let { list ->
                when (sortBy) {
                    "duration_asc" -> list.sortedBy { it.durationMinutes }
                    "questions_desc" -> list.sortedByDescending { it.totalQuestions }
                    else -> list
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text(language.text("टेस्ट खोजें...", "Search tests...")) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (search.isNotEmpty()) {
                                    IconButton(onClick = { search = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_search_cd))
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("my_tests_search_input"),
                        )
                        OutlinedButton(
                            onClick = { showFilterSheet = true },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("my_tests_filter_button"),
                        ) {
                            Icon(Icons.Rounded.FilterList, contentDescription = stringResource(R.string.filter_cd))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "all" to language.text("सभी", "All"),
                            "unattempted" to language.text("बाकी", "Unattempted"),
                            "attempted" to language.text("पूर्ण", "Attempted"),
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tk.primarySoft,
                                    selectedLabelColor = tk.primary,
                                ),
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = language.text("कोई टेस्ट नहीं मिला", "No matching tests"),
                            subtitle = language.text("खोज या फ़िल्टर बदलकर देखें।", "Try adjusting your search or filters."),
                            actionLabel = language.text("फ़िल्टर साफ़ करें", "Clear Filters"),
                            onAction = {
                                search = ""
                                statusFilter = "all"
                                typeFilter = "all"
                                negativeFilter = "all"
                                sortBy = "newest"
                            },
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { test ->
                        TestListCard(
                            test = test,
                            language = language,
                            onClick = { onOpenTest(test) },
                        )
                    }
                }
            }

            if (showFilterSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showFilterSheet = false },
                    containerColor = tk.surface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = language.text("फ़िल्टर और क्रम", "Filter & Sort"),
                            style = MaterialTheme.typography.titleMedium,
                            color = tk.primary,
                        )
                        Text(language.text("टेस्ट का प्रकार", "Test Type"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("all" to "All", "pyq" to "PYQ", "practice_test" to "Practice", "daily_quiz" to "Daily Quiz", "current_affairs" to "Current Affairs").forEach { (k, lbl) ->
                                FilterChip(
                                    selected = typeFilter == k,
                                    onClick = { typeFilter = k },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                        Text(language.text("नेगेटिव मार्किंग", "Negative Marking"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("all" to "Any", "no" to "No Negative", "yes" to "With Negative").forEach { (k, lbl) ->
                                FilterChip(
                                    selected = negativeFilter == k,
                                    onClick = { negativeFilter = k },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                        Text(language.text("क्रमबद्ध करें", "Sort By"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("newest" to "Newest", "duration_asc" to "Shortest First", "questions_desc" to "Most Questions").forEach { (k, lbl) ->
                                FilterChip(
                                    selected = sortBy == k,
                                    onClick = { sortBy = k },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                        Button(
                            onClick = { showFilterSheet = false },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(language.text("लागू करें", "Apply"))
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyResultsTab(
    state: UiState<List<AttemptHistoryItem>>,
    language: AppLanguage,
    onRetry: () -> Unit,
    onOpenResult: (attemptId: String, testTitle: String) -> Unit,
    onOpenReview: (attemptId: String, testTitle: String) -> Unit,
) {
    val tk = TestKoshTheme.colors
    var search by remember { mutableStateOf("") }
    var performanceFilter by remember { mutableStateOf("all") }

    when (state) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> ErrorStateView(
            message = language.text("परिणाम लोड नहीं हो सके।", "Could not load test results."),
            retryLabel = language.text("पुनः प्रयास करें", "Retry"),
            onRetry = onRetry,
        )
        is UiState.Success -> {
            val q = search.trim().lowercase()
            val filtered = state.data.filter { item ->
                val pct = if (item.totalMarks > 0) (item.obtainedMarks / item.totalMarks) * 100.0 else 0.0
                val matchesQ = q.isEmpty() || item.displayTitle(language.isHindi).lowercase().contains(q)
                val matchesTier = when (performanceFilter) {
                    "high" -> pct >= 70.0
                    "mid" -> pct in 40.0..69.99
                    "low" -> pct < 40.0
                    else -> true
                }
                matchesQ && matchesTier
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(language.text("परिणाम खोजें...", "Search results...")) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_search_cd))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("results_search_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "all" to language.text("सभी", "All"),
                            "high" to "70%+",
                            "mid" to "40-69%",
                            "low" to "<40%",
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = performanceFilter == key,
                                onClick = { performanceFilter = key },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = language.text("कोई परिणाम उपलब्ध नहीं है", "No results yet"),
                            subtitle = language.text("कोई टेस्ट पूरा करने के बाद आपका स्कोर कार्ड यहाँ दिखेगा।", "Complete any test to see your score history here."),
                            icon = Icons.Rounded.AssignmentTurnedIn,
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        val title = item.displayTitle(language.isHindi)
                        val pct = if (item.totalMarks > 0) (item.obtainedMarks / item.totalMarks) * 100.0 else 0.0
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("result_history_card_${item.id}"),
                            onClick = { onOpenResult(item.id, title) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = tk.surface),
                            border = BorderStroke(1.dp, tk.border),
                        ) {
                            Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall, color = tk.primary, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Surface(color = testTypeBackground(item.testType, tk), shape = RoundedCornerShape(16.dp)) {
                                            Text(
                                                testTypeLabel(item.testType),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tk.textSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${formatMarks(item.obtainedMarks)} / ${formatMarks(item.totalMarks)}",
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (item.obtainedMarks < 0) tk.error else tk.primary,
                                            fontSize = 15.sp,
                                        )
                                        Text(
                                            text = "${String.format("%.1f", pct)}%",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (pct >= 50) tk.success else tk.warning,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "✓ ${item.correctAnswers}  ✗ ${item.wrongAnswers}  — ${item.unansweredQuestions}",
                                        fontSize = 12.sp,
                                        color = tk.textSecondary,
                                    )
                                    Text(
                                        text = "${formatDurationSeconds(item.timeTakenSeconds)} • ${formatIsoDate(item.submittedAt)}",
                                        fontSize = 11.sp,
                                        color = tk.textMuted,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onOpenReview(item.id, title) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(language.text("उत्तर समीक्षा", "Review Answers"), fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { onOpenResult(item.id, title) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(language.text("स्कोर कार्ड", "Score Card"), fontSize = 12.sp)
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
