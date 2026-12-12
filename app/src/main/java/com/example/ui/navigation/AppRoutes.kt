package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object Splash : AppRoute

    @Serializable
    data object Auth : AppRoute

    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Notifications : AppRoute

    @Serializable
    data object Profile : AppRoute

    @Serializable
    data object Analytics : AppRoute

    @Serializable
    data object Support : AppRoute

    @Serializable
    data class Topics(
        val subjectName: String,
        val subjectDescription: String,
        val subjectIds: List<String>,
    ) : AppRoute

    @Serializable
    data class TopicTests(
        val subjectName: String,
        val topicName: String,
        val subjectIds: List<String>,
        val topicIds: List<String>,
    ) : AppRoute

    @Serializable
    data class TestCategory(
        val testType: String,
        val titleHi: String,
        val titleEn: String,
        val descriptionHi: String,
        val descriptionEn: String,
    ) : AppRoute

    @Serializable
    data object CurrentAffairs : AppRoute

    @Serializable
    data object DailyQuiz : AppRoute

    @Serializable
    data object Revision : AppRoute

    @Serializable
    data object SavedQuestions : AppRoute

    @Serializable
    data class TestInstructions(
        val testId: String,
        val testTitle: String,
        val examName: String,
        val description: String,
        val durationMinutes: Int,
        val totalQuestions: Int,
        val totalMarks: Double,
        val negativeMarking: Boolean,
        val negativeMarks: Double,
        val testType: String,
        val originalExamLabels: List<String>,
    ) : AppRoute

    @Serializable
    data class TestPlayer(
        val testId: String,
        val testTitle: String,
        val durationMinutes: Int,
        val totalMarks: Int,
    ) : AppRoute

    @Serializable
    data class Result(
        val attemptId: String,
        val testTitle: String,
    ) : AppRoute

    @Serializable
    data class AnswerReview(
        val attemptId: String,
        val testTitle: String,
    ) : AppRoute
}
