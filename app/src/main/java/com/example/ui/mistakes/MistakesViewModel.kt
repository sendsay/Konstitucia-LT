package com.example.ui.mistakes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.LegalTerm
import com.example.domain.model.QuestionMistake
import com.example.domain.model.TermMistake
import com.example.domain.repository.ConstitutionRepository
import com.example.domain.spacedrepetition.SpacedRepetitionEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MistakeFilter(val labelRu: String) {
    ALL("Все"),
    QUESTIONS("Вопросы"),
    TERMS("Термины")
}

sealed interface DrillItem {
    val streakBeforeAnswer: Int

    data class QuestionDrill(
        val mistake: QuestionMistake
    ) : DrillItem {
        override val streakBeforeAnswer: Int = mistake.consecutiveCorrect
    }

    data class TermDrill(
        val mistake: TermMistake,
        val optionsRu: List<String>,
        val correctIndex: Int
    ) : DrillItem {
        override val streakBeforeAnswer: Int = mistake.consecutiveCorrect
    }
}

data class MistakesUiState(
    val filter: MistakeFilter = MistakeFilter.ALL,
    val questionMistakes: List<QuestionMistake> = emptyList(),
    val termMistakes: List<TermMistake> = emptyList(),
    val activeDrillItem: DrillItem? = null,
    val selectedAnswerIndex: Int? = null,
    val lastAnswerCorrect: Boolean? = null,
    val masteredJustNow: Boolean = false,
    val showTranslationHint: Boolean = false,
    val isLoading: Boolean = true
) {
    val totalMistakesCount: Int get() = questionMistakes.size + termMistakes.size
}

class MistakesViewModel(
    private val repository: ConstitutionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MistakesUiState())
    val uiState: StateFlow<MistakesUiState> = _uiState.asStateFlow()

    private var allTermsCache: List<LegalTerm> = emptyList()

    init {
        viewModelScope.launch {
            allTermsCache = try {
                repository.getAllTerms()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                emptyList()
            }
            combine(
                repository.observeQuestionMistakes(),
                repository.observeTermMistakes()
            ) { qMistakes, tMistakes ->
                qMistakes to tMistakes
            }.catch {
                _uiState.update { it.copy(isLoading = false) }
            }.collect { (qMistakes, tMistakes) ->
                _uiState.update {
                    it.copy(
                        questionMistakes = qMistakes,
                        termMistakes = tMistakes,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun selectFilter(filter: MistakeFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun startDrill(specificQuestionId: String? = null, specificTermId: String? = null) {
        val state = _uiState.value
        val item: DrillItem? = when {
            specificQuestionId != null -> {
                state.questionMistakes.firstOrNull { it.question.id == specificQuestionId }
                    ?.let { DrillItem.QuestionDrill(it) }
            }
            specificTermId != null -> {
                state.termMistakes.firstOrNull { it.term.id == specificTermId }
                    ?.let { buildTermDrill(it) }
            }
            else -> pickNextDrillItem(excludeId = null)
        }
        _uiState.update {
            it.copy(
                activeDrillItem = item,
                selectedAnswerIndex = null,
                lastAnswerCorrect = null,
                masteredJustNow = false,
                showTranslationHint = false
            )
        }
    }

    fun closeDrill() {
        _uiState.update {
            it.copy(
                activeDrillItem = null,
                selectedAnswerIndex = null,
                lastAnswerCorrect = null,
                masteredJustNow = false,
                showTranslationHint = false
            )
        }
    }

    fun toggleTranslationHint() {
        _uiState.update { it.copy(showTranslationHint = !it.showTranslationHint) }
    }

    fun submitDrillAnswer(optionIndex: Int) {
        val state = _uiState.value
        if (state.selectedAnswerIndex != null) return
        val drill = state.activeDrillItem ?: return

        when (drill) {
            is DrillItem.QuestionDrill -> {
                val isCorrect = optionIndex == drill.mistake.question.correctIndex
                val newStreak = if (isCorrect) drill.mistake.consecutiveCorrect + 1 else 0
                val mastered = isCorrect && newStreak >= SpacedRepetitionEngine.MASTERY_STREAK_REQUIRED
                _uiState.update {
                    it.copy(
                        selectedAnswerIndex = optionIndex,
                        lastAnswerCorrect = isCorrect,
                        masteredJustNow = mastered
                    )
                }
                viewModelScope.launch {
                    repository.recordMistakeQuestionResult(drill.mistake.question.id, isCorrect)
                }
            }
            is DrillItem.TermDrill -> {
                val isCorrect = optionIndex == drill.correctIndex
                val newStreak = if (isCorrect) drill.mistake.consecutiveCorrect + 1 else 0
                val mastered = isCorrect && newStreak >= SpacedRepetitionEngine.MASTERY_STREAK_REQUIRED
                _uiState.update {
                    it.copy(
                        selectedAnswerIndex = optionIndex,
                        lastAnswerCorrect = isCorrect,
                        masteredJustNow = mastered
                    )
                }
                viewModelScope.launch {
                    repository.recordMistakeTermResult(drill.mistake.term.id, isCorrect)
                }
            }
        }
    }

    fun advanceDrill() {
        val currentId = when (val item = _uiState.value.activeDrillItem) {
            is DrillItem.QuestionDrill -> item.mistake.question.id
            is DrillItem.TermDrill -> item.mistake.term.id
            null -> null
        }
        val next = pickNextDrillItem(excludeId = currentId) ?: pickNextDrillItem(excludeId = null)
        _uiState.update {
            it.copy(
                activeDrillItem = next,
                selectedAnswerIndex = null,
                lastAnswerCorrect = null,
                masteredJustNow = false,
                showTranslationHint = false
            )
        }
    }

    private fun pickNextDrillItem(excludeId: String?): DrillItem? {
        val state = _uiState.value
        val candidates = buildList {
            if (state.filter == MistakeFilter.ALL || state.filter == MistakeFilter.QUESTIONS) {
                state.questionMistakes
                    .filter { it.question.id != excludeId }
                    .forEach { add(DrillItem.QuestionDrill(it)) }
            }
            if (state.filter == MistakeFilter.ALL || state.filter == MistakeFilter.TERMS) {
                state.termMistakes
                    .filter { it.term.id != excludeId }
                    .forEach { add(buildTermDrill(it)) }
            }
        }
        return candidates.shuffled().firstOrNull()
    }

    private fun buildTermDrill(mistake: TermMistake): DrillItem.TermDrill {
        val sameCategory = allTermsCache
            .filter { it.id != mistake.term.id && it.category == mistake.term.category }
            .shuffled()
        val fallback = allTermsCache
            .filter { it.id != mistake.term.id }
            .shuffled()
        val distractors = (sameCategory + fallback)
            .distinctBy { it.id }
            .take(2)
            .map { it.translationRu }

        val options = (distractors + mistake.term.translationRu).shuffled()
        val correctIndex = options.indexOf(mistake.term.translationRu).coerceAtLeast(0)
        return DrillItem.TermDrill(
            mistake = mistake,
            optionsRu = options,
            correctIndex = correctIndex
        )
    }
}
