package com.example.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.OverallStats
import com.example.domain.repository.ConstitutionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StatsUiState(
    val stats: OverallStats = OverallStats(
        readinessPercent = 0,
        masteredTermsCount = 0,
        totalTermsCount = 128,
        masteredQuestionsCount = 0,
        totalQuestionsCount = 32,
        examsPassedCount = 0,
        totalExamsCount = 0,
        averageScorePercent = 0,
        activeMistakesCount = 0,
        recentAttempts = emptyList()
    ),
    val personalExamDateMillis: Long? = null,
    val isLoading: Boolean = true
)

class StatsViewModel(
    repository: ConstitutionRepository
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = combine(
        repository.observeOverallStats(),
        repository.observePersonalExamDateMillis()
    ) { stats, personalExamDateMillis ->
        StatsUiState(
            stats = stats,
            personalExamDateMillis = personalExamDateMillis,
            isLoading = false
        )
    }
        .catch {
            emit(StatsUiState(isLoading = false))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatsUiState()
        )
}
