package com.example.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val mobileNumber: String,
)

@Serializable
data class SupabaseAuthUserDto(
    val id: String = "",
    val email: String? = null,
    @SerialName("user_metadata")
    val userMetadata: Map<String, JsonElement>? = null,
)

@Serializable
data class SupabaseAuthResponseDto(
    @SerialName("access_token")
    val accessToken: String? = null,
    @SerialName("refresh_token")
    val refreshToken: String? = null,
    val user: SupabaseAuthUserDto? = null,
    val session: SupabaseSessionDto? = null,
)

@Serializable
data class SupabaseSessionDto(
    @SerialName("access_token")
    val accessToken: String? = null,
    @SerialName("refresh_token")
    val refreshToken: String? = null,
    val user: SupabaseAuthUserDto? = null,
)

@Serializable
data class ProfileDto(
    val id: String = "",
    @SerialName("full_name")
    val fullName: String? = null,
    @SerialName("mobile_number")
    val mobileNumber: String? = null,
)

@Serializable
data class ExamDto(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    @SerialName("is_active")
    val isActive: Boolean? = true,
)

@Serializable
data class SubjectDto(
    val id: String = "",
    val name: String = "",
    @SerialName("name_hi")
    val nameHi: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    val description: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = 0,
    @SerialName("is_active")
    val isActive: Boolean? = true,
)

@Serializable
data class TopicDto(
    val id: String = "",
    @SerialName("subject_id")
    val subjectId: String? = null,
    val name: String = "",
    @SerialName("name_hi")
    val nameHi: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    val description: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = 0,
    @SerialName("is_active")
    val isActive: Boolean? = true,
)

data class SubjectCatalogItem(
    val name: String,
    val description: String,
    val subjectIds: List<String>,
    val sortOrder: Int,
)

data class TopicCatalogItem(
    val name: String,
    val description: String,
    val topicIds: List<String>,
    val sortOrder: Int,
)

@Serializable
data class TestDto(
    val id: String = "",
    val title: String? = null,
    @SerialName("title_hi")
    val titleHi: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    val description: String? = null,
    @SerialName("subject_id")
    val subjectId: String? = null,
    @SerialName("topic_id")
    val topicId: String? = null,
    @SerialName("duration_minutes")
    val durationMinutes: Int? = 0,
    @SerialName("total_questions")
    val totalQuestions: Int? = 0,
    @SerialName("total_marks")
    val totalMarks: Double? = 0.0,
    @SerialName("negative_marking")
    val negativeMarking: Boolean? = false,
    @SerialName("negative_marks")
    val negativeMarks: Double? = 0.0,
    @SerialName("test_type")
    val testType: String? = "unclassified",
    @SerialName("original_exam_name")
    val originalExamName: String? = null,
    @SerialName("original_exam_year")
    val originalExamYear: Int? = null,
    @SerialName("exam_shift")
    val examShift: String? = null,
    @SerialName("is_published")
    val isPublished: Boolean? = true,
    @SerialName("created_at")
    val createdAt: String? = null,
)

data class TestListItem(
    val id: String,
    val title: String,
    val titleHi: String,
    val titleEn: String,
    val description: String,
    val subjectId: String?,
    val topicId: String?,
    val durationMinutes: Int,
    val totalQuestions: Int,
    val totalMarks: Double,
    val negativeMarking: Boolean,
    val negativeMarks: Double,
    val testType: String,
    val originalExamName: String?,
    val originalExamYear: Int?,
    val examShift: String?,
    val createdAt: String?,
    val isAttempted: Boolean = false,
    val latestAttemptId: String? = null,
    val latestObtainedMarks: Double? = null,
    val latestTotalMarks: Double? = null,
    val originalExamLabels: List<String> = emptyList(),
) {
    fun displayTitle(isHindi: Boolean): String {
        val preferred = if (isHindi) titleHi else titleEn
        val alternate = if (isHindi) titleEn else titleHi
        return when {
            preferred.isNotBlank() -> preferred
            alternate.isNotBlank() -> alternate
            title.isNotBlank() -> title
            else -> "Mock Test"
        }
    }
}

@Serializable
data class TestQuestionMappingDto(
    @SerialName("test_id")
    val testId: String? = null,
    @SerialName("question_id")
    val questionId: String = "",
    val marks: Double? = null,
    @SerialName("negative_marks")
    val negativeMarks: Double? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
)

@Serializable
data class QuestionOptionDto(
    val id: String = "",
    @SerialName("question_id")
    val questionId: String? = null,
    @SerialName("option_text")
    val optionText: String? = null,
    @SerialName("option_text_hi")
    val optionTextHi: String? = null,
    @SerialName("option_text_en")
    val optionTextEn: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = 0,
) {
    fun localizedText(isHindi: Boolean): String {
        val preferred = if (isHindi) optionTextHi else optionTextEn
        val alternate = if (isHindi) optionTextEn else optionTextHi
        return when {
            !preferred.isNullOrBlank() -> preferred.trim()
            !alternate.isNullOrBlank() -> alternate.trim()
            else -> optionText.orEmpty()
        }
    }
}

@Serializable
data class QuestionDto(
    val id: String = "",
    @SerialName("test_id")
    val testId: String? = null,
    @SerialName("subject_id")
    val subjectId: String? = null,
    @SerialName("topic_id")
    val topicId: String? = null,
    @SerialName("question_text")
    val questionText: String? = null,
    @SerialName("question_text_hi")
    val questionTextHi: String? = null,
    @SerialName("question_text_en")
    val questionTextEn: String? = null,
    @SerialName("question_origin")
    val questionOrigin: String? = null,
    @SerialName("original_exam_name")
    val originalExamName: String? = null,
    @SerialName("original_exam_year")
    val originalExamYear: Int? = null,
    @SerialName("question_image_url")
    val questionImageUrl: String? = null,
    val marks: Double? = 1.0,
    @SerialName("negative_marks")
    val negativeMarks: Double? = 0.0,
    @SerialName("sort_order")
    val sortOrder: Int? = 0,
    @SerialName("question_options")
    val questionOptions: List<QuestionOptionDto> = emptyList(),
)

data class TestQuestionItem(
    val id: String,
    val questionText: String,
    val questionTextHi: String,
    val questionTextEn: String,
    val questionOrigin: String?,
    val originalExamName: String?,
    val originalExamYear: Int?,
    val questionImageUrl: String?,
    val marks: Double,
    val negativeMarks: Double,
    val sortOrder: Int,
    val options: List<QuestionOptionDto>,
) {
    fun localizedText(isHindi: Boolean): String {
        val preferred = if (isHindi) questionTextHi else questionTextEn
        val alternate = if (isHindi) questionTextEn else questionTextHi
        return when {
            preferred.isNotBlank() -> preferred.trim()
            alternate.isNotBlank() -> alternate.trim()
            else -> questionText
        }
    }
}

@Serializable
data class TestAttemptDto(
    val id: String = "",
    @SerialName("user_id")
    val userId: String? = null,
    @SerialName("test_id")
    val testId: String? = null,
    @SerialName("started_at")
    val startedAt: String? = null,
    @SerialName("submitted_at")
    val submittedAt: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    val status: String? = null,
    @SerialName("total_questions")
    val totalQuestions: Int? = 0,
    @SerialName("attempted_questions")
    val attemptedQuestions: Int? = 0,
    @SerialName("correct_answers")
    val correctAnswers: Int? = 0,
    @SerialName("wrong_answers")
    val wrongAnswers: Int? = 0,
    @SerialName("unanswered_questions")
    val unansweredQuestions: Int? = 0,
    @SerialName("obtained_marks")
    val obtainedMarks: Double? = 0.0,
    @SerialName("total_marks")
    val totalMarks: Double? = 0.0,
    @SerialName("time_taken_seconds")
    val timeTakenSeconds: Int? = 0,
)

data class AttemptHistoryItem(
    val id: String,
    val testId: String,
    val testTitle: String,
    val testTitleHi: String,
    val testTitleEn: String,
    val testType: String,
    val negativeMarking: Boolean,
    val startedAt: String?,
    val submittedAt: String?,
    val createdAt: String?,
    val totalQuestions: Int,
    val attemptedQuestions: Int,
    val correctAnswers: Int,
    val wrongAnswers: Int,
    val unansweredQuestions: Int,
    val obtainedMarks: Double,
    val totalMarks: Double,
    val timeTakenSeconds: Int,
) {
    fun displayTitle(isHindi: Boolean): String {
        val preferred = if (isHindi) testTitleHi else testTitleEn
        val alternate = if (isHindi) testTitleEn else testTitleHi
        return when {
            preferred.isNotBlank() -> preferred
            alternate.isNotBlank() -> alternate
            else -> testTitle.ifBlank { "Test" }
        }
    }
}

data class DailyActivityPoint(
    val dateKey: String,
    val dayLabel: String,
    val tests: Int,
    val questions: Int,
    val correct: Int,
    val isToday: Boolean,
)

data class DashboardData(
    val studentName: String,
    val mobileNumber: String,
    val totalTests: Int,
    val totalQuestions: Int,
    val attemptedQuestions: Int,
    val correctAnswers: Int,
    val wrongAnswers: Int,
    val accuracy: Double,
    val averagePercentage: Double,
    val obtainedMarks: Double,
    val maximumMarks: Double,
    val currentStreak: Int,
    val longestStreak: Int,
    val activeDays: Int,
    val todayTests: Int,
    val todayQuestions: Int,
    val lastSevenDays: List<DailyActivityPoint>,
    val recentAttempts: List<AttemptHistoryItem>,
)

data class AttemptReviewItem(
    val questionId: String,
    val questionText: String,
    val questionTextHi: String,
    val questionTextEn: String,
    val questionImageUrl: String?,
    val selectedOptionId: String?,
    val correctOptionId: String?,
    val isCorrect: Boolean,
    val isMarkedForReview: Boolean,
    val marksAwarded: Double,
    val explanationText: String?,
    val explanationTextHi: String?,
    val explanationTextEn: String?,
    val options: List<QuestionOptionDto>,
) {
    fun localizedQuestion(isHindi: Boolean): String {
        val preferred = if (isHindi) questionTextHi else questionTextEn
        val alternate = if (isHindi) questionTextEn else questionTextHi
        return when {
            preferred.isNotBlank() -> preferred.trim()
            alternate.isNotBlank() -> alternate.trim()
            else -> questionText
        }
    }

    fun localizedExplanation(isHindi: Boolean): String {
        val preferred = if (isHindi) explanationTextHi else explanationTextEn
        val alternate = if (isHindi) explanationTextEn else explanationTextHi
        return when {
            !preferred.isNullOrBlank() -> preferred.trim()
            !alternate.isNullOrBlank() -> alternate.trim()
            else -> explanationText.orEmpty().trim()
        }
    }
}

@Serializable
data class TopicAnalyticsDto(
    @SerialName("subject_name")
    val subjectName: String? = null,
    @SerialName("topic_name")
    val topicName: String? = null,
    @SerialName("total_answer_records")
    val totalQuestions: Int? = 0,
    @SerialName("correct_answers")
    val correctAnswers: Int? = 0,
    @SerialName("wrong_answers")
    val wrongAnswers: Int? = 0,
    @SerialName("unanswered_questions")
    val unansweredQuestions: Int? = 0,
)

@Serializable
data class TrendAttemptDto(
    @SerialName("submitted_at")
    val submittedAt: String? = null,
    @SerialName("test_title")
    val testTitle: String? = null,
    @SerialName("obtained_marks")
    val obtainedMarks: Double? = 0.0,
    @SerialName("total_marks")
    val totalMarks: Double? = 0.0,
    @SerialName("correct_answers")
    val correctAnswers: Int? = 0,
    @SerialName("wrong_answers")
    val wrongAnswers: Int? = 0,
    @SerialName("unanswered_questions")
    val unansweredQuestions: Int? = 0,
    @SerialName("time_taken_seconds")
    val timeTakenSeconds: Int? = 0,
)

data class SubjectAnalyticsItem(
    val subjectName: String,
    val totalQuestions: Int,
    val correctAnswers: Int,
    val wrongAnswers: Int,
    val unansweredQuestions: Int,
) {
    val attempted: Int get() = correctAnswers + wrongAnswers
    val accuracy: Double get() = if (attempted == 0) 0.0 else (correctAnswers.toDouble() / attempted) * 100.0
}

data class LearningAction(
    val title: String,
    val subtitle: String,
    val isWarning: Boolean,
)

data class PerformanceAnalyticsBundle(
    val topics: List<TopicAnalyticsDto>,
    val subjects: List<SubjectAnalyticsItem>,
    val trendAttempts: List<TrendAttemptDto>,
    val totalQuestions: Int,
    val totalCorrect: Int,
    val totalWrong: Int,
    val totalUnanswered: Int,
    val totalAttempted: Int,
    val overallAccuracy: Double,
    val strongestSubject: SubjectAnalyticsItem?,
    val weakestSubject: SubjectAnalyticsItem?,
    val weakTopics: List<TopicAnalyticsDto>,
    val recommendedActions: List<LearningAction>,
)

data class RevisionQuestionItem(
    val questionId: String,
    val revisionStatus: String,
    val subjectId: String?,
    val subjectName: String?,
    val topicId: String?,
    val topicName: String?,
    val questionText: String,
    val questionTextHi: String,
    val questionTextEn: String,
    val questionOrigin: String?,
    val originalExamName: String?,
    val originalExamYear: Int?,
    val options: List<QuestionOptionDto>,
    val correctOptionId: String?,
    val explanationText: String?,
    val explanationTextHi: String?,
    val explanationTextEn: String?,
    val wrongCount: Int,
    val practiceCount: Int,
) {
    fun localizedQuestion(isHindi: Boolean): String {
        val preferred = if (isHindi) questionTextHi else questionTextEn
        val alternate = if (isHindi) questionTextEn else questionTextHi
        return when {
            preferred.isNotBlank() -> preferred.trim()
            alternate.isNotBlank() -> alternate.trim()
            else -> questionText
        }
    }
}

data class RevisionData(
    val items: List<RevisionQuestionItem>,
    val masteredItems: List<RevisionQuestionItem>,
    val wrongCount: Int,
    val unansweredCount: Int,
    val masteredCount: Int,
)

data class RevisionAnswerFeedback(
    val correctOptionId: String?,
    val isCorrect: Boolean,
    val explanationText: String?,
    val explanationTextHi: String?,
    val explanationTextEn: String?,
) {
    fun localizedExplanation(isHindi: Boolean): String {
        val preferred = if (isHindi) explanationTextHi else explanationTextEn
        val alternate = if (isHindi) explanationTextEn else explanationTextHi
        return when {
            !preferred.isNullOrBlank() -> preferred.trim()
            !alternate.isNullOrBlank() -> alternate.trim()
            else -> explanationText.orEmpty().trim()
        }
    }
}

data class SavedQuestionItem(
    val questionId: String,
    val questionText: String,
    val questionTextHi: String,
    val questionTextEn: String,
    val subjectId: String?,
    val subjectName: String,
    val topicId: String?,
    val topicName: String,
    val questionOrigin: String?,
    val originalExamName: String?,
    val originalExamYear: Int?,
    val savedAt: String?,
    val options: List<QuestionOptionDto>,
    val correctOptionId: String?,
    val explanationText: String?,
    val explanationTextHi: String?,
    val explanationTextEn: String?,
) {
    fun localizedQuestion(isHindi: Boolean): String {
        val preferred = if (isHindi) questionTextHi else questionTextEn
        val alternate = if (isHindi) questionTextEn else questionTextHi
        return when {
            preferred.isNotBlank() -> preferred.trim()
            alternate.isNotBlank() -> alternate.trim()
            else -> questionText
        }
    }

    fun localizedExplanation(isHindi: Boolean): String {
        val preferred = if (isHindi) explanationTextHi else explanationTextEn
        val alternate = if (isHindi) explanationTextEn else explanationTextHi
        return when {
            !preferred.isNullOrBlank() -> preferred.trim()
            !alternate.isNullOrBlank() -> alternate.trim()
            else -> explanationText.orEmpty().trim()
        }
    }
}

@Serializable
data class NotificationItem(
    val id: String = "",
    @SerialName("title_hi")
    val titleHi: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("body_hi")
    val bodyHi: String? = null,
    @SerialName("body_en")
    val bodyEn: String? = null,
    val priority: String? = "normal",
    @SerialName("is_read")
    val isRead: Boolean? = false,
    @SerialName("published_at")
    val publishedAt: String? = null,
) {
    fun displayTitle(isHindi: Boolean): String {
        val preferred = if (isHindi) titleHi else titleEn
        val alternate = if (isHindi) titleEn else titleHi
        return when {
            !preferred.isNullOrBlank() -> preferred.trim()
            !alternate.isNullOrBlank() -> alternate.trim()
            else -> if (isHindi) "सूचना" else "Announcement"
        }
    }

    fun displayBody(isHindi: Boolean): String {
        val preferred = if (isHindi) bodyHi else bodyEn
        val alternate = if (isHindi) bodyEn else bodyHi
        return when {
            !preferred.isNullOrBlank() -> preferred.trim()
            !alternate.isNullOrBlank() -> alternate.trim()
            else -> ""
        }
    }
}

enum class LeaderboardPeriod(val rpcValue: String) {
    WEEKLY("week"),
    MONTHLY("month"),
    ALL_TIME("all"),
}

enum class LeaderboardMetric {
    XP,
    SCORE,
    ACCURACY,
}

@Serializable
data class LeaderboardEntryDto(
    val rank: Int = 0,
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("tests_completed")
    val testsCompleted: Int = 0,
    @SerialName("total_obtained_marks")
    val totalObtainedMarks: Double = 0.0,
    @SerialName("total_max_marks")
    val totalMaxMarks: Double = 0.0,
    val percentage: Double = 0.0,
    val accuracy: Double = 0.0,
    @SerialName("total_correct")
    val totalCorrect: Int = 0,
    @SerialName("total_wrong")
    val totalWrong: Int = 0,
    @SerialName("total_attempted")
    val totalAttempted: Int = 0,
    @SerialName("avg_time_seconds")
    val avgTimeSeconds: Int = 0,
    @SerialName("xp_points")
    val xpPoints: Int = 0,
    @SerialName("is_current_user")
    val isCurrentUser: Boolean = false,
)

@Serializable
data class LeaderboardRpcResponseDto(
    val period: String = "all",
    @SerialName("test_id")
    val testId: String? = null,
    @SerialName("total_participants")
    val totalParticipants: Int = 0,
    val entries: List<LeaderboardEntryDto> = emptyList(),
    @SerialName("my_entry")
    val myEntry: LeaderboardEntryDto? = null,
)

data class LeaderboardEntry(
    val rank: Int,
    val userId: String,
    val displayName: String,
    val testsCompleted: Int,
    val totalObtainedMarks: Double,
    val totalMaxMarks: Double,
    val percentage: Double,
    val accuracy: Double,
    val totalCorrect: Int,
    val totalWrong: Int,
    val totalAttempted: Int,
    val avgTimeSeconds: Int,
    val xpPoints: Int,
    val isCurrentUser: Boolean,
) {
    val initials: String
        get() {
            val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> "S"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts.first().first()}${parts.last().first()}".uppercase()
            }
        }
}

data class LeaderboardBundle(
    val period: LeaderboardPeriod,
    val testId: String?,
    val totalParticipants: Int,
    val entries: List<LeaderboardEntry>,
    val myEntry: LeaderboardEntry?,
    val isGlobalRpcAvailable: Boolean,
)

enum class SupportCategory(val apiValue: String) {
    BUG("bug"),
    QUESTION_ERROR("question_error"),
    SUGGESTION("suggestion"),
    ACCOUNT_HELP("account_help");

    companion object {
        fun fromApi(value: String?): SupportCategory =
            entries.firstOrNull { it.apiValue == value } ?: BUG
    }
}

@Serializable
data class SupportFeedbackDto(
    val id: String = "",
    @SerialName("user_id")
    val userId: String? = null,
    val category: String = "bug",
    val subject: String = "",
    val message: String = "",
    @SerialName("screen_context")
    val screenContext: String? = null,
    val status: String = "open",
    @SerialName("created_at")
    val createdAt: String? = null,
)

data class SupportFeedbackItem(
    val id: String,
    val category: SupportCategory,
    val subject: String,
    val message: String,
    val status: String,
    val createdAt: String?,
)

data class SupportHistoryBundle(
    val items: List<SupportFeedbackItem>,
    val isBackendReady: Boolean,
)


