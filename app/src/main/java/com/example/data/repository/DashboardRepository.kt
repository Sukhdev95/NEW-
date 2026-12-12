package com.example.data.repository

import com.example.data.model.AttemptHistoryItem
import com.example.data.model.DailyActivityPoint
import com.example.data.model.DashboardData
import com.example.data.model.ProfileDto
import com.example.data.model.TestAttemptDto
import com.example.data.model.TestDto
import com.example.data.remote.SupabaseClient
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

class DashboardRepository(private val client: SupabaseClient) {

    suspend fun loadDashboard(): DashboardData {
        val session = client.currentSession()
            ?: throw IllegalStateException("Please login again.")

        val profile: ProfileDto? = runCatching {
            val raw = client.restGet("profiles?select=id,full_name,mobile_number&id=eq.${session.userId}")
            client.decodeList<ProfileDto>(raw).firstOrNull()
        }.getOrNull()

        val attemptsRaw = client.restGet(
            "test_attempts?select=id,test_id,started_at,submitted_at,created_at,status," +
                "total_questions,attempted_questions,correct_answers,wrong_answers," +
                "unanswered_questions,obtained_marks,total_marks,time_taken_seconds" +
                "&user_id=eq.${session.userId}&status=eq.submitted&order=created_at.desc"
        )
        val attempts = client.decodeList<TestAttemptDto>(attemptsRaw)

        val testIds = attempts.mapNotNull { it.testId }.distinct()
        val testMap = mutableMapOf<String, TestDto>()
        if (testIds.isNotEmpty()) {
            runCatching {
                val testsRaw = client.restGet(
                    "tests?select=id,title,title_hi,title_en,test_type,negative_marking&id=${SupabaseClient.inFilter(testIds)}"
                )
                client.decodeList<TestDto>(testsRaw).forEach { test ->
                    testMap[test.id] = test
                }
            }
        }

        var totalQuestions = 0
        var attemptedQuestions = 0
        var correctAnswers = 0
        var wrongAnswers = 0
        var obtainedMarks = 0.0
        var maximumMarks = 0.0
        var percentageSum = 0.0
        var percentageCount = 0

        data class DayAccum(var tests: Int = 0, var questions: Int = 0, var correct: Int = 0)
        val dailyMap = mutableMapOf<LocalDate, DayAccum>()
        val zone = ZoneId.systemDefault()

        for (attempt in attempts) {
            val totalQ = attempt.totalQuestions ?: 0
            val attemptedQ = attempt.attemptedQuestions ?: 0
            val correct = attempt.correctAnswers ?: 0
            val wrong = attempt.wrongAnswers ?: 0
            val obtained = attempt.obtainedMarks ?: 0.0
            val max = attempt.totalMarks ?: 0.0

            totalQuestions += totalQ
            attemptedQuestions += attemptedQ
            correctAnswers += correct
            wrongAnswers += wrong
            obtainedMarks += obtained
            maximumMarks += max

            if (max > 0.0) {
                percentageSum += (obtained / max) * 100.0
                percentageCount++
            }

            val dateStr = attempt.startedAt ?: attempt.createdAt
            if (!dateStr.isNullOrBlank()) {
                runCatching {
                    val localDate = Instant.parse(dateStr).atZone(zone).toLocalDate()
                    val accum = dailyMap.getOrPut(localDate) { DayAccum() }
                    accum.tests += 1
                    accum.questions += attemptedQ
                    accum.correct += correct
                }
            }
        }

        val today = LocalDate.now(zone)
        val lastSevenDays = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val accum = dailyMap[date]
            DailyActivityPoint(
                dateKey = date.toString(),
                dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                tests = accum?.tests ?: 0,
                questions = accum?.questions ?: 0,
                correct = accum?.correct ?: 0,
                isToday = date == today,
            )
        }

        val activeDates = dailyMap.keys
        var currentStreak = 0
        var cursor = if (activeDates.contains(today)) today else today.minusDays(1)
        while (activeDates.contains(cursor)) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        var longestStreak = 0
        var runningStreak = 0
        var prevDate: LocalDate? = null
        for (date in activeDates.sorted()) {
            runningStreak = if (prevDate != null && prevDate.plusDays(1) == date) {
                runningStreak + 1
            } else {
                1
            }
            if (runningStreak > longestStreak) longestStreak = runningStreak
            prevDate = date
        }

        val recentAttempts = attempts.take(5).map { attempt ->
            val test = attempt.testId?.let { testMap[it] }
            AttemptHistoryItem(
                id = attempt.id,
                testId = attempt.testId.orEmpty(),
                testTitle = test?.title ?: test?.titleHi ?: test?.titleEn ?: "Test",
                testTitleHi = test?.titleHi ?: test?.title ?: test?.titleEn ?: "Test",
                testTitleEn = test?.titleEn ?: test?.title ?: test?.titleHi ?: "Test",
                testType = test?.testType ?: "unclassified",
                negativeMarking = test?.negativeMarking == true,
                startedAt = attempt.startedAt,
                submittedAt = attempt.submittedAt,
                createdAt = attempt.createdAt,
                totalQuestions = attempt.totalQuestions ?: 0,
                attemptedQuestions = attempt.attemptedQuestions ?: 0,
                correctAnswers = attempt.correctAnswers ?: 0,
                wrongAnswers = attempt.wrongAnswers ?: 0,
                unansweredQuestions = attempt.unansweredQuestions ?: 0,
                obtainedMarks = attempt.obtainedMarks ?: 0.0,
                totalMarks = attempt.totalMarks ?: 0.0,
                timeTakenSeconds = attempt.timeTakenSeconds ?: 0,
            )
        }

        val todayAccum = dailyMap[today]
        val displayName = profile?.fullName?.takeIf { it.isNotBlank() }
            ?: session.fullName

        return DashboardData(
            studentName = displayName,
            mobileNumber = profile?.mobileNumber ?: session.mobileNumber,
            totalTests = attempts.size,
            totalQuestions = totalQuestions,
            attemptedQuestions = attemptedQuestions,
            correctAnswers = correctAnswers,
            wrongAnswers = wrongAnswers,
            accuracy = if (attemptedQuestions == 0) 0.0 else (correctAnswers.toDouble() / attemptedQuestions) * 100.0,
            averagePercentage = if (percentageCount == 0) 0.0 else percentageSum / percentageCount,
            obtainedMarks = obtainedMarks,
            maximumMarks = maximumMarks,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            activeDays = activeDates.size,
            todayTests = todayAccum?.tests ?: 0,
            todayQuestions = todayAccum?.questions ?: 0,
            lastSevenDays = lastSevenDays,
            recentAttempts = recentAttempts,
        )
    }
}
