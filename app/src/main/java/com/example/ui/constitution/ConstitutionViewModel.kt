package com.example.ui.constitution

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.BuiltInMarkerOverride
import com.example.domain.model.ConstitutionArticle
import com.example.domain.model.ConstitutionDocument
import com.example.domain.model.ConstitutionReadingMode
import com.example.domain.model.ConstitutionReadingPosition
import com.example.domain.model.ConstitutionSection
import com.example.domain.model.CustomMarker
import com.example.domain.model.LegalTerm
import com.example.domain.model.TermCategory
import com.example.domain.repository.ConstitutionRepository
import com.example.ui.components.MarkerPairFinder
import com.example.ui.components.isTermAlreadyInDictionary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DraftMarkerSelection(
    val article: ConstitutionArticle,
    val isSourceLithuanian: Boolean,
    val currentRange: IntRange,
    val selectedPhrase: String,
    val wordCount: Int,
    val isExistingMarker: Boolean
)

data class PendingMarkerSelection(
    val article: ConstitutionArticle,
    val isSourceLithuanian: Boolean,
    val sourceRange: IntRange,
    val selectedPhrase: String,
    val suggestedTranslation: String,
    val candidateMatches: List<String>,
    val validationError: String? = null
)

data class ConstitutionUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val document: ConstitutionDocument? = null,
    val readingMode: ConstitutionReadingMode = ConstitutionReadingMode.PARALLEL,
    val selectedSectionId: String? = null,
    val searchQuery: String = "",
    val displayedSections: List<ConstitutionSection> = emptyList(),
    val markerTermsLt: List<String> = emptyList(),
    val customMarkers: List<CustomMarker> = emptyList(),
    val builtInOverrides: List<BuiltInMarkerOverride> = emptyList(),
    val isMarkerSelectionMode: Boolean = false,
    val draftSelection: DraftMarkerSelection? = null,
    val pendingSelection: PendingMarkerSelection? = null,
    val markerFeedbackMessage: String? = null,
    val totalArticlesCount: Int = 0,
    val filteredArticlesCount: Int = 0,
    val savedScrollIndex: Int = 0,
    val savedScrollOffset: Int = 0,
    val scrollToTopSignal: Int = 0
)

class ConstitutionViewModel(
    private val repository: ConstitutionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConstitutionUiState())
    val uiState: StateFlow<ConstitutionUiState> = _uiState.asStateFlow()

    private var datasetTerms: List<LegalTerm> = emptyList()

    init {
        loadDocument()
        observeMarkerDictionary()
    }

    private fun observeMarkerDictionary() {
        viewModelScope.launch {
            combine(
                repository.observeCustomMarkers(),
                repository.observeBuiltInMarkerOverrides()
            ) { markers, overrides ->
                markers to overrides
            }.collect { (markers, overrides) ->
                _uiState.update { state ->
                    val updatedDraft = state.draftSelection?.let { draft ->
                        draft.copy(
                            isExistingMarker = isDraftAlreadyInDictionary(
                                phrase = draft.selectedPhrase,
                                isSourceLithuanian = draft.isSourceLithuanian,
                                customMarkers = markers,
                                builtInOverrides = overrides
                            )
                        )
                    }
                    state.copy(
                        customMarkers = markers,
                        builtInOverrides = overrides,
                        draftSelection = updatedDraft
                    )
                }
            }
        }
    }

    fun loadDocument() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val doc = repository.getConstitutionDocument()
                val allTerms = runCatching { repository.getAllTerms() }
                    .getOrDefault(emptyList())
                val savedPosition = runCatching { repository.observeConstitutionReadingPosition().first() }
                    .getOrDefault(ConstitutionReadingPosition())
                Triple(doc, allTerms, savedPosition)
            }.onSuccess { (doc, allTerms, savedPosition) ->
                datasetTerms = allTerms
                val markerTerms = allTerms
                    .filter { it.category == TermCategory.MARKERS }
                    .map { it.termLt }
                _uiState.update { state ->
                    val validSectionId = savedPosition.selectedSectionId
                        ?.takeIf { id -> doc.sections.any { it.id == id } }
                    val restoreIndex = if (validSectionId == savedPosition.selectedSectionId) {
                        savedPosition.firstVisibleItemIndex.coerceAtLeast(0)
                    } else {
                        0
                    }
                    val restoreOffset = if (validSectionId == savedPosition.selectedSectionId) {
                        savedPosition.firstVisibleItemScrollOffset.coerceAtLeast(0)
                    } else {
                        0
                    }
                    val filtered = filterSections(
                        document = doc,
                        selectedSectionId = validSectionId,
                        query = state.searchQuery
                    )
                    state.copy(
                        isLoading = false,
                        errorMessage = null,
                        document = doc,
                        readingMode = savedPosition.readingMode,
                        selectedSectionId = validSectionId,
                        displayedSections = filtered,
                        markerTermsLt = markerTerms,
                        totalArticlesCount = doc.sections.sumOf { it.articles.size },
                        filteredArticlesCount = filtered.sumOf { it.articles.size },
                        savedScrollIndex = restoreIndex,
                        savedScrollOffset = restoreOffset
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage ?: "Не удалось загрузить текст Конституции"
                    )
                }
            }
        }
    }

    fun selectReadingMode(mode: ConstitutionReadingMode) {
        val current = _uiState.value
        _uiState.update {
            it.copy(
                readingMode = mode,
                draftSelection = null,
                pendingSelection = null
            )
        }
        persistReadingPosition(
            readingMode = mode,
            selectedSectionId = current.selectedSectionId,
            scrollIndex = current.savedScrollIndex,
            scrollOffset = current.savedScrollOffset
        )
    }

    fun updateScrollPosition(index: Int, offset: Int) {
        val state = _uiState.value
        if (state.isLoading || state.searchQuery.isNotBlank()) return
        val safeIndex = index.coerceAtLeast(0)
        val safeOffset = offset.coerceAtLeast(0)
        if (safeIndex == state.savedScrollIndex && safeOffset == state.savedScrollOffset) return
        _uiState.update {
            it.copy(
                savedScrollIndex = safeIndex,
                savedScrollOffset = safeOffset
            )
        }
        persistReadingPosition(
            readingMode = state.readingMode,
            selectedSectionId = state.selectedSectionId,
            scrollIndex = safeIndex,
            scrollOffset = safeOffset
        )
    }

    private fun persistReadingPosition(
        readingMode: ConstitutionReadingMode,
        selectedSectionId: String?,
        scrollIndex: Int,
        scrollOffset: Int
    ) {
        viewModelScope.launch {
            repository.saveConstitutionReadingPosition(
                ConstitutionReadingPosition(
                    readingMode = readingMode,
                    selectedSectionId = selectedSectionId,
                    firstVisibleItemIndex = scrollIndex.coerceAtLeast(0),
                    firstVisibleItemScrollOffset = scrollOffset.coerceAtLeast(0)
                )
            )
        }
    }

    fun setMarkerSelectionMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isMarkerSelectionMode = enabled,
                draftSelection = if (enabled) it.draftSelection else null,
                pendingSelection = if (enabled) it.pendingSelection else null
            )
        }
    }

    fun toggleMarkerSelectionMode() {
        val next = !_uiState.value.isMarkerSelectionMode
        setMarkerSelectionMode(next)
    }

    fun onArticleWordTap(
        article: ConstitutionArticle,
        isSourceLithuanian: Boolean,
        charOffset: Int
    ) {
        val state = _uiState.value
        val sourceText = if (isSourceLithuanian) article.textLt else article.textRu
        val token = MarkerPairFinder.findWordTokenAtOffset(sourceText, charOffset) ?: return
        val existingDraft = state.draftSelection

        if (existingDraft != null &&
            existingDraft.article.id == article.id &&
            existingDraft.isSourceLithuanian == isSourceLithuanian
        ) {
            if (existingDraft.wordCount == 1 && token.range == existingDraft.currentRange) {
                _uiState.update { it.copy(draftSelection = null) }
                return
            }

            if (existingDraft.wordCount > 1 &&
                token.range.first >= existingDraft.currentRange.first &&
                token.range.last <= existingDraft.currentRange.last
            ) {
                val singleDraft = buildDraftSelection(
                    article = article,
                    isSourceLithuanian = isSourceLithuanian,
                    sourceText = sourceText,
                    range = token.range,
                    customMarkers = state.customMarkers,
                    builtInOverrides = state.builtInOverrides
                )
                _uiState.update { it.copy(draftSelection = singleDraft) }
                return
            }

            val combinedRange = MarkerPairFinder.combineRangeWithToken(
                text = sourceText,
                currentRange = existingDraft.currentRange,
                tappedRange = token.range,
                maxWords = 8
            )
            if (combinedRange != null) {
                val combinedDraft = buildDraftSelection(
                    article = article,
                    isSourceLithuanian = isSourceLithuanian,
                    sourceText = sourceText,
                    range = combinedRange,
                    customMarkers = state.customMarkers,
                    builtInOverrides = state.builtInOverrides
                )
                _uiState.update { it.copy(draftSelection = combinedDraft) }
                return
            }
        }

        val initialDraft = buildDraftSelection(
            article = article,
            isSourceLithuanian = isSourceLithuanian,
            sourceText = sourceText,
            range = token.range,
            customMarkers = state.customMarkers,
            builtInOverrides = state.builtInOverrides
        )
        _uiState.update { it.copy(draftSelection = initialDraft) }
    }

    fun expandDraftSelection(expandLeft: Boolean) {
        val state = _uiState.value
        val draft = state.draftSelection ?: return
        val sourceText = if (draft.isSourceLithuanian) draft.article.textLt else draft.article.textRu
        val expandedRange = MarkerPairFinder.expandSelectionRange(
            text = sourceText,
            currentRange = draft.currentRange,
            expandLeft = expandLeft,
            maxWords = 8
        ) ?: return

        val updatedDraft = buildDraftSelection(
            article = draft.article,
            isSourceLithuanian = draft.isSourceLithuanian,
            sourceText = sourceText,
            range = expandedRange,
            customMarkers = state.customMarkers,
            builtInOverrides = state.builtInOverrides
        )
        _uiState.update { it.copy(draftSelection = updatedDraft) }
    }

    fun clearDraftSelection() {
        _uiState.update { it.copy(draftSelection = null) }
    }

    fun openConfirmationForDraft() {
        val state = _uiState.value
        val draft = state.draftSelection ?: return
        if (draft.isExistingMarker) {
            _uiState.update {
                it.copy(
                    markerFeedbackMessage = if (draft.wordCount == 1) {
                        "«${draft.selectedPhrase}» уже есть в словаре — выберите ещё слово, чтобы объединить во фразу"
                    } else {
                        "Фраза «${draft.selectedPhrase}» уже есть в словаре маркеров"
                    }
                )
            }
            return
        }

        val sourceText = if (draft.isSourceLithuanian) draft.article.textLt else draft.article.textRu
        val targetText = if (draft.isSourceLithuanian) draft.article.textRu else draft.article.textLt
        val match = MarkerPairFinder.findOppositeLanguageMatches(
            sourceText = sourceText,
            sourceRange = draft.currentRange,
            targetText = targetText,
            isSourceLithuanian = draft.isSourceLithuanian,
            document = state.document,
            datasetTerms = datasetTerms
        )

        _uiState.update {
            it.copy(
                pendingSelection = PendingMarkerSelection(
                    article = draft.article,
                    isSourceLithuanian = draft.isSourceLithuanian,
                    sourceRange = draft.currentRange,
                    selectedPhrase = draft.selectedPhrase,
                    suggestedTranslation = match.bestMatch,
                    candidateMatches = match.candidates
                )
            )
        }
    }

    fun expandPendingSelection(expandLeft: Boolean) {
        val state = _uiState.value
        val current = state.pendingSelection ?: return
        val sourceText = if (current.isSourceLithuanian) current.article.textLt else current.article.textRu
        val targetText = if (current.isSourceLithuanian) current.article.textRu else current.article.textLt

        val expandedRange = MarkerPairFinder.expandSelectionRange(
            text = sourceText,
            currentRange = current.sourceRange,
            expandLeft = expandLeft,
            maxWords = 8
        ) ?: return

        val newPhrase = sourceText.substring(expandedRange.first, expandedRange.last + 1).trim()
        val isPhraseDuplicate = isDraftAlreadyInDictionary(
            phrase = newPhrase,
            isSourceLithuanian = current.isSourceLithuanian,
            customMarkers = state.customMarkers,
            builtInOverrides = state.builtInOverrides
        )
        val match = MarkerPairFinder.findOppositeLanguageMatches(
            sourceText = sourceText,
            sourceRange = expandedRange,
            targetText = targetText,
            isSourceLithuanian = current.isSourceLithuanian,
            document = state.document,
            datasetTerms = datasetTerms
        )

        val updatedDraft = buildDraftSelection(
            article = current.article,
            isSourceLithuanian = current.isSourceLithuanian,
            sourceText = sourceText,
            range = expandedRange,
            customMarkers = state.customMarkers,
            builtInOverrides = state.builtInOverrides
        )

        _uiState.update {
            it.copy(
                draftSelection = updatedDraft,
                pendingSelection = current.copy(
                    sourceRange = expandedRange,
                    selectedPhrase = newPhrase,
                    suggestedTranslation = match.bestMatch,
                    candidateMatches = match.candidates,
                    validationError = if (isPhraseDuplicate) {
                        "Фраза «$newPhrase» уже есть в словаре маркеров"
                    } else {
                        null
                    }
                )
            )
        }
    }

    fun confirmAddCustomMarker(editedOppositeText: String) {
        val state = _uiState.value
        val pending = state.pendingSelection ?: return
        val sourceClean = pending.selectedPhrase.trim().replace(Regex("\\s+"), " ")
        val oppositeClean = editedOppositeText.trim().replace(Regex("\\s+"), " ")

        if (sourceClean.isBlank() || oppositeClean.isBlank()) {
            _uiState.update {
                it.copy(
                    pendingSelection = pending.copy(
                        validationError = if (pending.isSourceLithuanian) {
                            "Укажите перевод на русском языке"
                        } else {
                            "Укажите соответствие на литовском языке"
                        }
                    )
                )
            }
            return
        }

        val termLt = if (pending.isSourceLithuanian) sourceClean else oppositeClean
        val translationRu = if (pending.isSourceLithuanian) oppositeClean else sourceClean

        if (isTermAlreadyInDictionary(termLt, translationRu, state.customMarkers, builtInOverrides = state.builtInOverrides)) {
            _uiState.update {
                it.copy(
                    pendingSelection = pending.copy(
                        validationError = "Такой маркер или перевод уже есть в словаре"
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            repository.addCustomMarker(
                termLt = termLt,
                translationRu = translationRu,
                sourceArticleNumber = pending.article.number
            )
            _uiState.update {
                it.copy(
                    draftSelection = null,
                    pendingSelection = null,
                    markerFeedbackMessage = "Маркер «$termLt» добавлен в словарь"
                )
            }
        }
    }

    fun dismissPendingSelection() {
        _uiState.update { it.copy(pendingSelection = null) }
    }

    fun clearMarkerFeedback() {
        _uiState.update { it.copy(markerFeedbackMessage = null) }
    }

    private fun buildDraftSelection(
        article: ConstitutionArticle,
        isSourceLithuanian: Boolean,
        sourceText: String,
        range: IntRange,
        customMarkers: List<CustomMarker>,
        builtInOverrides: List<BuiltInMarkerOverride>
    ): DraftMarkerSelection {
        val phrase = sourceText.substring(
            range.first.coerceIn(0, sourceText.length),
            (range.last + 1).coerceIn(0, sourceText.length)
        ).trim()
        val wordCount = MarkerPairFinder.countWordsInRange(sourceText, range).coerceAtLeast(1)
        val isDuplicate = isDraftAlreadyInDictionary(phrase, isSourceLithuanian, customMarkers, builtInOverrides)
        return DraftMarkerSelection(
            article = article,
            isSourceLithuanian = isSourceLithuanian,
            currentRange = range,
            selectedPhrase = phrase,
            wordCount = wordCount,
            isExistingMarker = isDuplicate
        )
    }

    private fun isDraftAlreadyInDictionary(
        phrase: String,
        isSourceLithuanian: Boolean,
        customMarkers: List<CustomMarker>,
        builtInOverrides: List<BuiltInMarkerOverride>
    ): Boolean {
        val clean = phrase.trim().replace(Regex("\\s+"), " ")
        if (clean.isBlank()) return false
        return if (isSourceLithuanian) {
            isTermAlreadyInDictionary(clean, "", customMarkers, builtInOverrides = builtInOverrides)
        } else {
            isTermAlreadyInDictionary("", clean, customMarkers, builtInOverrides = builtInOverrides)
        }
    }

    fun selectSection(sectionId: String?) {
        val current = _uiState.value
        if (current.selectedSectionId == sectionId) return
        _uiState.update { state ->
            val doc = state.document ?: return@update state.copy(
                selectedSectionId = sectionId,
                savedScrollIndex = 0,
                savedScrollOffset = 0,
                scrollToTopSignal = state.scrollToTopSignal + 1
            )
            val filtered = filterSections(
                document = doc,
                selectedSectionId = sectionId,
                query = state.searchQuery
            )
            state.copy(
                selectedSectionId = sectionId,
                displayedSections = filtered,
                filteredArticlesCount = filtered.sumOf { it.articles.size },
                savedScrollIndex = 0,
                savedScrollOffset = 0,
                scrollToTopSignal = state.scrollToTopSignal + 1
            )
        }
        persistReadingPosition(
            readingMode = current.readingMode,
            selectedSectionId = sectionId,
            scrollIndex = 0,
            scrollOffset = 0
        )
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            val doc = state.document ?: return@update state.copy(searchQuery = query)
            val filtered = filterSections(
                document = doc,
                selectedSectionId = state.selectedSectionId,
                query = query
            )
            state.copy(
                searchQuery = query,
                displayedSections = filtered,
                filteredArticlesCount = filtered.sumOf { it.articles.size }
            )
        }
    }

    fun clearFilters() {
        val current = _uiState.value
        _uiState.update { state ->
            val doc = state.document ?: return@update state.copy(
                selectedSectionId = null,
                searchQuery = "",
                savedScrollIndex = 0,
                savedScrollOffset = 0,
                scrollToTopSignal = state.scrollToTopSignal + 1
            )
            state.copy(
                selectedSectionId = null,
                searchQuery = "",
                displayedSections = doc.sections,
                filteredArticlesCount = doc.sections.sumOf { it.articles.size },
                savedScrollIndex = 0,
                savedScrollOffset = 0,
                scrollToTopSignal = state.scrollToTopSignal + 1
            )
        }
        persistReadingPosition(
            readingMode = current.readingMode,
            selectedSectionId = null,
            scrollIndex = 0,
            scrollOffset = 0
        )
    }

    private fun filterSections(
        document: ConstitutionDocument,
        selectedSectionId: String?,
        query: String
    ): List<ConstitutionSection> {
        val trimmedQuery = query.trim().lowercase()
        val sectionScoped = if (selectedSectionId == null) {
            document.sections
        } else {
            document.sections.filter { it.id == selectedSectionId }
        }

        if (trimmedQuery.isEmpty()) {
            return sectionScoped
        }

        return sectionScoped.mapNotNull { section ->
            val sectionMatches = section.titleLt.lowercase().contains(trimmedQuery) ||
                section.titleRu.lowercase().contains(trimmedQuery) ||
                section.shortTitleRu.lowercase().contains(trimmedQuery)

            val matchingArticles = if (sectionMatches) {
                section.articles
            } else {
                section.articles.filter { article ->
                    article.number.lowercase().contains(trimmedQuery) ||
                        article.textLt.lowercase().contains(trimmedQuery) ||
                        article.textRu.lowercase().contains(trimmedQuery)
                }
            }

            if (matchingArticles.isEmpty()) {
                null
            } else {
                section.copy(articles = matchingArticles)
            }
        }
    }
}
