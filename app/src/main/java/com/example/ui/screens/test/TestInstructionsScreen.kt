package com.example.ui.screens.test

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.AppLanguage
import com.example.ui.components.formatMarks
import com.example.ui.components.testTypeLabel
import com.example.ui.theme.TestKoshTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TestInstructionsScreen(
    testTitle: String,
    examName: String,
    description: String,
    durationMinutes: Int,
    totalQuestions: Int,
    totalMarks: Double,
    negativeMarking: Boolean,
    negativeMarks: Double,
    testType: String,
    originalExamLabels: List<String>,
    language: AppLanguage,
    onBack: () -> Unit,
    onStartTest: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val perQuestionMarks = if (totalQuestions > 0) totalMarks / totalQuestions else 1.0

    Scaffold(
        containerColor = tk.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tk.surface, titleContentColor = tk.primary),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("instructions_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(language.text("टेस्ट निर्देश", "Test Instructions")) },
            )
        },
        bottomBar = {
            Surface(
                color = tk.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            ) {
                Button(
                    onClick = onStartTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp)
                        .testTag("start_test_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = language.text("टेस्ट शुरू करें", "Start Test Now"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Text(
                            text = testTypeLabel(testType),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = testTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (examName.isNotBlank()) {
                        Text(examName, color = Color.White.copy(alpha = 0.8f), fontSize = 12.5.sp)
                    }
                    if (description.isNotBlank()) {
                        Text(description, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    }
                    if (originalExamLabels.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            originalExamLabels.forEach { lbl ->
                                Surface(color = Color.White.copy(alpha = 0.15f), shape = RoundedCornerShape(10.dp)) {
                                    Text(lbl, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OverviewTile(Icons.Outlined.Quiz, "$totalQuestions", language.text("प्रश्न", "Questions"), Modifier.weight(1f))
                OverviewTile(Icons.Outlined.Timer, "$durationMinutes", language.text("मिनट", "Minutes"), Modifier.weight(1f))
                OverviewTile(Icons.Outlined.Stars, formatMarks(totalMarks), language.text("कुल अंक", "Total Marks"), Modifier.weight(1f))
            }

            Surface(
                color = if (negativeMarking) tk.warningSoft else tk.successSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (negativeMarking) tk.warning else tk.success,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = language.text("अंक योजना", "Marking Scheme"),
                            fontWeight = FontWeight.Bold,
                            color = if (negativeMarking) tk.warning else tk.success,
                            fontSize = 13.sp,
                        )
                        Text(
                            text = if (negativeMarking) {
                                language.text(
                                    "सही उत्तर: +${formatMarks(perQuestionMarks)} अंक • गलत उत्तर: -${formatMarks(negativeMarks)} अंक",
                                    "Correct: +${formatMarks(perQuestionMarks)} marks • Wrong: -${formatMarks(negativeMarks)} marks",
                                )
                            } else {
                                language.text(
                                    "सही उत्तर: +${formatMarks(perQuestionMarks)} अंक • कोई नेगेटिव मार्किंग नहीं",
                                    "Correct: +${formatMarks(perQuestionMarks)} marks • No negative marking",
                                )
                            },
                            fontSize = 12.sp,
                            color = tk.textPrimary,
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = tk.surface),
                border = BorderStroke(1.dp, tk.border),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = language.text("महत्वपूर्ण निर्देश", "General Instructions"),
                        style = MaterialTheme.typography.titleMedium,
                        color = tk.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    val instructions = if (language.isHindi) {
                        listOf(
                            "टेस्ट शुरू होते ही ऊपर काउंटडाउन टाइमर चालू हो जाएगा।",
                            "समय समाप्त होने पर टेस्ट अपने आप सबमिट हो जाएगा।",
                            "आपके चुने हुए उत्तर स्वतः सर्वर पर सुरक्षित होते रहते हैं।",
                            "कठिन प्रश्नों को बाद में देखने के लिए 'Review' मार्क कर सकते हैं।",
                            "प्रश्न सूची (Question Palette) से किसी भी प्रश्न पर सीधे जा सकते हैं।",
                            "टेस्ट के दौरान आप प्रश्न व विकल्पों की भाषा हिंदी/अंग्रेजी में बदल सकते हैं।",
                            "बीच में टेस्ट से बाहर निकलने पर वर्तमान प्रयास रद्द माना जाएगा।",
                        )
                    } else {
                        listOf(
                            "The countdown timer starts immediately once you begin the test.",
                            "The test submits automatically when the timer reaches 00:00:00.",
                            "Your selected answers auto-save continuously to the server.",
                            "You can mark tricky questions for Review and revisit them anytime.",
                            "Use the Question Palette to jump directly to any question.",
                            "You can toggle Q&A language (Hindi/English) and text size during the test.",
                            "Exiting mid-test cancels the active attempt.",
                        )
                    }

                    instructions.forEachIndexed { idx, line ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(tk.primarySoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${idx + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tk.primary)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(line, fontSize = 13.sp, color = tk.textPrimary, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewTile(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    val tk = TestKoshTheme.colors
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = tk.surface),
        border = BorderStroke(1.dp, tk.border),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = tk.primary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = tk.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, fontSize = 11.sp, color = tk.textSecondary, maxLines = 1)
        }
    }
}
