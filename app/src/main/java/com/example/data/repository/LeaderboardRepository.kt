package com.example.data.repository

import com.example.data.model.LeaderboardBundle
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardEntryDto
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.LeaderboardRpcResponseDto
import com.example.data.model.ProfileDto
import com.example.data.model.TestAttemptDto
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseException
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

class LeaderboardRepository(private val client: SupabaseClient) {

    suspend fun loadLeaderboard(
        period: LeaderboardPeriod,
        testId: String? = null,
    ): LeaderboardBundle {
        val session = client.currentSession()
            ?: throw IllegalStateException("Please login again.")

        val rpcResult = runCatching {
            val params = buildJsonObject {
                put("p_period", period.rpcValue)
                if (testId != null) {
                    put("p_test_id", testId)
                } else {
                    put("p_test_id", JsonNull)
                }
            }
            val element = client.rpc("get_student_leaderboard", params)
            val dto = client.json.decodeFromJsonElement<LeaderboardRpcResponseDto>(element)
            val entries = dto.entries.map { it.toDomain(session.userId) }
            val myEntry = dto.myEntry?.toDomain(session.userId)
                ?: entries.firstOrNull { it.isCurrentUser }
            LeaderboardBundle(
                period = period,
                testId = testId,
                totalParticipants = dto.totalParticipants.coerceAtLeast(entries.size),
                entries = entries,
                myEntry = myEntry,
                isGlobalRpcAvailable = true,
            )
        }

        val response = rpcResult.getOrNull()
        if (response != null) {
            return response
        }

        val err = rpcResult.exceptionOrNull()
        if (err is SupabaseException && (err.statusCode == 404 || err.rawBody.contains("PGRST202"))) {
            return loadSelfFallbackLeaderboard(session.userId, session.fullName, period, testId)
        }
        throw err ?: IllegalStateException("Failed to load leaderboard.")
    }

    private suspend fun loadSelfFallbackLeaderboard(
        userId: String,
        sessionFullName: String,
        period: LeaderboardPeriod,
        testId: String?,
    ): LeaderboardBundle {
        val profile = runCatching {
            val raw = client.restGet("profiles?select=id,full_name,mobile_number&id=eq.$userId")
            client.decodeList<ProfileDto>(raw).firstOrNull()
        }.getOrNull()

        val testFilter = if (testId != null) "&test_id=eq.$testId" else ""
        val rawAttempts = client.restGet(
            "test_attempts?select=id,test_id,started_at,submitted_at,created_at,status," +
                "total_questions,attempted_questions,correct_answers,wrong_answers," +
                "unanswered_questions,obtained_marks,total_marks,time_taken_seconds" +
                "&user_id=eq.$userId&status=eq.submitted$testFilter&order=created_at.desc"
        )
        val allAttempts = client.decodeList<TestAttemptDto>(rawAttempts)

        val nowUtc = LocalDate.now(ZoneOffset.UTC)
        val cutoffInstant: Instant? = when (period) {
            LeaderboardPeriod.WEEKLY -> nowUtc
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
            LeaderboardPeriod.MONTHLY -> nowUtc
                .withDayOfMonth(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
            LeaderboardPeriod.ALL_TIME -> null
        }

        val filteredAttempts = if (cutoffInstant == null) {
            allAttempts
        } else {
            allAttempts.filter { attempt ->
                val ts = attempt.submittedAt ?: attempt.createdAt ?: return@filter false
                runCatching { !Instant.parse(ts).isBefore(cutoffInstant) }.getOrDefault(false)
            }
        }

        if (filteredAttempts.isEmpty()) {
            return LeaderboardBundle(
                period = period,
                testId = testId,
                totalParticipants = 0,
                entries = emptyList(),
                myEntry = null,
                isGlobalRpcAvailable = false,
            )
        }

        var obtainedSum = 0.0
        var maxSum = 0.0
        var positiveMarksSum = 0.0
        var correctSum = 0
        var wrongSum = 0
        var attemptedSum = 0
        var timeSum = 0

        for (attempt in filteredAttempts) {
            val obtained = attempt.obtainedMarks ?: 0.0
            obtainedSum += obtained
            positiveMarksSum += obtained.coerceAtLeast(0.0)
            maxSum += (attempt.totalMarks ?: 0.0)
            correctSum += (attempt.correctAnswers ?: 0)
            wrongSum += (attempt.wrongAnswers ?: 0)
            attemptedSum += (attempt.attemptedQuestions ?: 0)
            timeSum += (attempt.timeTakenSeconds ?: 0)
        }

        val percentage = if (maxSum <= 0.0) 0.0 else ((obtainedSum / maxSum) * 1000.0).roundToInt() / 10.0
        val accuracyDenom = correctSum + wrongSum
        val accuracy = if (accuracyDenom <= 0) 0.0 else ((correctSum.toDouble() / accuracyDenom) * 1000.0).roundToInt() / 10.0
        val xpPoints = (positiveMarksSum * 10.0 + correctSum * 5.0 + filteredAttempts.size * 25.0)
            .roundToInt()
            .coerceAtLeast(0)
        val displayName = profile?.fullName?.takeIf { it.isNotBlank() }
            ?: sessionFullName.takeIf { it.isNotBlank() }
            ?: "Student"

        val myEntry = LeaderboardEntry(
            rank = 1,
            userId = userId,
            displayName = displayName,
            testsCompleted = filteredAttempts.size,
            totalObtainedMarks = obtainedSum,
            totalMaxMarks = maxSum,
            percentage = percentage,
            accuracy = accuracy,
            totalCorrect = correctSum,
            totalWrong = wrongSum,
            totalAttempted = attemptedSum,
            avgTimeSeconds = if (filteredAttempts.isEmpty()) 0 else timeSum / filteredAttempts.size,
            xpPoints = xpPoints,
            isCurrentUser = true,
        )

        return LeaderboardBundle(
            period = period,
            testId = testId,
            totalParticipants = 1,
            entries = listOf(myEntry),
            myEntry = myEntry,
            isGlobalRpcAvailable = false,
        )
    }

    private fun LeaderboardEntryDto.toDomain(currentUserId: String): LeaderboardEntry {
        return LeaderboardEntry(
            rank = rank,
            userId = userId,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: "Student",
            testsCompleted = testsCompleted,
            totalObtainedMarks = totalObtainedMarks,
            totalMaxMarks = totalMaxMarks,
            percentage = percentage,
            accuracy = accuracy,
            totalCorrect = totalCorrect,
            totalWrong = totalWrong,
            totalAttempted = totalAttempted,
            avgTimeSeconds = avgTimeSeconds,
            xpPoints = xpPoints,
            isCurrentUser = isCurrentUser || userId == currentUserId,
        )
    }
}
