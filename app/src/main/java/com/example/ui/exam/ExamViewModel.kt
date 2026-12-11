package com.example.ui.exam

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ExamQuestion
import com.example.domain.repository.ConstitutionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExamReviewItem(
    val question: ExamQuestion,
    val selectedOptionIndex: Int?,
    val isCorrect: Boolean
)

sealed interface ExamPhase {
    data object Intro : ExamPhase
    data class InProgress(
        val questions: List<ExamQuestion>,
        val currentIndex: Int,
        val selectedAnswers: Map<String, Int>,
        val remainingSeconds: Int,
        val elapsedSeconds: Int,
        val isHintRevealed: Boolean
    ) : ExamPhase {
        val currentQuestion: ExamQuestion get() = questions[currentIndex]
        val currentSelection: Int? get() = selectedAnswers[currentQuestion.id]
        val answeredCount: Int get() = selectedAnswers.size
    }

    data class Finished(
        val score: Int,
        val totalQuestions: Int,
        val passed: Boolean,
        val durationSeconds: Int,
        val reviewItems: List<ExamReviewItem>
    ) : ExamPhase
}

data class ExamUiState(
    val phase: ExamPhase = ExamPhase.Intro,
    val translationHintEnabled: Boolean = true,
    val personalExamDateMillis: Long? = null,
    val totalBankQuestions: Int = 251,
    val isLoading: Boolean = false,
    val showOnlyMistakesInResults: Boolean = false
)

class ExamViewModel(
    private val repository: ConstitutionRepository
) : ViewModel() {

    companion object {
        const val EXAM_QUESTION_COUNT = 20
        const val PASS_THRESHOLD = 14
        const val EXAM_DURATION_SECONDS = 20 * 60
    }

    private val _uiState = MutableStateFlow(ExamUiState())
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                val all = repository.getAllQuestions()
                _uiState.update { it.copy(totalBankQuestions = all.size) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep default count if loading fails
            }
        }
        viewModelScope.launch {
            repository.observeTranslationHintEnabled()
                .catch { /* keep default hint setting */ }
                .collect { enabled ->
                    _uiState.update { it.copy(translationHintEnabled = enabled) }
                }
        }
        viewModelScope.launch {
            repository.observePersonalExamDateMillis()
                .catch { /* ignore date preference errors */ }
                .collect { dateMillis ->
                    _uiState.update { it.copy(personalExamDateMillis = dateMillis) }
                }
        }
    }

    fun setTranslationHintEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                repository.setTranslationHintEnabled(enabled)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }

    fun setPersonalExamDate(epochMillis: Long?) {
        viewModelScope.launch {
            try {
                repository.setPersonalExamDateMillis(epochMillis)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }

    fun startExam() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, showOnlyMistakesInResults = false) }
            val questions = try {
                repository.getExamQuestions(EXAM_QUESTION_COUNT)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                emptyList()
            }
            if (questions.isEmpty()) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    phase = ExamPhase.InProgress(
                        questions = questions,
                        currentIndex = 0,
                        selectedAnswers = emptyMap(),
                        remainingSeconds = EXAM_DURATION_SECONDS,
                        elapsedSeconds = 0,
                        isHintRevealed = false
                    )
                )
            }
            startTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val currentPhase = _uiState.value.phase
                if (currentPhase !is ExamPhase.InProgress) break
                val nextRemaining = currentPhase.remainingSeconds - 1
                val nextElapsed = currentPhase.elapsedSeconds + 1
                if (nextRemaining <= 0) {
                    finishExam(currentPhase.copy(remainingSeconds = 0, elapsedSeconds = nextElapsed))
                    break
                } else {
                    _uiState.update {
                        it.copy(
                            phase = currentPhase.copy(
                                remainingSeconds = nextRemaining,
                                elapsedSeconds = nextElapsed
                            )
                        )
                    }
                }
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val currentPhase = _uiState.value.phase as? ExamPhase.InProgress ?: return
        val updatedAnswers = currentPhase.selectedAnswers.toMutableMap()
        updatedAnswers[currentPhase.currentQuestion.id] = optionIndex
        _uiState.update {
            it.copy(phase = currentPhase.copy(selectedAnswers = updatedAnswers))
        }
    }

    fun toggleHintForCurrent() {
        if (!_uiState.value.translationHintEnabled) return
        val currentPhase = _uiState.value.phase as? ExamPhase.InProgress ?: return
        _uiState.update {
            it.copy(phase = currentPhase.copy(isHintRevealed = !currentPhase.isHintRevealed))
        }
    }

    fun goToQuestion(index: Int) {
        val currentPhase = _uiState.value.phase as? ExamPhase.InProgress ?: return
        if (index !in currentPhase.questions.indices) return
        _uiState.update {
            it.copy(phase = currentPhase.copy(currentIndex = index, isHintRevealed = false))
        }
    }

    fun nextOrFinish() {
        val currentPhase = _uiState.value.phase as? ExamPhase.InProgress ?: return
        if (currentPhase.currentIndex < currentPhase.questions.lastIndex) {
            _uiState.update {
                it.copy(
                    phase = currentPhase.copy(
                        currentIndex = currentPhase.currentIndex + 1,
                        isHintRevealed = false
                    )
                )
            }
        } else {
            finishExam(currentPhase)
        }
    }

    fun previousQuestion() {
        val currentPhase = _uiState.value.phase as? ExamPhase.InProgress ?: return
        if (currentPhase.currentIndex > 0) {
            _uiState.update {
                it.copy(
                    phase = currentPhase.copy(
                        currentIndex = currentPhase.currentIndex - 1,
                        isHintRevealed = false
                    )
                )
            }
        }
    }

    fun finishEarly() {
        val currentPhase = _uiState.value.phase as? ExamPhase.InProgress ?: return
        finishExam(currentPhase)
    }

    private fun finishExam(inProgress: ExamPhase.InProgress) {
        timerJob?.cancel()
        val reviewItems = inProgress.questions.map { question ->
            val selected = inProgress.selectedAnswers[question.id]
            val isCorrect = selected == question.correctIndex
            ExamReviewItem(
                question = question,
                selectedOptionIndex = selected,
                isCorrect = isCorrect
            )
        }
        val score = reviewItems.count { it.isCorrect }
        val total = reviewItems.size
        val passed = score >= PASS_THRESHOLD
        val missedIds = reviewItems.filter { !it.isCorrect }.map { it.question.id }
        val answeredIds = reviewItems.map { it.question.id }

        _uiState.update {
            it.copy(
                phase = ExamPhase.Finished(
                    score = score,
                    totalQuestions = total,
                    passed = passed,
                    durationSeconds = inProgress.elapsedSeconds,
                    reviewItems = reviewItems
                )
            )
        }

        viewModelScope.launch {
            repository.recordExamAttempt(
                score = score,
                totalQuestions = total,
                durationSeconds = inProgress.elapsedSeconds,
                passed = passed,
                answeredQuestionIds = answeredIds,
                missedQuestionIds = missedIds
            )
        }
    }

    fun toggleMistakesFilter(onlyMistakes: Boolean) {
        _uiState.update { it.copy(showOnlyMistakesInResults = onlyMistakes) }
    }

    fun returnToIntro() {
        timerJob?.cancel()
        _uiState.update { it.copy(phase = ExamPhase.Intro, showOnlyMistakesInResults = false) }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
