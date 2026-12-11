package com.example.ui.constitution

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.BuiltInMarkerOverride
import com.example.domain.model.ConstitutionArticle
import com.example.domain.model.ConstitutionReadingMode
import com.example.domain.model.ConstitutionSection
import com.example.domain.model.CustomMarker
import com.example.ui.components.ArticleBadge
import com.example.ui.components.AutoSizeText
import com.example.ui.components.buildBilingualConstitutionText
import com.example.ui.components.buildHighlightedConstitutionText
import com.example.ui.tts.TtsStatus

@Composable
fun ConstitutionScreen(
    viewModel: ConstitutionViewModel,
    ttsStatus: TtsStatus = TtsStatus.READY,
    isSpeaking: Boolean = false,
    onSpeakArticle: (ConstitutionArticle) -> Unit = {},
    onStopSpeak: () -> Unit = {},
    onOpenMarkerDictionary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeSpeakingArticleId by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(isSpeaking) {
        if (!isSpeaking) {
            activeSpeakingArticleId = null
        }
    }

    LaunchedEffect(uiState.markerFeedbackMessage) {
        val message = uiState.markerFeedbackMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short
        )
        viewModel.clearMarkerFeedback()
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopSpeak()
        }
    }

    val pendingSelection = uiState.pendingSelection
    if (pendingSelection != null) {
        MarkerConfirmationDialog(
            pending = pendingSelection,
            onExpandLeft = { viewModel.expandPendingSelection(expandLeft = true) },
            onExpandRight = { viewModel.expandPendingSelection(expandLeft = false) },
            onConfirm = viewModel::confirmAddCustomMarker,
            onDismiss = viewModel::dismissPendingSelection
        )
    }

    when {
        uiState.isLoading -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ConstitutionHeaderPanel(
                    uiState = uiState,
                    onSelectMode = viewModel::selectReadingMode,
                    onSelectSection = viewModel::selectSection,
                    onToggleSelectionMode = viewModel::toggleMarkerSelectionMode,
                    onOpenDictionary = onOpenMarkerDictionary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Загружаем текст Конституции...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        uiState.errorMessage != null -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ConstitutionHeaderPanel(
                    uiState = uiState,
                    onSelectMode = viewModel::selectReadingMode,
                    onSelectSection = viewModel::selectSection,
                    onToggleSelectionMode = viewModel::toggleMarkerSelectionMode,
                    onOpenDictionary = onOpenMarkerDictionary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = uiState.errorMessage ?: "Ошибка загрузки",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = viewModel::loadDocument,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                AutoSizeText("Повторить", minFontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        uiState.displayedSections.isEmpty() -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ConstitutionHeaderPanel(
                    uiState = uiState,
                    onSelectMode = viewModel::selectReadingMode,
                    onSelectSection = viewModel::selectSection,
                    onToggleSelectionMode = viewModel::toggleMarkerSelectionMode,
                    onOpenDictionary = onOpenMarkerDictionary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Ничего не найдено",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedButton(
                                onClick = viewModel::clearFilters,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("reset_constitution_filters_button")
                            ) {
                                AutoSizeText("Показать всю Конституцию", minFontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        else -> {
            val listState = rememberLazyListState(
                initialFirstVisibleItemIndex = uiState.savedScrollIndex,
                initialFirstVisibleItemScrollOffset = uiState.savedScrollOffset
            )
            var lastHandledScrollToTopSignal by remember { mutableIntStateOf(uiState.scrollToTopSignal) }

            LaunchedEffect(uiState.scrollToTopSignal) {
                if (uiState.scrollToTopSignal != lastHandledScrollToTopSignal) {
                    lastHandledScrollToTopSignal = uiState.scrollToTopSignal
                    if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                        listState.scrollToItem(0)
                    }
                }
            }

            LaunchedEffect(listState) {
                snapshotFlow {
                    Triple(
                        listState.firstVisibleItemIndex,
                        listState.firstVisibleItemScrollOffset,
                        listState.isScrollInProgress
                    )
                }
                    .filter { (_, _, inProgress) -> !inProgress }
                    .distinctUntilChanged()
                    .collect { (index, offset, _) ->
                        viewModel.updateScrollPosition(index, offset)
                    }
            }

            DisposableEffect(listState) {
                onDispose {
                    viewModel.updateScrollPosition(
                        index = listState.firstVisibleItemIndex,
                        offset = listState.firstVisibleItemScrollOffset
                    )
                }
            }

            val showEndOverlayPanel by remember {
                derivedStateOf {
                    listState.firstVisibleItemIndex > 0 &&
                        !listState.canScrollForward &&
                        listState.layoutInfo.totalItemsCount > 1
                }
            }

            Box(modifier = modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(visible = uiState.isMarkerSelectionMode) {
                        MarkerSelectionBanner(
                            draftSelection = uiState.draftSelection,
                            customMarkersCount = uiState.customMarkers.size,
                            onExpandLeft = { viewModel.expandDraftSelection(expandLeft = true) },
                            onExpandRight = { viewModel.expandDraftSelection(expandLeft = false) },
                            onClearDraft = viewModel::clearDraftSelection,
                            onConfirmDraft = viewModel::openConfirmationForDraft,
                            onOpenDictionary = onOpenMarkerDictionary,
                            onFinish = { viewModel.setMarkerSelectionMode(false) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "constitution_top_panel") {
                                ConstitutionHeaderPanel(
                                    uiState = uiState,
                                    onSelectMode = viewModel::selectReadingMode,
                                    onSelectSection = viewModel::selectSection,
                                    onToggleSelectionMode = viewModel::toggleMarkerSelectionMode,
                                    onOpenDictionary = onOpenMarkerDictionary
                                )
                            }

                            val doc = uiState.document
                            if (doc != null && uiState.selectedSectionId == null && uiState.readingMode != ConstitutionReadingMode.LITHUANIAN) {
                                item(key = "editorial_note") {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = doc.editorialNoteRu,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            uiState.displayedSections.forEach { section ->
                                item(key = "header_${section.id}") {
                                    SectionHeaderCard(
                                        section = section,
                                        readingMode = uiState.readingMode
                                    )
                                }

                                items(
                                    items = section.articles,
                                    key = { it.id }
                                ) { article ->
                                    val isThisArticleSpeaking = isSpeaking && activeSpeakingArticleId == article.id
                                    val draftForArticle = uiState.draftSelection?.takeIf { it.article.id == article.id }
                                    ConstitutionArticleCard(
                                        article = article,
                                        readingMode = uiState.readingMode,
                                        markerTermsLt = uiState.markerTermsLt,
                                        customMarkers = uiState.customMarkers,
                                        builtInOverrides = uiState.builtInOverrides,
                                        isMarkerSelectionMode = uiState.isMarkerSelectionMode,
                                        activeDraftRange = draftForArticle?.currentRange,
                                        activeDraftIsLithuanian = draftForArticle?.isSourceLithuanian,
                                        onToggleSelectionMode = viewModel::toggleMarkerSelectionMode,
                                        onWordTap = viewModel::onArticleWordTap,
                                        ttsStatus = ttsStatus,
                                        isArticleSpeaking = isThisArticleSpeaking,
                                        onToggleSpeak = {
                                            if (isThisArticleSpeaking) {
                                                activeSpeakingArticleId = null
                                                onStopSpeak()
                                            } else {
                                                activeSpeakingArticleId = article.id
                                                onSpeakArticle(article)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showEndOverlayPanel && !uiState.isMarkerSelectionMode,
                            enter = slideInVertically(
                                initialOffsetY = { -it },
                                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                            exit = slideOutVertically(
                                targetOffsetY = { -it },
                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(durationMillis = 180)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .testTag("constitution_end_overlay_panel")
                        ) {
                            val overlayInteractionSource = remember { MutableInteractionSource() }
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                tonalElevation = 6.dp,
                                shadowElevation = 10.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = overlayInteractionSource,
                                        indication = null,
                                        onClick = {}
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                ) {
                                    ConstitutionHeaderPanel(
                                        uiState = uiState,
                                        onSelectMode = viewModel::selectReadingMode,
                                        onSelectSection = viewModel::selectSection,
                                        onToggleSelectionMode = viewModel::toggleMarkerSelectionMode,
                                        onOpenDictionary = onOpenMarkerDictionary
                                    )
                                }
                            }
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .testTag("marker_feedback_snackbar_host")
                )
            }
        }
    }
}

@Composable
private fun MarkerSelectionBanner(
    draftSelection: DraftMarkerSelection?,
    customMarkersCount: Int,
    onExpandLeft: () -> Unit,
    onExpandRight: () -> Unit,
    onClearDraft: () -> Unit,
    onConfirmDraft: () -> Unit,
    onOpenDictionary: () -> Unit,
    onFinish: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("marker_selection_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (draftSelection == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Нажмите на слово или на несколько слов подряд, чтобы объединить их во фразу-маркер. Уже добавленные маркеры подсвечены.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDictionary,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("banner_open_dictionary_button")
                    ) {
                        AutoSizeText("Словарь ($customMarkersCount)", minFontSize = 10.sp)
                    }
                    Button(
                        onClick = onFinish,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("finish_marker_selection_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoSizeText("Готово", minFontSize = 10.sp)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LanguagePill(if (draftSelection.isSourceLithuanian) "LT" else "RU")
                        Text(
                            text = "«${draftSelection.selectedPhrase}»",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("finish_marker_selection_button")
                    ) {
                        AutoSizeText("Готово", minFontSize = 10.sp)
                    }
                }

                Text(
                    text = if (draftSelection.isExistingMarker) {
                        if (draftSelection.wordCount == 1) {
                            "Уже есть в словаре — нажмите на соседнее слово, чтобы объединить во фразу"
                        } else {
                            "Эта фраза уже есть в словаре маркеров"
                        }
                    } else {
                        "Нажмите на другое слово в статье для объединения во фразу или добавьте в словарь"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (draftSelection.isExistingMarker) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onExpandLeft,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("draft_expand_left_button")
                    ) {
                        AutoSizeText("←", minFontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onExpandRight,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("draft_expand_right_button")
                    ) {
                        AutoSizeText("→", minFontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onClearDraft,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("draft_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Сбросить выделение",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = onConfirmDraft,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("draft_add_marker_button")
                    ) {
                        AutoSizeText(
                            text = if (draftSelection.wordCount > 1) "Фразу в словарь" else "В словарь",
                            minFontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConstitutionHeaderPanel(
    uiState: ConstitutionUiState,
    onSelectMode: (ConstitutionReadingMode) -> Unit,
    onSelectSection: (String?) -> Unit,
    onToggleSelectionMode: () -> Unit,
    onOpenDictionary: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Screen header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (uiState.readingMode) {
                        ConstitutionReadingMode.LITHUANIAN -> uiState.document?.titleLt ?: "Lietuvos Respublikos Konstitucija"
                        ConstitutionReadingMode.RUSSIAN -> uiState.document?.titleRu ?: "Конституция Литвы"
                        ConstitutionReadingMode.PARALLEL -> "Конституция Литвы"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = uiState.document?.subtitleRu ?: "Параллельный текст на двух языках",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!uiState.isLoading && uiState.totalArticlesCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${uiState.filteredArticlesCount}/${uiState.totalArticlesCount}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3 reading modes selector
        ReadingModeSelector(
            selectedMode = uiState.readingMode,
            onSelectMode = onSelectMode
        )

        // Marker editor actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = uiState.isMarkerSelectionMode,
                onClick = onToggleSelectionMode,
                leadingIcon = {
                    Icon(
                        imageVector = if (uiState.isMarkerSelectionMode) Icons.Default.Check else Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    AutoSizeText(
                        text = if (uiState.isMarkerSelectionMode) "Режим выделения" else "Выделить маркер",
                        minFontSize = 10.sp
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("toggle_marker_selection_button")
            )

            OutlinedButton(
                onClick = onOpenDictionary,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("open_marker_dictionary_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CollectionsBookmark,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                AutoSizeText(
                    text = "Словарь (${uiState.customMarkers.size})",
                    minFontSize = 10.sp
                )
            }
        }

        // Chapter filter chips
        val sections = uiState.document?.sections.orEmpty()
        if (sections.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "all_sections") {
                    FilterChip(
                        selected = uiState.selectedSectionId == null,
                        onClick = { onSelectSection(null) },
                        label = {
                            AutoSizeText(
                                text = "Все главы",
                                minFontSize = 10.sp
                            )
                        },
                        modifier = Modifier.testTag("section_chip_all")
                    )
                }
                items(sections, key = { it.id }) { section ->
                    FilterChip(
                        selected = uiState.selectedSectionId == section.id,
                        onClick = { onSelectSection(section.id) },
                        label = {
                            AutoSizeText(
                                text = section.shortTitleRu,
                                minFontSize = 10.sp
                            )
                        },
                        modifier = Modifier.testTag("section_chip_${section.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingModeSelector(
    selectedMode: ConstitutionReadingMode,
    onSelectMode: (ConstitutionReadingMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ConstitutionReadingMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("reading_mode_${mode.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 40.dp)
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AutoSizeText(
                            text = mode.labelRu,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            minFontSize = 9.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderCard(
    section: ConstitutionSection,
    readingMode: ConstitutionReadingMode
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("section_header_${section.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when (readingMode) {
                ConstitutionReadingMode.LITHUANIAN -> {
                    Text(
                        text = section.titleLt,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                ConstitutionReadingMode.RUSSIAN -> {
                    Text(
                        text = section.titleRu,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                ConstitutionReadingMode.PARALLEL -> {
                    Text(
                        text = section.titleLt,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = section.titleRu,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConstitutionArticleCard(
    article: ConstitutionArticle,
    readingMode: ConstitutionReadingMode,
    markerTermsLt: List<String>,
    customMarkers: List<CustomMarker>,
    builtInOverrides: List<BuiltInMarkerOverride>,
    isMarkerSelectionMode: Boolean,
    activeDraftRange: IntRange?,
    activeDraftIsLithuanian: Boolean?,
    onToggleSelectionMode: () -> Unit,
    onWordTap: (ConstitutionArticle, Boolean, Int) -> Unit,
    ttsStatus: TtsStatus,
    isArticleSpeaking: Boolean,
    onToggleSpeak: () -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    val accentColor = MaterialTheme.colorScheme.primary
    val translationColor = accentColor.copy(alpha = 0.82f)
    val lockedBackgroundColor = accentColor.copy(alpha = 0.16f)
    val activeDraftTextColor = MaterialTheme.colorScheme.onTertiaryContainer
    val activeDraftBackgroundColor = MaterialTheme.colorScheme.tertiaryContainer
    val draftLtRange = if (activeDraftIsLithuanian == true) activeDraftRange else null
    val draftRuRange = if (activeDraftIsLithuanian == false) activeDraftRange else null

    val highlightedLt = remember(article.id, article.textLt, accentColor, markerTermsLt, customMarkers, builtInOverrides) {
        buildHighlightedConstitutionText(
            text = article.textLt,
            isLithuanian = true,
            highlightColor = accentColor,
            extraMarkerTermsLt = markerTermsLt,
            customMarkers = customMarkers,
            builtInOverrides = builtInOverrides
        )
    }
    val highlightedRu = remember(article.id, article.textRu, accentColor, customMarkers, builtInOverrides) {
        buildHighlightedConstitutionText(
            text = article.textRu,
            isLithuanian = false,
            highlightColor = accentColor,
            customMarkers = customMarkers,
            builtInOverrides = builtInOverrides
        )
    }
    val selectionLt = remember(
        article.id,
        article.textLt,
        accentColor,
        customMarkers,
        builtInOverrides,
        lockedBackgroundColor,
        draftLtRange,
        activeDraftTextColor,
        activeDraftBackgroundColor
    ) {
        buildHighlightedConstitutionText(
            text = article.textLt,
            isLithuanian = true,
            highlightColor = accentColor,
            customMarkers = customMarkers,
            builtInOverrides = builtInOverrides,
            highlightBackgroundColor = lockedBackgroundColor,
            activeSelectionRange = draftLtRange,
            activeSelectionTextColor = activeDraftTextColor,
            activeSelectionBackgroundColor = activeDraftBackgroundColor
        )
    }
    val selectionRu = remember(
        article.id,
        article.textRu,
        accentColor,
        customMarkers,
        builtInOverrides,
        lockedBackgroundColor,
        draftRuRange,
        activeDraftTextColor,
        activeDraftBackgroundColor
    ) {
        buildHighlightedConstitutionText(
            text = article.textRu,
            isLithuanian = false,
            highlightColor = accentColor,
            customMarkers = customMarkers,
            builtInOverrides = builtInOverrides,
            highlightBackgroundColor = lockedBackgroundColor,
            activeSelectionRange = draftRuRange,
            activeSelectionTextColor = activeDraftTextColor,
            activeSelectionBackgroundColor = activeDraftBackgroundColor
        )
    }
    val bilingualLt = remember(article.id, article.textLt, accentColor, translationColor, customMarkers, builtInOverrides) {
        buildBilingualConstitutionText(
            text = article.textLt,
            isLithuanian = true,
            highlightColor = accentColor,
            translationColor = translationColor,
            customMarkers = customMarkers,
            builtInOverrides = builtInOverrides
        )
    }
    val bilingualRu = remember(article.id, article.textRu, accentColor, translationColor, customMarkers, builtInOverrides) {
        buildBilingualConstitutionText(
            text = article.textRu,
            isLithuanian = false,
            highlightColor = accentColor,
            translationColor = translationColor,
            customMarkers = customMarkers,
            builtInOverrides = builtInOverrides
        )
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isMarkerSelectionMode) 1.5.dp else 1.dp,
            color = if (isMarkerSelectionMode) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("article_card_${article.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card top bar: article badge + marker mode toggle + optional Lithuanian TTS button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArticleBadge(article = article.number)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onToggleSelectionMode,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isMarkerSelectionMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            contentColor = if (isMarkerSelectionMode) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("article_select_marker_${article.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = if (isMarkerSelectionMode) {
                                "Выйти из режима выделения маркеров"
                            } else {
                                "Выделить слово-маркер в статье"
                            }
                        )
                    }

                    if (readingMode != ConstitutionReadingMode.RUSSIAN) {
                        FilledTonalIconButton(
                            onClick = onToggleSpeak,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (isArticleSpeaking) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                },
                                contentColor = if (isArticleSpeaking) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("speak_article_${article.id}")
                        ) {
                            Icon(
                                imageVector = if (isArticleSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isArticleSpeaking) {
                                    "Остановить озвучку статьи"
                                } else if (ttsStatus == TtsStatus.READY) {
                                    "Озвучить статью на литовском"
                                } else {
                                    "Проверить озвучку"
                                }
                            )
                        }
                    }
                }
            }

            when (readingMode) {
                ConstitutionReadingMode.LITHUANIAN -> {
                    SelectableArticleText(
                        text = if (isMarkerSelectionMode) selectionLt else bilingualLt,
                        style = MaterialTheme.typography.bodyMedium,
                        isSelectableMode = isMarkerSelectionMode,
                        selectionKey = "${article.id}_lt_$isMarkerSelectionMode",
                        onTapOffset = { offset -> onWordTap(article, true, offset) }
                    )
                }

                ConstitutionReadingMode.RUSSIAN -> {
                    SelectableArticleText(
                        text = if (isMarkerSelectionMode) selectionRu else bilingualRu,
                        style = MaterialTheme.typography.bodyMedium,
                        isSelectableMode = isMarkerSelectionMode,
                        selectionKey = "${article.id}_ru_$isMarkerSelectionMode",
                        onTapOffset = { offset -> onWordTap(article, false, offset) }
                    )
                }

                ConstitutionReadingMode.PARALLEL -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useSideBySide = maxWidth >= 340.dp && fontScale <= 1.15f
                        if (useSideBySide) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LanguagePill("LT")
                                    SelectableArticleText(
                                        text = if (isMarkerSelectionMode) selectionLt else highlightedLt,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                        isSelectableMode = isMarkerSelectionMode,
                                        selectionKey = "${article.id}_p_lt_$isMarkerSelectionMode",
                                        onTapOffset = { offset -> onWordTap(article, true, offset) }
                                    )
                                }
                                VerticalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                    modifier = Modifier.fillMaxHeight()
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LanguagePill("RU")
                                    SelectableArticleText(
                                        text = if (isMarkerSelectionMode) selectionRu else highlightedRu,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                        isSelectableMode = isMarkerSelectionMode,
                                        selectionKey = "${article.id}_p_ru_$isMarkerSelectionMode",
                                        onTapOffset = { offset -> onWordTap(article, false, offset) }
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LanguagePill("LT")
                                    SelectableArticleText(
                                        text = if (isMarkerSelectionMode) selectionLt else highlightedLt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        isSelectableMode = isMarkerSelectionMode,
                                        selectionKey = "${article.id}_ps_lt_$isMarkerSelectionMode",
                                        onTapOffset = { offset -> onWordTap(article, true, offset) }
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LanguagePill("RU")
                                    SelectableArticleText(
                                        text = if (isMarkerSelectionMode) selectionRu else highlightedRu,
                                        style = MaterialTheme.typography.bodyMedium,
                                        isSelectableMode = isMarkerSelectionMode,
                                        selectionKey = "${article.id}_ps_ru_$isMarkerSelectionMode",
                                        onTapOffset = { offset -> onWordTap(article, false, offset) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!article.noteRu.isNullOrBlank() && readingMode != ConstitutionReadingMode.LITHUANIAN) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = article.noteRu,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableArticleText(
    text: AnnotatedString,
    style: TextStyle,
    isSelectableMode: Boolean,
    selectionKey: String,
    onTapOffset: (Int) -> Unit
) {
    var layoutResult by remember(selectionKey) { mutableStateOf<TextLayoutResult?>(null) }
    val interactionModifier = if (isSelectableMode) {
        Modifier.pointerInput(selectionKey, text) {
            detectTapGestures { offset ->
                layoutResult?.let { result ->
                    onTapOffset(result.getOffsetForPosition(offset))
                }
            }
        }
    } else {
        Modifier
    }

    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.onSurface,
        onTextLayout = { layoutResult = it },
        modifier = interactionModifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarkerConfirmationDialog(
    pending: PendingMarkerSelection,
    onExpandLeft: () -> Unit,
    onExpandRight: () -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editedOpposite by remember(pending.article.id, pending.sourceRange, pending.suggestedTranslation) {
        mutableStateOf(pending.suggestedTranslation)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Добавить маркер (${pending.article.number})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LanguagePill(if (pending.isSourceLithuanian) "LT" else "RU")
                        Text(
                            text = pending.selectedPhrase,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExpandLeft,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("expand_left_button")
                    ) {
                        AutoSizeText("← Слово", minFontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = onExpandRight,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("expand_right_button")
                    ) {
                        AutoSizeText("Слово →", minFontSize = 10.sp)
                    }
                }

                OutlinedTextField(
                    value = editedOpposite,
                    onValueChange = { editedOpposite = it },
                    label = {
                        Text(
                            if (pending.isSourceLithuanian) {
                                "Перевод на русском"
                            } else {
                                "Соответствие на литовском"
                            }
                        )
                    },
                    singleLine = true,
                    trailingIcon = {
                        if (editedOpposite.isNotEmpty()) {
                            FilledTonalIconButton(
                                onClick = { editedOpposite = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Очистить поле"
                                )
                            }
                        }
                    },
                    isError = pending.validationError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marker_translation_input")
                )

                if (pending.validationError != null) {
                    Text(
                        text = pending.validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (pending.candidateMatches.isNotEmpty()) {
                    Text(
                        text = "Варианты из противоположного текста:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pending.candidateMatches.forEach { candidate ->
                            SuggestionChip(
                                onClick = { editedOpposite = candidate },
                                label = { Text(candidate) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(editedOpposite) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_add_marker_button")
            ) {
                AutoSizeText("В словарь", minFontSize = 10.sp)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                AutoSizeText("Отмена", minFontSize = 10.sp)
            }
        },
        modifier = Modifier.testTag("marker_confirmation_dialog")
    )
}

@Composable
private fun LanguagePill(code: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
