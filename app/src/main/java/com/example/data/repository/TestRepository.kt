package com.example.data.repository

import com.example.data.model.AttemptReviewItem
import com.example.data.model.QuestionDto
import com.example.data.model.QuestionOptionDto
import com.example.data.model.TestAttemptDto
import com.example.data.model.TestDto
import com.example.data.model.TestQuestionItem
import com.example.data.model.TestQuestionMappingDto
import com.example.data.remote.SupabaseClient
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

data class StartedAttempt(
    val attemptId: String,
    val idempotencyKey: String,
)

data class AttemptResultBundle(
    val attempt: TestAttemptDto,
    val testTitle: String,
    val testType: String,
    val durationMinutes: Int,
    val negativeMarking: Boolean,
    val negativeMarks: Double,
)

class TestRepository(private val client: SupabaseClient) {

    suspend fun startFreshAttempt(testId: String, idempotencyKey: String): StartedAttempt {
        val result = client.rpc(
            "start_fresh_test_attempt",
            buildJsonObject {
                put("p_test_id", testId)
                put("p_idempotency_key", idempotencyKey)
            },
        )
        val firstObj = when (result) {
            is JsonArray -> result.firstOrNull() as? JsonObject
            is JsonObject -> result
            else -> null
        } ?: throw IllegalStateException("Attempt could not be initialized.")

        val attemptId = firstObj["attempt_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (attemptId.isBlank()) {
            throw IllegalStateException("Attempt ID was not returned by server.")
        }
        return StartedAttempt(
            attemptId = attemptId,
            idempotencyKey = firstObj["idempotency_key"]?.jsonPrimitive?.contentOrNull ?: idempotencyKey,
        )
    }

    suspend fun loadTestQuestions(testId: String): List<TestQuestionItem> {
        val mappingRaw = client.restGet(
            "test_questions?select=question_id,marks,negative_marks,sort_order&test_id=eq.$testId&order=sort_order.asc"
        )
        val mappings = client.decodeList<TestQuestionMappingDto>(mappingRaw)
        if (mappings.isEmpty()) return emptyList()

        val qIds = mappings.map { it.questionId }.distinct()
        val questions = mutableListOf<QuestionDto>()
        for (chunk in qIds.chunked(40)) {
            val qRaw = client.restGet(
                "questions?select=id,question_text,question_text_hi,question_text_en," +
                    "question_origin,original_exam_name,original_exam_year,question_image_url," +
                    "marks,negative_marks,sort_order" +
                    "&id=${SupabaseClient.inFilter(chunk)}&is_active=eq.true"
            )
            questions += client.decodeList<QuestionDto>(qRaw)
        }
        if (questions.isEmpty()) return emptyList()

        val loadedIds = questions.map { it.id }.distinct()
        val allOptions = mutableListOf<QuestionOptionDto>()
        for (chunk in loadedIds.chunked(40)) {
            val oRaw = client.restGet(
                "question_options?select=id,question_id,option_text,option_text_hi,option_text_en,sort_order" +
                    "&question_id=${SupabaseClient.inFilter(chunk)}&order=sort_order.asc"
            )
            allOptions += client.decodeList<QuestionOptionDto>(oRaw)
        }
        val optionsByQuestion = allOptions.groupBy { it.questionId.orEmpty() }
        val mappingOrder = mappings.withIndex().associate { (idx, m) -> m.questionId to (m.sortOrder ?: idx) }
        val mappingById = mappings.associateBy { it.questionId }

        return questions.map { q ->
            val mapping = mappingById[q.id]
            val order = mappingOrder[q.id] ?: q.sortOrder ?: 0
            TestQuestionItem(
                id = q.id,
                questionText = q.questionText.orEmpty(),
                questionTextHi = q.questionTextHi.orEmpty(),
                questionTextEn = q.questionTextEn.orEmpty(),
                questionOrigin = q.questionOrigin,
                originalExamName = q.originalExamName,
                originalExamYear = q.originalExamYear,
                questionImageUrl = q.questionImageUrl,
                marks = mapping?.marks ?: q.marks ?: 1.0,
                negativeMarks = mapping?.negativeMarks ?: q.negativeMarks ?: 0.0,
                sortOrder = order,
                options = optionsByQuestion[q.id].orEmpty().sortedBy { it.sortOrder ?: 0 },
            )
        }.sortedBy { it.sortOrder }
    }

    suspend fun saveAttemptAnswer(
        attemptId: String,
        questionId: String,
        selectedOptionId: String?,
        isMarkedForReview: Boolean,
    ) {
        client.rpc(
            "save_test_attempt_answer",
            buildJsonObject {
                put("p_attempt_id", attemptId)
                put("p_question_id", questionId)
                if (selectedOptionId != null) {
                    put("p_selected_option_id", selectedOptionId)
                } else {
                    put("p_selected_option_id", JsonNull)
                }
                put("p_is_marked_for_review", isMarkedForReview)
            },
        )
    }

    suspend fun finalizeAttempt(
        attemptId: String,
        testId: String,
        questionIds: List<String>,
        selectedAnswers: Map<String, String>,
        markedForReview: Set<String>,
        timeTakenSeconds: Int,
    ): String {
        val answersJson = buildJsonArray {
            for (qId in questionIds) {
                addJsonObject {
                    put("question_id", qId)
                    val opt = selectedAnswers[qId]
                    if (opt != null) put("selected_option_id", opt) else put("selected_option_id", JsonNull)
                }
            }
        }

        val finalElement = client.rpc(
            "finalize_test_attempt",
            buildJsonObject {
                put("p_attempt_id", attemptId)
                put("p_test_id", testId)
                put("p_answers", answersJson)
                put("p_time_taken_seconds", timeTakenSeconds)
            },
        )
        val finalizedId = finalElement.jsonPrimitive.contentOrNull ?: attemptId

        runCatching {
            val marksArr = buildJsonArray {
                markedForReview.forEach { add(JsonPrimitive(it)) }
            }
            client.rpc(
                "save_attempt_review_marks",
                buildJsonObject {
                    put("p_attempt_id", finalizedId)
                    put("p_question_ids", marksArr)
                },
            )
        }
        return finalizedId
    }

    suspend fun cancelAttempt(attemptId: String) {
        client.rpc(
            "cancel_test_attempt",
            buildJsonObject {
                put("p_attempt_id", attemptId)
            },
        )
    }

    suspend fun loadAttemptResult(attemptId: String, fallbackTitle: String): AttemptResultBundle {
        val raw = client.restGet(
            "test_attempts?select=id,user_id,test_id,started_at,submitted_at,created_at,status," +
                "total_questions,attempted_questions,correct_answers,wrong_answers," +
                "unanswered_questions,obtained_marks,total_marks,time_taken_seconds&id=eq.$attemptId"
        )
        val attempt = client.decodeList<TestAttemptDto>(raw).firstOrNull()
            ?: throw IllegalStateException("Result not found.")

        var testTitle = fallbackTitle
        var testType = ""
        var durationMinutes = 0
        var negativeMarking = false
        var negativeMarks = 0.0

        val tId = attempt.testId
        if (!tId.isNullOrBlank()) {
            runCatching {
                val tRaw = client.restGet(
                    "tests?select=id,title,title_hi,title_en,test_type,duration_minutes,negative_marking,negative_marks&id=eq.$tId"
                )
                client.decodeList<TestDto>(tRaw).firstOrNull()?.let { test ->
                    testTitle = test.title ?: test.titleHi ?: test.titleEn ?: fallbackTitle
                    testType = test.testType.orEmpty()
                    durationMinutes = test.durationMinutes ?: 0
                    negativeMarking = test.negativeMarking == true
                    negativeMarks = test.negativeMarks ?: 0.0
                }
            }
        }

        return AttemptResultBundle(
            attempt = attempt,
            testTitle = testTitle,
            testType = testType,
            durationMinutes = durationMinutes,
            negativeMarking = negativeMarking,
            negativeMarks = negativeMarks,
        )
    }

    suspend fun loadAttemptReview(attemptId: String): List<AttemptReviewItem> {
        val element = client.rpc(
            "get_attempt_review",
            buildJsonObject {
                put("p_attempt_id", attemptId)
            },
        )
        val arr = element as? JsonArray ?: return emptyList()
        return arr.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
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

            AttemptReviewItem(
                questionId = obj["question_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                questionText = obj["question_text"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                questionTextHi = obj["question_text_hi"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                questionTextEn = obj["question_text_en"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                questionImageUrl = obj["question_image_url"]?.jsonPrimitive?.contentOrNull,
                selectedOptionId = obj["selected_option_id"]?.jsonPrimitive?.contentOrNull,
                correctOptionId = obj["correct_option_id"]?.jsonPrimitive?.contentOrNull,
                isCorrect = obj["is_correct"]?.jsonPrimitive?.booleanOrNull == true,
                isMarkedForReview = obj["is_marked_for_review"]?.jsonPrimitive?.booleanOrNull == true,
                marksAwarded = obj["marks_awarded"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                explanationText = obj["explanation_text"]?.jsonPrimitive?.contentOrNull,
                explanationTextHi = obj["explanation_text_hi"]?.jsonPrimitive?.contentOrNull,
                explanationTextEn = obj["explanation_text_en"]?.jsonPrimitive?.contentOrNull,
                options = opts,
            )
        }
    }
}
