package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.UserSettings
import com.example.domain.repository.ConstitutionRepository
import com.example.ui.components.builtInMarkerItems
import com.example.ui.components.resolveEffectiveBuiltInMarkers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudyTimerState(
    val remainingSeconds: Int? = null,
    val totalSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val hasExpired: Boolean = false
) {
    val isActive: Boolean get() = remainingSeconds != null
}

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val studyTimer: StudyTimerState = StudyTimerState(),
    val showResetConfirmation: Boolean = false,
    val progressResetCompleted: Boolean = false,
    val totalMarkersCount: Int = builtInMarkerItems.size,
    val customMarkersCount: Int = 0
)

class SettingsViewModel(
    private val repository: ConstitutionRepository,
    private val tickMillis: Long = 1000L
) : ViewModel() {

    private val showResetDialog = MutableStateFlow(false)
    private val resetCompleted = MutableStateFlow(false)
    private val studyTimerState = MutableStateFlow(StudyTimerState())
    private var latestStudyTimerMinutes: Int = UserSettings.DEFAULT_STUDY_TIMER_MINUTES
    private var studyTimerJob: Job? = null

    private val markerCountsFlow = combine(
        repository.observeCustomMarkers(),
        repository.observeBuiltInMarkerOverrides()
    ) { customMarkers, overrides ->
        val builtInCount = resolveEffectiveBuiltInMarkers(overrides).size
        customMarkers.size to (customMarkers.size + builtInCount)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observeUserSettings(),
        studyTimerState,
        showResetDialog,
        resetCompleted,
        markerCountsFlow
    ) { settings, timerState, showDialog, isResetDone, markerCounts ->
        latestStudyTimerMinutes = settings.studyTimerMinutes
        SettingsUiState(
            settings = settings,
            studyTimer = timerState,
            showResetConfirmation = showDialog,
            progressResetCompleted = isResetDone,
            customMarkersCount = markerCounts.first,
            totalMarkersCount = markerCounts.second
        )
    }.catch {
        emit(SettingsUiState())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun selectColorTheme(themeId: String) {
        viewModelScope.launch {
            repository.setColorThemeId(themeId)
        }
    }

    fun selectFontFamily(fontId: String) {
        viewModelScope.launch {
            repository.setFontFamilyId(fontId)
        }
    }

    fun updateTtsSpeechRate(rate: Float) {
        viewModelScope.launch {
            repository.setTtsSpeechRate(rate)
        }
    }

    fun updateTtsPitch(pitch: Float) {
        viewModelScope.launch {
            repository.setTtsPitch(pitch)
        }
    }

    fun updateTtsSpeakContext(enabled: Boolean) {
        viewModelScope.launch {
            repository.setTtsSpeakContext(enabled)
        }
    }

    fun updateTtsAutoSpeakOnNewCard(enabled: Boolean) {
        viewModelScope.launch {
            repository.setTtsAutoSpeakOnNewCard(enabled)
        }
    }

    fun resetTtsDefaults() {
        viewModelScope.launch {
            repository.setTtsSpeechRate(0.9f)
            repository.setTtsPitch(1.0f)
            repository.setTtsSpeakContext(false)
            repository.setTtsAutoSpeakOnNewCard(false)
        }
    }

    fun updateStudyTimerEnabled(enabled: Boolean) {
        if (!enabled) {
            stopStudyTimer()
        }
        viewModelScope.launch {
            repository.setStudyTimerEnabled(enabled)
        }
    }

    fun updateStudyTimerMinutes(minutes: Int) {
        val normalized = UserSettings.normalizeStudyTimerMinutes(minutes)
        latestStudyTimerMinutes = normalized
        viewModelScope.launch {
            repository.setStudyTimerMinutes(normalized)
        }
    }

    fun startStudyTimer() {
        val minutes = UserSettings.normalizeStudyTimerMinutes(latestStudyTimerMinutes)
        val totalSeconds = minutes * 60
        studyTimerJob?.cancel()
        studyTimerState.value = StudyTimerState(
            remainingSeconds = totalSeconds,
            totalSeconds = totalSeconds,
            isRunning = true,
            isPaused = false,
            hasExpired = false
        )
        launchTimerTicker(totalSeconds)
    }

    fun pauseStudyTimer() {
        val current = studyTimerState.value
        if (!current.isActive || !current.isRunning) return
        studyTimerJob?.cancel()
        studyTimerState.update { it.copy(isRunning = false, isPaused = true) }
    }

    fun resumeStudyTimer() {
        val current = studyTimerState.value
        val remaining = current.remainingSeconds ?: return
        if (remaining <= 0 || current.isRunning) return
        studyTimerState.update { it.copy(isRunning = true, isPaused = false) }
        launchTimerTicker(current.totalSeconds)
    }

    fun stopStudyTimer() {
        studyTimerJob?.cancel()
        studyTimerJob = null
        studyTimerState.value = StudyTimerState()
    }

    fun dismissStudyTimerExpired() {
        studyTimerState.update { it.copy(hasExpired = false) }
    }

    private fun launchTimerTicker(configuredTotalSeconds: Int) {
        studyTimerJob?.cancel()
        studyTimerJob = viewModelScope.launch {
            try {
                while (true) {
                    delay(tickMillis)
                    val current = studyTimerState.value
                    val remaining = current.remainingSeconds ?: break
                    if (!current.isRunning) break
                    val nextRemaining = remaining - 1
                    if (nextRemaining <= 0) {
                        studyTimerState.value = StudyTimerState(
                            remainingSeconds = null,
                            totalSeconds = configuredTotalSeconds,
                            isRunning = false,
                            isPaused = false,
                            hasExpired = true
                        )
                        break
                    } else {
                        studyTimerState.update {
                            it.copy(remainingSeconds = nextRemaining)
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            }
        }
    }

    fun requestResetProgress() {
        resetCompleted.value = false
        showResetDialog.value = true
    }

    fun dismissResetProgress() {
        showResetDialog.value = false
    }

    fun confirmResetProgress() {
        showResetDialog.value = false
        viewModelScope.launch {
            repository.resetAllProgress()
            resetCompleted.value = true
        }
    }

    override fun onCleared() {
        studyTimerJob?.cancel()
        super.onCleared()
    }
}
