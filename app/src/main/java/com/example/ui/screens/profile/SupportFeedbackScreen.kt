package com.example.ui.screens.profile

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.SupportCategory
import com.example.data.model.SupportFeedbackItem
import com.example.data.model.SupportHistoryBundle
import com.example.data.model.UiState
import com.example.data.prefs.AppLanguage
import com.example.data.repository.SupportBackendUnavailableException
import com.example.data.repository.SupportRepository
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.formatIsoDate
import com.example.ui.theme.TestKoshTheme
import kotlinx.coroutines.launch

private const val SUPPORT_EMAIL = "sukhdevgodara85@gmail.com"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SupportFeedbackScreen(
    repository: SupportRepository,
    language: AppLanguage,
    onBack: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedCategory by rememberSaveable { mutableStateOf(SupportCategory.BUG) }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var showEmailFallback by remember { mutableStateOf(false) }

    var historyState by remember { mutableStateOf<UiState<SupportHistoryBundle>>(UiState.Loading) }

    fun loadHistory() {
        scope.launch {
            historyState = UiState.Loading
            historyState = runCatching { repository.loadMyFeedback() }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message ?: "Failed to load history") },
                )
        }
    }

    LaunchedEffect(Unit) { loadHistory() }

    fun openEmailIntent() {
        val catLabel = categoryLabel(selectedCategory, isHindi = false)
        val mailSubject = "[TestKosh $catLabel] ${subject.ifBlank { "App Feedback" }}"
        val mailBody = message.ifBlank { "Describe your issue or suggestion here..." }
        val uri = Uri.parse(
            "mailto:$SUPPORT_EMAIL?subject=${Uri.encode(mailSubject)}&body=${Uri.encode(mailBody)}"
        )
        runCatching {
            context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
        }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar(
                    language.text(
                        "कोई ईमेल ऐप नहीं मिला। कृपया $SUPPORT_EMAIL पर लिखें।",
                        "No email app found. Please write to $SUPPORT_EMAIL.",
                    ),
                )
            }
        }
    }

    Scaffold(
        containerColor = tk.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tk.surface,
                    titleContentColor = tk.primary,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("support_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = tk.primary,
                        )
                    }
                },
                title = {
                    Text(
                        text = language.text("सहायता और सुझाव", "Help & Feedback"),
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
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "support_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(tk.primary, tk.primary.copy(alpha = 0.88f), tk.accent.copy(alpha = 0.85f)),
                                ),
                            )
                            .padding(18.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = language.text(
                                        "ऐप की कमी या सुझाव बताएं",
                                        "Report an Issue or Ask Us",
                                    ),
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = language.text(
                                        "गलत प्रश्न, तकनीकी समस्या या नया फीचर सुझाव — आपकी हर बात हमारे लिए महत्वपूर्ण है।",
                                        "Spot a wrong question, bug, or feature idea? Send it directly to the TestKosh team.",
                                    ),
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }

                item(key = "feedback_form") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = tk.surface),
                        border = BorderStroke(1.dp, tk.border),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = language.text("समस्या / विषय चुनें", "Select Category"),
                                style = MaterialTheme.typography.titleSmall,
                                color = tk.primary,
                                fontWeight = FontWeight.Bold,
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    Triple(SupportCategory.BUG, Icons.Outlined.BugReport, language.text("ऐप में कमी / बग", "App Issue")),
                                    Triple(SupportCategory.QUESTION_ERROR, Icons.Outlined.Quiz, language.text("गलत प्रश्न", "Wrong Question")),
                                    Triple(SupportCategory.SUGGESTION, Icons.Outlined.Lightbulb, language.text("सुझाव", "Suggestion")),
                                    Triple(SupportCategory.ACCOUNT_HELP, Icons.Outlined.HelpOutline, language.text("खाता / सहायता", "Account Help")),
                                ).forEach { (cat, icon, label) ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        leadingIcon = {
                                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = tk.primarySoft,
                                            selectedLabelColor = tk.primary,
                                            selectedLeadingIconColor = tk.primary,
                                        ),
                                        modifier = Modifier.testTag("support_cat_${cat.apiValue}"),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = subject,
                                onValueChange = { if (it.length <= 120) subject = it },
                                label = { Text(language.text("शीर्षक", "Subject")) },
                                placeholder = {
                                    Text(
                                        language.text(
                                            "उदा: टेस्ट खुलने में समस्या / प्रश्न #12 में त्रुटि",
                                            "e.g., Test not loading / Typo in Q12",
                                        ),
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("support_subject_input"),
                            )

                            OutlinedTextField(
                                value = message,
                                onValueChange = { if (it.length <= 1000) message = it },
                                label = { Text(language.text("विस्तार से बताएं", "Describe Details")) },
                                placeholder = {
                                    Text(
                                        language.text(
                                            "कृपया बताएं कि क्या समस्या आ रही है या आप क्या सुधार चाहते हैं...",
                                            "Explain what happened or what improvement you'd like to see...",
                                        ),
                                    )
                                },
                                minLines = 4,
                                maxLines = 7,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("support_message_input"),
                            )

                            Button(
                                onClick = {
                                    if (subject.trim().length < 3 || message.trim().length < 8) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                language.text(
                                                    "कृपया सही शीर्षक और कम से कम 8 अक्षरों का विवरण लिखें।",
                                                    "Please enter a subject and at least 8 characters of detail.",
                                                ),
                                            )
                                        }
                                        return@Button
                                    }
                                    scope.launch {
                                        isSubmitting = true
                                        runCatching {
                                            repository.submitFeedback(
                                                category = selectedCategory,
                                                subject = subject,
                                                message = message,
                                                screenContext = "home_dashboard_banner",
                                            )
                                        }.onSuccess {
                                            subject = ""
                                            message = ""
                                            showEmailFallback = false
                                            loadHistory()
                                            snackbarHostState.showSnackbar(
                                                language.text(
                                                    "आपकी रिपोर्ट सफलतापूर्वक भेज दी गई है!",
                                                    "Thank you! Your report has been submitted.",
                                                ),
                                            )
                                        }.onFailure { err ->
                                            if (err is SupportBackendUnavailableException) {
                                                showEmailFallback = true
                                                snackbarHostState.showSnackbar(
                                                    language.text(
                                                        "बैकएंड टेबल अभी सक्रिय नहीं है — आप नीचे से सीधे ईमेल भेज सकते हैं।",
                                                        "Backend table pending setup — use Send via Email below.",
                                                    ),
                                                )
                                            } else {
                                                snackbarHostState.showSnackbar(
                                                    err.message ?: language.text("भेजने में त्रुटि हुई", "Failed to submit"),
                                                )
                                            }
                                        }
                                        isSubmitting = false
                                    }
                                },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("submit_feedback_button"),
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = tk.onPrimary,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = language.text("रिपोर्ट / सुझाव भेजें", "Submit Feedback"),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = ::openEmailIntent,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("support_send_email_button"),
                            ) {
                                Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = language.text("सीधे ईमेल द्वारा भेजें", "Send via Email"),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                if (showEmailFallback) {
                    item(key = "email_notice") {
                        Surface(
                            color = tk.infoSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, tk.info.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(13.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = tk.info, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = language.text(
                                        "Supabase पर 010_support_feedback.sql लागू होने के बाद इन-ऐप टिकट सेव होने लगेंगे। तब तक आप ऊपर \"सीधे ईमेल द्वारा भेजें\" से रिपोर्ट भेज सकते हैं।",
                                        "Deploy 010_support_feedback.sql on Supabase to store tickets in-app. Meanwhile, you can send your drafted message via Email above.",
                                    ),
                                    fontSize = 12.sp,
                                    color = tk.textSecondary,
                                )
                            }
                        }
                    }
                }

                item(key = "history_header") {
                    Text(
                        text = language.text("आपकी पिछली रिपोर्ट्स", "Your Submitted Reports"),
                        style = MaterialTheme.typography.titleMedium,
                        color = tk.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                when (val h = historyState) {
                    is UiState.Loading -> item(key = "history_loading") { LoadingStateView() }
                    is UiState.Error -> item(key = "history_error") {
                        Text(
                            text = h.message,
                            color = tk.textSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                    is UiState.Success -> {
                        val bundle = h.data
                        if (!bundle.isBackendReady) {
                            item(key = "history_pending_setup") {
                                Surface(
                                    color = tk.surfaceSoft,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tk.border),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = language.text(
                                            "रिपोर्ट हिस्ट्री देखने के लिए Supabase पर 010_support_feedback.sql लागू करें।",
                                            "Apply 010_support_feedback.sql on Supabase to track ticket status here.",
                                        ),
                                        fontSize = 12.5.sp,
                                        color = tk.textSecondary,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                        } else if (bundle.items.isEmpty()) {
                            item(key = "history_empty") {
                                EmptyStateView(
                                    title = language.text("अभी तक कोई रिपोर्ट नहीं", "No reports submitted yet"),
                                    subtitle = language.text(
                                        "जब आप कोई समस्या या सुझाव भेजेंगे, तो उसकी स्थिति यहाँ दिखेगी।",
                                        "Any issue or suggestion you send will appear here with its status.",
                                    ),
                                    icon = Icons.Rounded.CheckCircle,
                                )
                            }
                        } else {
                            items(bundle.items, key = { it.id }) { item ->
                                SupportTicketCard(item = item, language = language)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportTicketCard(item: SupportFeedbackItem, language: AppLanguage) {
    val tk = TestKoshTheme.colors
    val statusColor = when (item.status) {
        "resolved" -> tk.success
        "in_review" -> tk.accent
        else -> tk.primary
    }
    val statusBg = when (item.status) {
        "resolved" -> tk.successSoft
        "in_review" -> tk.accentSoft
        else -> tk.primarySoft
    }
    val statusLabel = when (item.status) {
        "resolved" -> language.text("हल हो गया", "Resolved")
        "in_review" -> language.text("समीक्षा में", "In Review")
        else -> language.text("खुला", "Open")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("support_ticket_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = tk.surfaceSoft, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = categoryLabel(item.category, language.isHindi),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tk.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = statusLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(item.subject, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = tk.textPrimary)
            Text(item.message, fontSize = 12.5.sp, color = tk.textSecondary, maxLines = 3)
            item.createdAt?.let {
                Text(formatIsoDate(it), fontSize = 11.sp, color = tk.textMuted)
            }
        }
    }
}

private fun categoryLabel(category: SupportCategory, isHindi: Boolean): String = when (category) {
    SupportCategory.BUG -> if (isHindi) "ऐप में कमी" else "App Issue"
    SupportCategory.QUESTION_ERROR -> if (isHindi) "गलत प्रश्न" else "Wrong Question"
    SupportCategory.SUGGESTION -> if (isHindi) "सुझाव" else "Suggestion"
    SupportCategory.ACCOUNT_HELP -> if (isHindi) "खाता सहायता" else "Account Help"
}
