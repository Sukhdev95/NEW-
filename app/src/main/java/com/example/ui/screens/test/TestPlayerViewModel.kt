package com.example.ui.screens.test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.TestQuestionItem
import com.example.data.prefs.AppPreferences
import com.example.data.repository.CatalogRepository
import com.example.data.repository.TestRepository
import com.example.util.TestAttemptTiming
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class TestPlayerUiState(
    val isAttemptReady: Boolean = false,
    val attemptError: String? = null,
    val isLoadingQuestions: Boolean = true,
    val questionsError: String? = null,
    val questions: List<TestQuestionItem> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, String> = emptyMap(),
    val markedForReview: Set<String> = emptySet(),
    val bookmarkedIds: Set<String> = emptySet(),
    val remainingSeconds: Int = 0,
    val showFiveMinuteWarning: Boolean = false,
    val isSubmitting: Boolean = false,
    val submissionError: String? = null,
    val finalizedAttemptId: String? = null,
    val exitedDirectly: Boolean = false,
    val isQuestionHindi: Boolean = true,
    val fontScale: Float = 1.0f,
)

class TestPlayerViewModel(
    private val testId: String,
    private val durationMinutes: Int,
    private val testRepository: TestRepository,
    private val catalogRepository: CatalogRepository,
    private val prefs: AppPreferences,
) : ViewModel() {

    private val safeDurationMinutes = durationMinutes.coerceAtLeast(1)

    private val _uiState = MutableStateFlow(
        TestPlayerUiState(remainingSeconds = safeDurationMinutes * 60)
    )
    val uiState: StateFlow<TestPlayerUiState> = _uiState.asStateFlow()

    private val fontScales = listOf(0.9f, 1.0f, 1.15f, 1.3f)
    private var currentAttemptId: String? = null
    private var currentIdempotencyKey: String? = null
    private var startedAtMillis: Long? = null
    private var timerJob: Job? = null
    private var fiveMinWarningShown = false
    private val dirtyQuestionIds = mutableSetOf<String>()
    private val saveChannel = Channel<String>(Channel.UNLIMITED)

    init {
        viewModelScope.launch {
            val savedScale = prefs.questionFontScaleFlow.first()
            _uiState.update { it.copy(fontScale = savedScale) }
        }
        viewModelScope.launch {
            for (qId in saveChannel) {
                val attemptId = currentAttemptId ?: continue
                runCatching {
                    val state = _uiState.value
                    testRepository.saveAttemptAnswer(
                        attemptId = attemptId,
                        questionId = qId,
                        selectedOptionId = state.selectedAnswers[qId],
                        isMarkedForReview = state.markedForReview.contains(qId),
                    )
                    dirtyQuestionIds.remove(qId)
                }
            }
        }
        initialize()
    }

    fun initialize() {
        loadQuestions()
        startFreshAttempt()
    }

    private fun startFreshAttempt() {
        viewModelScope.launch {
            _uiState.update { it.copy(attemptError = null) }
            runCatching {
                val session = prefs.getSession()
                    ?: throw IllegalStateException("Please login first.")
                val key = UUID.randomUUID().toString()
                currentIdempotencyKey = key
                prefs.setSubmissionIdempotencyKey(session.userId, testId, key)
                val started = testRepository.startFreshAttempt(testId, key)
                currentAttemptId = started.attemptId
                currentIdempotencyKey = started.idempotencyKey
                startedAtMillis = System.currentTimeMillis()
                fiveMinWarningShown = false
                _uiState.update {
                    it.copy(
                        isAttemptReady = true,
                        attemptError = null,
                        remainingSeconds = safeDurationMinutes * 60,
                    )
                }
                maybeStartCountdown()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAttemptReady = false,
                        attemptError = mapAttemptStartError(err),
                    )
                }
            }
        }
    }

    private fun loadQuestions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingQuestions = true, questionsError = null) }
            runCatching {
                val qs = testRepository.loadTestQuestions(testId)
                val savedIds = runCatching {
                    catalogRepository.getBookmarkedQuestionIds(qs.map { it.id })
                }.getOrDefault(emptySet())
                qs to savedIds
            }.onSuccess { (qs, savedIds) ->
                _uiState.update {
                    it.copy(
                        isLoadingQuestions = false,
                        questions = qs,
                        bookmarkedIds = savedIds,
                    )
                }
                maybeStartCountdown()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingQuestions = false,
                        questionsError = err.message ?: "Questions could not be loaded.",
                    )
                }
            }
        }
    }

    private fun maybeStartCountdown() {
        val state = _uiState.value
        if (!state.isAttemptReady || state.isLoadingQuestions || state.questions.isEmpty()) return
        if (timerJob?.isActive == true) return
        startedAtMillis = System.currentTimeMillis()
        startCountdown()
    }

    private fun mapAttemptStartError(err: Throwable): String {
        val raw = err.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            lower.contains("please login") || lower.contains("jwt") || lower.contains("permission denied") ->
                "आपका लॉगिन सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
            lower.contains("not approved and verified") ->
                "इस टेस्ट के कुछ प्रश्न अभी अनुमोदन (Verification) प्रक्रिया में हैं, इसलिए अभी यह टेस्ट शुरू नहीं हो सकता।"
            lower.contains("no active questions") ->
                "इस टेस्ट में अभी कोई सक्रिय प्रश्न उपलब्ध नहीं है।"
            lower.contains("not available") ->
                "यह टेस्ट अभी उपलब्ध नहीं है।"
            raw.isNotBlank() ->
                "टेस्ट शुरू नहीं हो सका: $raw"
            else ->
                "टेस्ट शुरू नहीं हो सका। कृपया Internet Connection जाँचकर पुनः प्रयास करें।"
        }
    }

    private fun startCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value
                if (current.isSubmitting || current.finalizedAttemptId != null) break
                if (current.remainingSeconds > 0) {
                    val next = current.remainingSeconds - 1
                    val warn = next == 300 && !fiveMinWarningShown
                    if (warn) fiveMinWarningShown = true
                    _uiState.update {
                        it.copy(
                            remainingSeconds = next,
                            showFiveMinuteWarning = if (warn) true else it.showFiveMinuteWarning,
                        )
                    }
                } else {
                    submitTest()
                    break
                }
            }
        }
    }

    fun dismissFiveMinuteWarning() = _uiState.update { it.copy(showFiveMinuteWarning = false) }
    fun clearSubmissionError() = _uiState.update { it.copy(submissionError = null) }

    fun toggleQuestionLanguage() {
        _uiState.update { it.copy(isQuestionHindi = !it.isQuestionHindi) }
    }

    fun cycleFontScale() {
        val current = _uiState.value.fontScale
        val idx = fontScales.indexOfFirst { kotlin.math.abs(it - current) < 0.02f }
        val next = fontScales[(idx + 1) % fontScales.size]
        _uiState.update { it.copy(fontScale = next) }
        viewModelScope.launch { prefs.setQuestionFontScale(next) }
    }

    fun goToQuestion(index: Int) {
        val size = _uiState.value.questions.size
        if (index in 0 until size) {
            _uiState.update { it.copy(currentIndex = index) }
        }
    }

    fun nextQuestion() = goToQuestion(_uiState.value.currentIndex + 1)
    fun previousQuestion() = goToQuestion(_uiState.value.currentIndex - 1)

    fun selectOption(questionId: String, optionId: String) {
        if (_uiState.value.isSubmitting) return
        _uiState.update { state ->
            state.copy(selectedAnswers = state.selectedAnswers + (questionId to optionId))
        }
        dirtyQuestionIds.add(questionId)
        saveChannel.trySend(questionId)
    }

    fun clearResponse(questionId: String) {
        if (_uiState.value.isSubmitting) return
        _uiState.update { state ->
            state.copy(selectedAnswers = state.selectedAnswers - questionId)
        }
        dirtyQuestionIds.add(questionId)
        saveChannel.trySend(questionId)
    }

    fun toggleMarkForReview(questionId: String) {
        if (_uiState.value.isSubmitting) return
        _uiState.update { state ->
            val updated = if (state.markedForReview.contains(questionId)) {
                state.markedForReview - questionId
            } else {
                state.markedForReview + questionId
            }
            state.copy(markedForReview = updated)
        }
        dirtyQuestionIds.add(questionId)
        saveChannel.trySend(questionId)
    }

    fun toggleBookmark(questionId: String) {
        val currentlySaved = _uiState.value.bookmarkedIds.contains(questionId)
        viewModelScope.launch {
            runCatching {
                catalogRepository.toggleBookmark(questionId, currentlySaved)
            }.onSuccess { isSaved ->
                _uiState.update { state ->
                    val updated = if (isSaved) state.bookmarkedIds + questionId else state.bookmarkedIds - questionId
                    state.copy(bookmarkedIds = updated)
                }
            }
        }
    }

    fun flushPendingSaves() {
        dirtyQuestionIds.toList().forEach { saveChannel.trySend(it) }
    }

    fun cancelAndExit() {
        timerJob?.cancel()
        val attemptId = currentAttemptId
        viewModelScope.launch {
            if (attemptId != null) {
                runCatching { testRepository.cancelAttempt(attemptId) }
            }
            prefs.getSession()?.let { s ->
                prefs.clearSubmissionIdempotencyKey(s.userId, testId)
            }
            _uiState.update { it.copy(exitedDirectly = true) }
        }
    }

    fun submitTest() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val attemptId = currentAttemptId ?: return

        val durationSeconds = safeDurationMinutes * 60
        val wallElapsed = startedAtMillis?.let { ((System.currentTimeMillis() - it) / 1000L).toInt() } ?: 0
        val timeTakenSeconds = TestAttemptTiming.calculateSeconds(
            stopwatchSeconds = wallElapsed,
            wallClockSeconds = wallElapsed,
            countdownSeconds = durationSeconds - state.remainingSeconds,
            durationSeconds = durationSeconds,
        )

        _uiState.update { it.copy(isSubmitting = true, submissionError = null) }
        timerJob?.cancel()

        viewModelScope.launch {
            runCatching {
                testRepository.finalizeAttempt(
                    attemptId = attemptId,
                    testId = testId,
                    questionIds = state.questions.map { it.id },
                    selectedAnswers = state.selectedAnswers,
                    markedForReview = state.markedForReview,
                    timeTakenSeconds = timeTakenSeconds,
                )
            }.onSuccess { finalizedId ->
                prefs.getSession()?.let { s ->
                    prefs.clearSubmissionIdempotencyKey(s.userId, testId)
                }
                _uiState.update { it.copy(isSubmitting = false, finalizedAttemptId = finalizedId) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submissionError = err.message ?: "Submission failed. Please retry.",
                    )
                }
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        saveChannel.close()
        super.onCleared()
    }
}
