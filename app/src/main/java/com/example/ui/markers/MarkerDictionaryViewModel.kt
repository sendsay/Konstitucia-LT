package com.example.ui.markers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.BuiltInMarkerOverride
import com.example.domain.model.CustomMarker
import com.example.domain.repository.ConstitutionRepository
import com.example.ui.components.EffectiveBuiltInMarker
import com.example.ui.components.isTermAlreadyInDictionary
import com.example.ui.components.resolveEffectiveBuiltInMarkers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DictionaryFilter(val labelRu: String) {
    ALL("Все"),
    CUSTOM("Мои"),
    BUILT_IN("Встроенные")
}

sealed interface DictionaryMarkerEntry {
    val entryKey: String
    val termLt: String
    val translationRu: String

    data class Custom(val marker: CustomMarker) : DictionaryMarkerEntry {
        override val entryKey: String = "custom_${marker.id}"
        override val termLt: String = marker.termLt
        override val translationRu: String = marker.translationRu
    }

    data class BuiltIn(
        val key: String,
        override val termLt: String,
        override val translationRu: String,
        val isModified: Boolean
    ) : DictionaryMarkerEntry {
        override val entryKey: String = "builtin_$key"
    }
}

data class MarkerDictionaryUiState(
    val customMarkers: List<CustomMarker> = emptyList(),
    val builtInOverrides: List<BuiltInMarkerOverride> = emptyList(),
    val builtInMarkers: List<EffectiveBuiltInMarker> = resolveEffectiveBuiltInMarkers(),
    val selectedFilter: DictionaryFilter = DictionaryFilter.ALL,
    val searchQuery: String = "",
    val editingEntry: DictionaryMarkerEntry? = null,
    val editValidationError: String? = null,
    val deletingEntry: DictionaryMarkerEntry? = null,
    val showRestoreBuiltInsConfirmation: Boolean = false
) {
    val totalMarkersCount: Int
        get() = customMarkers.size + builtInMarkers.size

    val hasBuiltInChanges: Boolean
        get() = builtInOverrides.isNotEmpty()

    val filteredEntries: List<DictionaryMarkerEntry>
        get() {
            val baseList: List<DictionaryMarkerEntry> = when (selectedFilter) {
                DictionaryFilter.ALL -> customMarkers.map { DictionaryMarkerEntry.Custom(it) } +
                    builtInMarkers.map {
                        DictionaryMarkerEntry.BuiltIn(
                            key = it.key,
                            termLt = it.termLt,
                            translationRu = it.translationRu,
                            isModified = it.isModified
                        )
                    }
                DictionaryFilter.CUSTOM -> customMarkers.map { DictionaryMarkerEntry.Custom(it) }
                DictionaryFilter.BUILT_IN -> builtInMarkers.map {
                    DictionaryMarkerEntry.BuiltIn(
                        key = it.key,
                        termLt = it.termLt,
                        translationRu = it.translationRu,
                        isModified = it.isModified
                    )
                }
            }
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return baseList
            return baseList.filter { entry ->
                entry.termLt.lowercase().contains(q) ||
                    entry.translationRu.lowercase().contains(q) ||
                    (entry is DictionaryMarkerEntry.Custom &&
                        entry.marker.sourceArticleNumber.lowercase().contains(q))
            }
        }
}

class MarkerDictionaryViewModel(
    private val repository: ConstitutionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MarkerDictionaryUiState())
    val uiState: StateFlow<MarkerDictionaryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeCustomMarkers(),
                repository.observeBuiltInMarkerOverrides()
            ) { customMarkers, overrides ->
                customMarkers to overrides
            }.collect { (customMarkers, overrides) ->
                _uiState.update { state ->
                    state.copy(
                        customMarkers = customMarkers,
                        builtInOverrides = overrides,
                        builtInMarkers = resolveEffectiveBuiltInMarkers(overrides)
                    )
                }
            }
        }
    }

    fun selectFilter(filter: DictionaryFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun startEdit(entry: DictionaryMarkerEntry) {
        _uiState.update {
            it.copy(
                editingEntry = entry,
                editValidationError = null
            )
        }
    }

    fun dismissEdit() {
        _uiState.update {
            it.copy(
                editingEntry = null,
                editValidationError = null
            )
        }
    }

    fun saveEdit(newTermLt: String, newTranslationRu: String) {
        val state = _uiState.value
        val current = state.editingEntry ?: return
        val cleanLt = newTermLt.trim().replace(Regex("\\s+"), " ")
        val cleanRu = newTranslationRu.trim().replace(Regex("\\s+"), " ")

        if (cleanLt.isBlank() || cleanRu.isBlank()) {
            _uiState.update {
                it.copy(editValidationError = "Заполните оба поля: литовское слово и перевод")
            }
            return
        }

        val duplicate = isTermAlreadyInDictionary(
            termLt = cleanLt,
            translationRu = cleanRu,
            customMarkers = state.customMarkers,
            excludeMarkerId = (current as? DictionaryMarkerEntry.Custom)?.marker?.id,
            builtInOverrides = state.builtInOverrides,
            excludeBuiltInKey = (current as? DictionaryMarkerEntry.BuiltIn)?.key
        )
        if (duplicate) {
            _uiState.update {
                it.copy(editValidationError = "Такое слово или перевод уже есть в словаре")
            }
            return
        }

        viewModelScope.launch {
            when (current) {
                is DictionaryMarkerEntry.Custom -> {
                    repository.updateCustomMarker(
                        current.marker.copy(
                            termLt = cleanLt,
                            translationRu = cleanRu
                        )
                    )
                }
                is DictionaryMarkerEntry.BuiltIn -> {
                    repository.saveBuiltInMarkerOverride(
                        BuiltInMarkerOverride(
                            builtInKey = current.key,
                            termLt = cleanLt,
                            translationRu = cleanRu,
                            isDeleted = false
                        )
                    )
                }
            }
            _uiState.update {
                it.copy(
                    editingEntry = null,
                    editValidationError = null
                )
            }
        }
    }

    fun requestDelete(entry: DictionaryMarkerEntry) {
        _uiState.update { it.copy(deletingEntry = entry) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(deletingEntry = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deletingEntry ?: return
        viewModelScope.launch {
            when (target) {
                is DictionaryMarkerEntry.Custom -> {
                    repository.deleteCustomMarker(target.marker.id)
                }
                is DictionaryMarkerEntry.BuiltIn -> {
                    repository.deleteBuiltInMarker(
                        builtInKey = target.key,
                        termLt = target.termLt,
                        translationRu = target.translationRu
                    )
                }
            }
            _uiState.update { it.copy(deletingEntry = null) }
        }
    }

    fun requestRestoreBuiltIns() {
        _uiState.update { it.copy(showRestoreBuiltInsConfirmation = true) }
    }

    fun dismissRestoreBuiltIns() {
        _uiState.update { it.copy(showRestoreBuiltInsConfirmation = false) }
    }

    fun confirmRestoreBuiltIns() {
        viewModelScope.launch {
            repository.restoreBuiltInMarkers()
            _uiState.update { it.copy(showRestoreBuiltInsConfirmation = false) }
        }
    }
}
