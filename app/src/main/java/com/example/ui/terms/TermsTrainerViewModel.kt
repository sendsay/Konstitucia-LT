package com.example.ui.terms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.LegalTerm
import com.example.domain.model.TermCategory
import com.example.domain.model.TermProgress
import com.example.domain.repository.ConstitutionRepository
import com.example.domain.spacedrepetition.SpacedRepetitionEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TermsTrainerUiState(
    val selectedCategory: TermCategory = TermCategory.ALL,
    val allTerms: List<LegalTerm> = emptyList(),
    val sessionQueue: List<LegalTerm> = emptyList(),
    val currentIndex: Int = 0,
    val isCardFlipped: Boolean = false,
    val knownInSession: Int = 0,
    val repeatedInSession: Int = 0,
    val progressMap: Map<String, TermProgress> = emptyMap(),
    val isLoading: Boolean = true
) {
    val currentTerm: LegalTerm? get() = sessionQueue.getOrNull(currentIndex)
    val isSessionComplete: Boolean get() = !isLoading && sessionQueue.isNotEmpty() && currentIndex >= sessionQueue.size
    val totalInCategory: Int
        get() = if (selectedCategory == TermCategory.ALL) allTerms.size
        else allTerms.count { it.category == selectedCategory }
    val masteredInCategory: Int
        get() {
            val filtered = if (selectedCategory == TermCategory.ALL) allTerms
            else allTerms.filter { it.category == selectedCategory }
            return filtered.count { progressMap[it.id]?.isMastered == true }
        }
}

class TermsTrainerViewModel(
    private val repository: ConstitutionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TermsTrainerUiState())
    val uiState: StateFlow<TermsTrainerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val terms = try {
                repository.getAllTerms()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                emptyList()
            }
            _uiState.update { it.copy(allTerms = terms, isLoading = false) }
            buildSessionQueue(TermCategory.ALL)
        }
        viewModelScope.launch {
            repository.observeTermProgress()
                .catch { /* keep current progressMap */ }
                .collect { progress ->
                    _uiState.update { it.copy(progressMap = progress) }
                }
        }
    }

    fun selectCategory(category: TermCategory) {
        buildSessionQueue(category)
    }

    fun restartSession() {
        buildSessionQueue(_uiState.value.selectedCategory)
    }

    private fun buildSessionQueue(category: TermCategory) {
        val state = _uiState.value
        val filtered = if (category == TermCategory.ALL) {
            state.allTerms
        } else {
            state.allTerms.filter { it.category == category }
        }
        val now = System.currentTimeMillis()
        // Prioritize terms needing mistake drill, never seen, or due for review
        val due = filtered.filter { term ->
            val p = state.progressMap[term.id]
            p == null || p.needsMistakeDrill || p.nextReviewAtMillis <= now
        }.shuffled()
        val future = filtered.filter { term ->
            val p = state.progressMap[term.id]
            p != null && !p.needsMistakeDrill && p.nextReviewAtMillis > now
        }.shuffled()

        val queue = if (due.isNotEmpty()) due + future else filtered.shuffled()

        _uiState.update {
            it.copy(
                selectedCategory = category,
                sessionQueue = queue,
                currentIndex = 0,
                isCardFlipped = false,
                knownInSession = 0,
                repeatedInSession = 0
            )
        }
    }

    fun flipCard() {
        _uiState.update { it.copy(isCardFlipped = !it.isCardFlipped) }
    }

    fun markKnown() {
        val state = _uiState.value
        val current = state.currentTerm ?: return
        viewModelScope.launch {
            repository.recordTermReview(current.id, known = true)
        }
        _uiState.update {
            it.copy(
                currentIndex = it.currentIndex + 1,
                isCardFlipped = false,
                knownInSession = it.knownInSession + 1
            )
        }
    }

    fun markRepeat() {
        val state = _uiState.value
        val current = state.currentTerm ?: return
        viewModelScope.launch {
            repository.recordTermReview(current.id, known = false)
        }
        val remainingRequeued = SpacedRepetitionEngine.requeueCurrentTerm(
            queue = state.sessionQueue,
            currentIndex = state.currentIndex,
            stepsAhead = 3
        )
        val completedPrefix = state.sessionQueue.take(state.currentIndex + 1)
        _uiState.update {
            it.copy(
                sessionQueue = completedPrefix + remainingRequeued,
                currentIndex = it.currentIndex + 1,
                isCardFlipped = false,
                repeatedInSession = it.repeatedInSession + 1
            )
        }
    }
}
