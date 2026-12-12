package com.example.data.repository

import com.example.data.model.LearningAction
import com.example.data.model.NotificationItem
import com.example.data.model.PerformanceAnalyticsBundle
import com.example.data.model.ProfileDto
import com.example.data.model.QuestionOptionDto
import com.example.data.model.RevisionAnswerFeedback
import com.example.data.model.RevisionData
import com.example.data.model.RevisionQuestionItem
import com.example.data.model.SubjectAnalyticsItem
import com.example.data.model.TopicAnalyticsDto
import com.example.data.model.TrendAttemptDto
import com.example.data.prefs.AppPreferences
import com.example.data.remote.SupabaseClient
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class AnalyticsRevisionRepository(
    private val client: SupabaseClient,
    private val prefs: AppPreferences,
) {

    suspend fun loadPerformanceAnalytics(): PerformanceAnalyticsBundle {
        val topicsRaw = client.rpc("get_student_performance_analytics").toString()
        val topics = client.decodeList<TopicAnalyticsDto>(topicsRaw)

        val trendRaw = runCatching {
            client.rpc("get_student_performance_trend").toString()
        }.getOrDefault("[]")
        val trendAttempts = client.decodeList<TrendAttemptDto>(trendRaw)

        var totalQ = 0
        var totalCorrect = 0
        var totalWrong = 0
        var totalUnanswered = 0

        data class SubjAccum(var total: Int = 0, var correct: Int = 0, var wrong: Int = 0, var unans: Int = 0)
        val subjMap = linkedMapOf<String, SubjAccum>()

        for (t in topics) {
            val q = t.totalQuestions ?: 0
            val c = t.correctAnswers ?: 0
            val w = t.wrongAnswers ?: 0
            val u = t.unansweredQuestions ?: 0
            totalQ += q
            totalCorrect += c
            totalWrong += w
            totalUnanswered += u

            val sName = t.subjectName?.trim()?.takeIf { it.isNotEmpty() } ?: "Other"
            val accum = subjMap.getOrPut(sName) { SubjAccum() }
            accum.total += q
            accum.correct += c
            accum.wrong += w
            accum.unans += u
        }

        val subjects = subjMap.map { (name, a) ->
            SubjectAnalyticsItem(
                subjectName = name,
                totalQuestions = a.total,
                correctAnswers = a.correct,
                wrongAnswers = a.wrong,
                unansweredQuestions = a.unans,
            )
        }.sortedByDescending { it.accuracy }

        val attemptedSubjects = subjects.filter { it.attempted > 0 }
        val strongest = attemptedSubjects.maxByOrNull { it.accuracy }
        val weakest = attemptedSubjects.minByOrNull { it.accuracy }

        val weakTopics = topics.filter { t ->
            val att = (t.correctAnswers ?: 0) + (t.wrongAnswers ?: 0)
            if (att < 3) false else ((t.correctAnswers ?: 0).toDouble() / att) * 100.0 < 60.0
        }.sortedBy { t ->
            val att = (t.correctAnswers ?: 0) + (t.wrongAnswers ?: 0)
            if (att == 0) 0.0 else ((t.correctAnswers ?: 0).toDouble() / att) * 100.0
        }

        val totalAttempted = totalCorrect + totalWrong
        val overallAcc = if (totalAttempted == 0) 0.0 else (totalCorrect.toDouble() / totalAttempted) * 100.0

        val actions = mutableListOf<LearningAction>()
        weakest?.let {
            if (it.accuracy < 65.0) {
                actions.add(
                    LearningAction(
                        title = "Focus on ${it.subjectName}",
                        subtitle = "Accuracy is ${it.accuracy.toInt()}% (${it.correctAnswers}/${it.attempted} correct). Practice more topic tests.",
                        isWarning = true,
                    )
                )
            }
        }
        if (weakTopics.isNotEmpty()) {
            val topWeak = weakTopics.first()
            actions.add(
                LearningAction(
                    title = "Revise ${topWeak.topicName ?: "Weak Topics"}",
                    subtitle = "${weakTopics.size} topic(s) below 60% accuracy. Use Revision Hub to clear mistakes.",
                    isWarning = true,
                )
            )
        }
        if (totalUnanswered > totalCorrect && totalQ > 0) {
            actions.add(
                LearningAction(
                    title = "Improve Question Coverage",
                    subtitle = "$totalUnanswered questions were left unanswered. Try timed practice sets.",
                    isWarning = false,
                )
            )
        }
        strongest?.let {
            if (it.accuracy >= 75.0) {
                actions.add(
                    LearningAction(
                        title = "Strong hold on ${it.subjectName}",
                        subtitle = "Maintaining ${it.accuracy.toInt()}% accuracy! Keep revising with PYQs.",
                        isWarning = false,
                    )
                )
            }
        }

        return PerformanceAnalyticsBundle(
            topics = topics,
            subjects = subjects,
            trendAttempts = trendAttempts,
            totalQuestions = totalQ,
            totalCorrect = totalCorrect,
            totalWrong = totalWrong,
            totalUnanswered = totalUnanswered,
            totalAttempted = totalAttempted,
            overallAccuracy = overallAcc,
            strongestSubject = strongest,
            weakestSubject = weakest,
            weakTopics = weakTopics,
            recommendedActions = actions,
        )
    }

    suspend fun loadRevisionQuestions(): RevisionData {
        val el = client.rpc(
            "get_student_revision_questions",
            buildJsonObject {
                put("p_filter", "all")
                put("p_subject_id", JsonNull)
                put("p_topic_id", JsonNull)
            },
        )
        val obj = el.jsonObject
        val items = parseRevisionList(obj["items"] as? JsonArray)
        val mastered = parseRevisionList(obj["mastered_items"] as? JsonArray)
        return RevisionData(
            items = items,
            masteredItems = mastered,
            wrongCount = obj["wrong_count"]?.jsonPrimitive?.intOrNull ?: 0,
            unansweredCount = obj["unanswered_count"]?.jsonPrimitive?.intOrNull ?: 0,
            masteredCount = obj["mastered_count"]?.jsonPrimitive?.intOrNull ?: 0,
        )
    }

    private fun parseRevisionList(arr: JsonArray?): List<RevisionQuestionItem> {
        if (arr == null) return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val opts = (obj["options"] as? JsonArray)?.mapNotNull { optEl ->
                val optObj = optEl as? JsonObject ?: return@mapNotNull null
                QuestionOptionDto(
                    id = optObj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    optionText = optObj["option_text"]?.jsonPrimitive?.contentOrNull,
                    optionTextHi = optObj["option_text_hi"]?.jsonPrimitive?.contentOrNull,
                    optionTextEn = optObj["option_text_en"]?.jsonPrimitive?.contentOrNull,
                    sortOrder = optObj["sort_order"]?.jsonPrimitive?.intOrNull ?: 0,
                )
            }?.sortedBy { it.sortOrder ?: 0 }.orEmpty()

            RevisionQuestionItem(
                questionId = obj["question_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                revisionStatus = obj["revision_status"]?.jsonPrimitive?.contentOrNull ?: "wrong",
                subjectId = obj["subject_id"]?.jsonPrimitive?.contentOrNull,
                subjectName = obj["subject_name"]?.jsonPrimitive?.contentOrNull,
                topicId = obj["topic_id"]?.jsonPrimitive?.contentOrNull,
                topicName = obj["topic_name"]?.jsonPrimitive?.contentOrNull,
                questionText = obj["question_text"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                questionTextHi = obj["question_text_hi"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                questionTextEn = obj["question_text_en"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                questionOrigin = obj["question_origin"]?.jsonPrimitive?.contentOrNull,
                originalExamName = obj["original_exam_name"]?.jsonPrimitive?.contentOrNull,
                originalExamYear = obj["original_exam_year"]?.jsonPrimitive?.intOrNull,
                options = opts,
                correctOptionId = obj["correct_option_id"]?.jsonPrimitive?.contentOrNull,
                explanationText = obj["explanation_text"]?.jsonPrimitive?.contentOrNull,
                explanationTextHi = obj["explanation_text_hi"]?.jsonPrimitive?.contentOrNull,
                explanationTextEn = obj["explanation_text_en"]?.jsonPrimitive?.contentOrNull,
                wrongCount = obj["wrong_count"]?.jsonPrimitive?.intOrNull ?: 0,
                practiceCount = obj["practice_count"]?.jsonPrimitive?.intOrNull ?: 0,
            )
        }
    }

    suspend fun recordRevisionAnswer(
        questionId: String,
        selectedOptionId: String,
    ): RevisionAnswerFeedback {
        val el = client.rpc(
            "record_student_revision_answer",
            buildJsonObject {
                put("p_question_id", questionId)
                put("p_selected_option_id", selectedOptionId)
            },
        )
        val obj = el.jsonObject
        return RevisionAnswerFeedback(
            correctOptionId = obj["correct_option_id"]?.jsonPrimitive?.contentOrNull,
            isCorrect = obj["is_correct"]?.jsonPrimitive?.booleanOrNull == true,
            explanationText = obj["explanation_text"]?.jsonPrimitive?.contentOrNull,
            explanationTextHi = obj["explanation_text_hi"]?.jsonPrimitive?.contentOrNull,
            explanationTextEn = obj["explanation_text_en"]?.jsonPrimitive?.contentOrNull,
        )
    }

    suspend fun loadNotifications(): List<NotificationItem> {
        val raw = client.rpc("get_student_announcements").toString()
        return client.decodeList(raw)
    }

    suspend fun markNotificationRead(announcementId: String) {
        client.rpc(
            "mark_announcement_read",
            buildJsonObject {
                put("p_announcement_id", announcementId)
            },
        )
    }

    suspend fun loadProfile(): ProfileDto {
        val session = client.currentSession() ?: throw IllegalStateException("Please login again.")
        val raw = client.restGet("profiles?select=id,full_name,mobile_number&id=eq.${session.userId}")
        return client.decodeList<ProfileDto>(raw).firstOrNull()
            ?: ProfileDto(
                id = session.userId,
                fullName = session.fullName,
                mobileNumber = session.mobileNumber,
            )
    }

    suspend fun updateProfile(fullName: String, mobileNumber: String) {
        val session = client.currentSession() ?: throw IllegalStateException("Please login again.")
        val body = buildJsonObject {
            put("full_name", fullName.trim())
            put("mobile_number", mobileNumber.trim())
        }.toString()
        client.restPatch("profiles?id=eq.${session.userId}", body)
        runCatching {
            client.updateUser(fullName = fullName.trim(), mobileNumber = mobileNumber.trim())
        }
        prefs.updateUserProfileMeta(fullName.trim(), mobileNumber.trim())
    }

    suspend fun updatePassword(newPassword: String) {
        client.updateUser(password = newPassword)
    }
}
