package com.example.data.repository

import com.example.data.model.AttemptHistoryItem
import com.example.data.model.QuestionDto
import com.example.data.model.QuestionOptionDto
import com.example.data.model.SavedQuestionItem
import com.example.data.model.SubjectCatalogItem
import com.example.data.model.SubjectDto
import com.example.data.model.TestAttemptDto
import com.example.data.model.TestDto
import com.example.data.model.TestListItem
import com.example.data.model.TopicCatalogItem
import com.example.data.model.TopicDto
import com.example.data.remote.SupabaseClient
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class SavedQuestionRowDto(
    @kotlinx.serialization.SerialName("question_id")
    val questionId: String = "",
    @kotlinx.serialization.SerialName("created_at")
    val createdAt: String? = null,
)

@Serializable
private data class QuestionAnswerRowDto(
    @kotlinx.serialization.SerialName("question_id")
    val questionId: String = "",
    @kotlinx.serialization.SerialName("correct_option_id")
    val correctOptionId: String? = null,
)

@Serializable
private data class QuestionExplanationRowDto(
    @kotlinx.serialization.SerialName("question_id")
    val questionId: String = "",
    @kotlinx.serialization.SerialName("explanation_text")
    val explanationText: String? = null,
    @kotlinx.serialization.SerialName("explanation_text_hi")
    val explanationTextHi: String? = null,
    @kotlinx.serialization.SerialName("explanation_text_en")
    val explanationTextEn: String? = null,
)

class CatalogRepository(private val client: SupabaseClient) {

    suspend fun loadSubjects(): List<SubjectCatalogItem> {
        val raw = client.restGet(
            "subjects?select=id,name,name_hi,name_en,description,sort_order,is_active&is_active=eq.true&order=sort_order.asc"
        )
        val rows = client.decodeList<SubjectDto>(raw)
        val grouped = linkedMapOf<String, MutableList<SubjectDto>>()
        for (row in rows) {
            val resolvedName = row.name.ifBlank { row.nameHi ?: row.nameEn ?: "" }.trim()
            if (resolvedName.isEmpty()) continue
            val key = resolvedName.lowercase().replace(Regex("\\s+"), " ")
            grouped.getOrPut(key) { mutableListOf() }.add(row)
        }
        return grouped.values.map { list ->
            val first = list.first()
            val resolvedName = first.name.ifBlank { first.nameHi ?: first.nameEn ?: "" }.trim()
            val desc = list.firstNotNullOfOrNull { it.description?.trim()?.takeIf { d -> d.isNotEmpty() } }.orEmpty()
            SubjectCatalogItem(
                name = resolvedName,
                description = desc,
                subjectIds = list.map { it.id },
                sortOrder = list.minOf { it.sortOrder ?: 0 },
            )
        }.sortedWith(compareBy<SubjectCatalogItem> { it.sortOrder }.thenBy { it.name })
    }

    suspend fun loadTopics(subjectIds: List<String>): List<TopicCatalogItem> {
        if (subjectIds.isEmpty()) return emptyList()
        val raw = client.restGet(
            "topics?select=id,subject_id,name,name_hi,name_en,description,sort_order,is_active&is_active=eq.true&subject_id=${SupabaseClient.inFilter(subjectIds)}&order=sort_order.asc"
        )
        val rows = client.decodeList<TopicDto>(raw)
        val grouped = linkedMapOf<String, MutableList<TopicDto>>()
        for (row in rows) {
            val resolvedName = row.name.ifBlank { row.nameHi ?: row.nameEn ?: "" }.trim()
            if (resolvedName.isEmpty()) continue
            val key = resolvedName.lowercase().replace(Regex("\\s+"), " ")
            grouped.getOrPut(key) { mutableListOf() }.add(row)
        }
        return grouped.values.map { list ->
            val first = list.first()
            val resolvedName = first.name.ifBlank { first.nameHi ?: first.nameEn ?: "" }.trim()
            val desc = list.firstNotNullOfOrNull { it.description?.trim()?.takeIf { d -> d.isNotEmpty() } }.orEmpty()
            TopicCatalogItem(
                name = resolvedName,
                description = desc,
                topicIds = list.map { it.id },
                sortOrder = list.minOf { it.sortOrder ?: 0 },
            )
        }.sortedWith(compareBy<TopicCatalogItem> { it.sortOrder }.thenBy { it.name })
    }

    suspend fun loadTopicTests(
        subjectIds: List<String>,
        topicIds: List<String>,
    ): List<TestListItem> {
        if (subjectIds.isEmpty() || topicIds.isEmpty()) return emptyList()

        // Query tests directly linked by topic_id / subject_id on tests table
        val directRaw = client.restGet(
            "tests?select=id,title,title_hi,title_en,description,subject_id,topic_id,duration_minutes,total_questions," +
                "total_marks,negative_marking,negative_marks,test_type,original_exam_name,original_exam_year,exam_shift,created_at" +
                "&topic_id=${SupabaseClient.inFilter(topicIds)}&is_published=eq.true&order=created_at.asc"
        )
        val subjectSet = subjectIds.toSet()
        val directTests = client.decodeList<TestDto>(directRaw)
            .filter { it.subjectId == null || subjectSet.contains(it.subjectId) }

        val tests = if (directTests.isNotEmpty()) {
            directTests
        } else {
            // Fallback: discover tests via questions -> test_questions mapping
            val qRaw = client.restGet(
                "questions?select=id,subject_id,topic_id" +
                    "&subject_id=${SupabaseClient.inFilter(subjectIds)}" +
                    "&topic_id=${SupabaseClient.inFilter(topicIds)}" +
                    "&is_active=eq.true"
            )
            val qIds = client.decodeList<QuestionDto>(qRaw).map { it.id }.distinct()
            if (qIds.isEmpty()) return emptyList()

            val tqTestIds = mutableSetOf<String>()
            for (chunk in qIds.chunked(40)) {
                val tqRaw = client.restGet(
                    "test_questions?select=test_id,question_id&question_id=${SupabaseClient.inFilter(chunk)}"
                )
                client.decodeList<com.example.data.model.TestQuestionMappingDto>(tqRaw)
                    .mapNotNull { it.testId }
                    .forEach { tqTestIds.add(it) }
            }
            if (tqTestIds.isEmpty()) return emptyList()

            val fallbackRaw = client.restGet(
                "tests?select=id,title,title_hi,title_en,description,subject_id,topic_id,duration_minutes,total_questions," +
                    "total_marks,negative_marking,negative_marks,test_type,original_exam_name,original_exam_year,exam_shift,created_at" +
                    "&id=${SupabaseClient.inFilter(tqTestIds)}&is_published=eq.true&order=created_at.asc"
            )
            client.decodeList<TestDto>(fallbackRaw)
        }

        if (tests.isEmpty()) return emptyList()
        val attemptedMap = loadSubmittedTestMap()

        // Best-effort PYQ label enrichment via test_questions -> questions
        val labelsByTestId = mutableMapOf<String, List<String>>()
        runCatching {
            val testIds = tests.map { it.id }
            val mappings = mutableListOf<com.example.data.model.TestQuestionMappingDto>()
            for (chunk in testIds.chunked(40)) {
                val mRaw = client.restGet(
                    "test_questions?select=test_id,question_id&test_id=${SupabaseClient.inFilter(chunk)}"
                )
                mappings += client.decodeList<com.example.data.model.TestQuestionMappingDto>(mRaw)
            }
            val qIds = mappings.map { it.questionId }.distinct()
            if (qIds.isNotEmpty()) {
                val questionMap = mutableMapOf<String, QuestionDto>()
                for (chunk in qIds.chunked(40)) {
                    val qRaw = client.restGet(
                        "questions?select=id,question_origin,original_exam_name,original_exam_year" +
                            "&id=${SupabaseClient.inFilter(chunk)}&is_active=eq.true"
                    )
                    client.decodeList<QuestionDto>(qRaw).forEach { questionMap[it.id] = it }
                }
                val byTest = mappings.groupBy { it.testId.orEmpty() }
                for ((tId, rows) in byTest) {
                    labelsByTestId[tId] = rows.mapNotNull { m ->
                        val q = questionMap[m.questionId] ?: return@mapNotNull null
                        if (q.questionOrigin != "pyq") return@mapNotNull null
                        val name = q.originalExamName?.trim().orEmpty()
                        if (name.isEmpty()) null else if (q.originalExamYear != null) "$name ${q.originalExamYear}" else name
                    }.distinct().sorted()
                }
            }
        }

        return tests.map { test ->
            test.toListItem(
                attempt = attemptedMap[test.id],
                originalExamLabels = labelsByTestId[test.id].orEmpty(),
            )
        }
    }

    suspend fun loadPublishedTests(testType: String? = null): List<TestListItem> {
        val filter = if (testType != null) "&test_type=eq.$testType" else ""
        val raw = client.restGet(
            "tests?select=id,title,title_hi,title_en,description,subject_id,topic_id,duration_minutes,total_questions," +
                "total_marks,negative_marking,negative_marks,test_type,original_exam_name,original_exam_year,exam_shift,created_at" +
                "&is_published=eq.true$filter&order=created_at.desc"
        )
        val tests = client.decodeList<TestDto>(raw)
        val attemptedMap = loadSubmittedTestMap()
        return tests.map { test ->
            test.toListItem(attempt = attemptedMap[test.id])
        }
    }

    suspend fun loadMyResults(): List<AttemptHistoryItem> {
        val session = client.currentSession() ?: return emptyList()
        val attemptsRaw = client.restGet(
            "test_attempts?select=id,test_id,started_at,submitted_at,created_at,status," +
                "total_questions,attempted_questions,correct_answers,wrong_answers," +
                "unanswered_questions,obtained_marks,total_marks,time_taken_seconds" +
                "&user_id=eq.${session.userId}&status=eq.submitted&order=submitted_at.desc"
        )
        val attempts = client.decodeList<TestAttemptDto>(attemptsRaw)
        val testIds = attempts.mapNotNull { it.testId }.distinct()
        val testMap = mutableMapOf<String, TestDto>()
        if (testIds.isNotEmpty()) {
            runCatching {
                val testsRaw = client.restGet(
                    "tests?select=id,title,title_hi,title_en,test_type,negative_marking&id=${SupabaseClient.inFilter(testIds)}"
                )
                client.decodeList<TestDto>(testsRaw).forEach { testMap[it.id] = it }
            }
        }
        return attempts.map { attempt ->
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
    }

    private suspend fun loadSubmittedTestMap(): Map<String, TestAttemptDto> {
        val session = client.currentSession() ?: return emptyMap()
        return runCatching {
            val raw = client.restGet(
                "test_attempts?select=id,test_id,obtained_marks,total_marks,submitted_at,created_at" +
                    "&user_id=eq.${session.userId}&status=eq.submitted&order=created_at.desc"
            )
            val rows = client.decodeList<TestAttemptDto>(raw)
            val map = mutableMapOf<String, TestAttemptDto>()
            for (row in rows) {
                val tId = row.testId ?: continue
                if (!map.containsKey(tId)) map[tId] = row
            }
            map
        }.getOrDefault(emptyMap())
    }

    // Bookmarks
    suspend fun getBookmarkedQuestionIds(filterIds: List<String>? = null): Set<String> {
        val session = client.currentSession() ?: return emptySet()
        if (filterIds == null) {
            val raw = client.restGet(
                "saved_questions?select=question_id&user_id=eq.${session.userId}"
            )
            return client.decodeList<SavedQuestionRowDto>(raw).map { it.questionId }.toSet()
        }
        if (filterIds.isEmpty()) return emptySet()
        val result = mutableSetOf<String>()
        for (chunk in filterIds.distinct().chunked(40)) {
            val raw = client.restGet(
                "saved_questions?select=question_id&user_id=eq.${session.userId}&question_id=${SupabaseClient.inFilter(chunk)}"
            )
            client.decodeList<SavedQuestionRowDto>(raw).forEach { result.add(it.questionId) }
        }
        return result
    }

    suspend fun toggleBookmark(questionId: String, currentlySaved: Boolean): Boolean {
        val session = client.currentSession() ?: throw IllegalStateException("Please login first.")
        return if (currentlySaved) {
            client.restDelete("saved_questions?user_id=eq.${session.userId}&question_id=eq.$questionId")
            false
        } else {
            val body = buildJsonObject {
                put("user_id", session.userId)
                put("question_id", questionId)
            }.toString()
            client.restPost(
                table = "saved_questions",
                bodyJson = body,
                prefer = "resolution=ignore-duplicates,return=minimal",
                onConflict = "user_id,question_id",
            )
            true
        }
    }

    suspend fun getSavedQuestions(): List<SavedQuestionItem> {
        val session = client.currentSession() ?: throw IllegalStateException("Please login first.")
        val savedRaw = client.restGet(
            "saved_questions?select=question_id,created_at&user_id=eq.${session.userId}&order=created_at.desc"
        )
        val savedRows = client.decodeList<SavedQuestionRowDto>(savedRaw)
        if (savedRows.isEmpty()) return emptyList()

        val qIds = savedRows.map { it.questionId }
        val qRaw = client.restGet(
            "questions?select=id,question_text,question_text_hi,question_text_en,marks,subject_id,topic_id," +
                "question_origin,original_exam_name,original_exam_year," +
                "question_options(id,option_text,option_text_hi,option_text_en,sort_order)" +
                "&id=${SupabaseClient.inFilter(qIds)}&is_active=eq.true"
        )
        val questions = client.decodeList<QuestionDto>(qRaw)
        val subjectIds = questions.mapNotNull { it.subjectId }.distinct()
        val topicIds = questions.mapNotNull { it.topicId }.distinct()

        val subjectNames = mutableMapOf<String, String>()
        if (subjectIds.isNotEmpty()) {
            runCatching {
                val sRaw = client.restGet("subjects?select=id,name&id=${SupabaseClient.inFilter(subjectIds)}")
                client.decodeList<SubjectDto>(sRaw).forEach { subjectNames[it.id] = it.name }
            }
        }
        val topicNames = mutableMapOf<String, String>()
        if (topicIds.isNotEmpty()) {
            runCatching {
                val tRaw = client.restGet("topics?select=id,name&id=${SupabaseClient.inFilter(topicIds)}")
                client.decodeList<TopicDto>(tRaw).forEach { topicNames[it.id] = it.name }
            }
        }

        val answerMap = mutableMapOf<String, String>()
        runCatching {
            val aRaw = client.restGet("question_answers?select=question_id,correct_option_id&question_id=${SupabaseClient.inFilter(qIds)}")
            client.decodeList<QuestionAnswerRowDto>(aRaw).forEach { row ->
                if (!row.correctOptionId.isNullOrBlank()) answerMap[row.questionId] = row.correctOptionId
            }
        }

        val explanationMap = mutableMapOf<String, QuestionExplanationRowDto>()
        runCatching {
            val eRaw = client.restGet("question_explanations?select=question_id,explanation_text,explanation_text_hi,explanation_text_en&question_id=${SupabaseClient.inFilter(qIds)}")
            client.decodeList<QuestionExplanationRowDto>(eRaw).forEach { explanationMap[it.questionId] = it }
        }

        val questionMap = questions.associateBy { it.id }
        return savedRows.mapNotNull { saved ->
            val q = questionMap[saved.questionId] ?: return@mapNotNull null
            val expl = explanationMap[q.id]
            SavedQuestionItem(
                questionId = q.id,
                questionText = q.questionText.orEmpty(),
                questionTextHi = q.questionTextHi.orEmpty(),
                questionTextEn = q.questionTextEn.orEmpty(),
                subjectId = q.subjectId,
                subjectName = q.subjectId?.let { subjectNames[it] }.orEmpty(),
                topicId = q.topicId,
                topicName = q.topicId?.let { topicNames[it] }.orEmpty(),
                questionOrigin = q.questionOrigin,
                originalExamName = q.originalExamName,
                originalExamYear = q.originalExamYear,
                savedAt = saved.createdAt,
                options = q.questionOptions.sortedBy { it.sortOrder ?: 0 },
                correctOptionId = answerMap[q.id],
                explanationText = expl?.explanationText,
                explanationTextHi = expl?.explanationTextHi,
                explanationTextEn = expl?.explanationTextEn,
            )
        }
    }

    private fun TestDto.toListItem(
        attempt: TestAttemptDto? = null,
        originalExamLabels: List<String> = emptyList(),
    ): TestListItem {
        return TestListItem(
            id = id,
            title = title ?: titleHi ?: titleEn ?: "Mock Test",
            titleHi = titleHi.orEmpty(),
            titleEn = titleEn.orEmpty(),
            description = description.orEmpty().trim(),
            subjectId = subjectId,
            topicId = topicId,
            durationMinutes = durationMinutes ?: 0,
            totalQuestions = totalQuestions ?: 0,
            totalMarks = totalMarks ?: 0.0,
            negativeMarking = negativeMarking == true,
            negativeMarks = negativeMarks ?: 0.0,
            testType = testType ?: "unclassified",
            originalExamName = originalExamName,
            originalExamYear = originalExamYear,
            examShift = examShift,
            createdAt = createdAt,
            isAttempted = attempt != null,
            latestAttemptId = attempt?.id,
            latestObtainedMarks = attempt?.obtainedMarks,
            latestTotalMarks = attempt?.totalMarks,
            originalExamLabels = originalExamLabels,
        )
    }
}
