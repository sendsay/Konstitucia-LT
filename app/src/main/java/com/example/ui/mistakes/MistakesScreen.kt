package com.example.ui.mistakes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.spacedrepetition.SpacedRepetitionEngine
import com.example.ui.components.ArticleBadge
import com.example.ui.components.AutoSizeText
import com.example.ui.components.StreakDots

@Composable
fun MistakesScreen(
    viewModel: MistakesViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val activeDrill = uiState.activeDrillItem
    if (activeDrill != null) {
        MistakeDrillContent(
            drillItem = activeDrill,
            selectedAnswerIndex = uiState.selectedAnswerIndex,
            lastAnswerCorrect = uiState.lastAnswerCorrect,
            masteredJustNow = uiState.masteredJustNow,
            showTranslationHint = uiState.showTranslationHint,
            hasMoreItems = uiState.totalMistakesCount > 0,
            onToggleHint = viewModel::toggleTranslationHint,
            onSelectAnswer = viewModel::submitDrillAnswer,
            onNext = viewModel::advanceDrill,
            onClose = viewModel::closeDrill,
            modifier = modifier
        )
    } else {
        MistakesOverviewContent(
            uiState = uiState,
            onSelectFilter = viewModel::selectFilter,
            onStartAllDrill = { viewModel.startDrill() },
            onStartQuestionDrill = { qId -> viewModel.startDrill(specificQuestionId = qId) },
            onStartTermDrill = { tId -> viewModel.startDrill(specificTermId = tId) },
            modifier = modifier
        )
    }
}

@Composable
private fun MistakesOverviewContent(
    uiState: MistakesUiState,
    onSelectFilter: (MistakeFilter) -> Unit,
    onStartAllDrill: () -> Unit,
    onStartQuestionDrill: (String) -> Unit,
    onStartTermDrill: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = "Работа над ошибками",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Закрепите 3 верных ответа подряд для закрытия пробела",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MistakeFilter.entries.forEach { filter ->
                val count = when (filter) {
                    MistakeFilter.ALL -> uiState.totalMistakesCount
                    MistakeFilter.QUESTIONS -> uiState.questionMistakes.size
                    MistakeFilter.TERMS -> uiState.termMistakes.size
                }
                FilterChip(
                    selected = uiState.filter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = {
                        AutoSizeText(
                            text = "${filter.labelRu} ($count)",
                            minFontSize = 9.sp
                        )
                    },
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val showQuestions = uiState.filter == MistakeFilter.ALL || uiState.filter == MistakeFilter.QUESTIONS
            val showTerms = uiState.filter == MistakeFilter.ALL || uiState.filter == MistakeFilter.TERMS
            val visibleQuestions = if (showQuestions) uiState.questionMistakes else emptyList()
            val visibleTerms = if (showTerms) uiState.termMistakes else emptyList()

            if (visibleQuestions.isEmpty() && visibleTerms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                text = "Активных ошибок нет",
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Сюда автоматически попадают вопросы, в которых допущена ошибка на экзамене, и термины, отмеченные кнопкой «Повторить».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                Button(
                    onClick = onStartAllDrill,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("start_mistakes_drill_button")
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    AutoSizeText(
                        text = "Отработать ошибки (${visibleQuestions.size + visibleTerms.size})",
                        style = MaterialTheme.typography.titleMedium,
                        minFontSize = 10.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleQuestions, key = { "q_${it.question.id}" }) { mistake ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onStartQuestionDrill(mistake.question.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ArticleBadge(article = mistake.question.article)
                                        Text(
                                            text = "Вопрос",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StreakDots(
                                        currentStreak = mistake.consecutiveCorrect,
                                        targetStreak = SpacedRepetitionEngine.MASTERY_STREAK_REQUIRED
                                    )
                                }
                                Text(
                                    text = mistake.question.questionLt,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = mistake.question.questionRu,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(visibleTerms, key = { "t_${it.term.id}" }) { mistake ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onStartTermDrill(mistake.term.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ArticleBadge(article = mistake.term.article)
                                        Text(
                                            text = mistake.term.category.labelRu,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StreakDots(
                                        currentStreak = mistake.consecutiveCorrect,
                                        targetStreak = SpacedRepetitionEngine.MASTERY_STREAK_REQUIRED
                                    )
                                }
                                Text(
                                    text = mistake.term.termLt,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = mistake.term.contextLt,
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MistakeDrillContent(
    drillItem: DrillItem,
    selectedAnswerIndex: Int?,
    lastAnswerCorrect: Boolean?,
    masteredJustNow: Boolean,
    showTranslationHint: Boolean,
    hasMoreItems: Boolean,
    onToggleHint: () -> Unit,
    onSelectAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val letters = listOf("A", "B", "C")
    val displayedStreak = when (lastAnswerCorrect) {
        true -> (drillItem.streakBeforeAnswer + 1).coerceAtMost(SpacedRepetitionEngine.MASTERY_STREAK_REQUIRED)
        false -> 0
        null -> drillItem.streakBeforeAnswer
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Вернуться к списку ошибок"
                )
            }
            Text(
                text = "Отработка",
                style = MaterialTheme.typography.titleLarge
            )
            StreakDots(
                currentStreak = displayedStreak,
                targetStreak = SpacedRepetitionEngine.MASTERY_STREAK_REQUIRED
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (drillItem) {
                is DrillItem.QuestionDrill -> {
                    val q = drillItem.mistake.question
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArticleBadge(article = q.article)
                                TextButton(onClick = onToggleHint) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    AutoSizeText(
                                        text = if (showTranslationHint) "Скрыть" else "Перевод",
                                        minFontSize = 10.sp
                                    )
                                }
                            }
                            Text(
                                text = q.questionLt,
                                style = MaterialTheme.typography.titleLarge
                            )
                            AnimatedVisibility(visible = showTranslationHint || selectedAnswerIndex != null) {
                                Text(
                                    text = q.questionRu,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    q.optionsLt.forEachIndexed { idx, optLt ->
                        DrillOptionRow(
                            letter = letters.getOrElse(idx) { "${idx + 1}" },
                            text = optLt,
                            subText = if (showTranslationHint || selectedAnswerIndex != null) q.optionsRu.getOrNull(idx) else null,
                            isSelected = selectedAnswerIndex == idx,
                            isCorrectOption = idx == q.correctIndex,
                            isRevealed = selectedAnswerIndex != null,
                            onClick = { onSelectAnswer(idx) }
                        )
                    }

                    if (selectedAnswerIndex != null) {
                        DrillFeedbackCard(
                            isCorrect = lastAnswerCorrect == true,
                            masteredJustNow = masteredJustNow,
                            newStreak = displayedStreak,
                            explanationRu = q.explanationRu
                        )
                    }
                }

                is DrillItem.TermDrill -> {
                    val t = drillItem.mistake.term
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArticleBadge(article = t.article)
                                TextButton(onClick = onToggleHint) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    AutoSizeText(
                                        text = if (showTranslationHint) "Скрыть" else "Контекст",
                                        minFontSize = 10.sp
                                    )
                                }
                            }
                            Text(
                                text = "Выберите перевод термина:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = t.termLt,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "«${t.contextLt}»",
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AnimatedVisibility(visible = showTranslationHint || selectedAnswerIndex != null) {
                                Text(
                                    text = t.contextRu,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    drillItem.optionsRu.forEachIndexed { idx, optRu ->
                        DrillOptionRow(
                            letter = letters.getOrElse(idx) { "${idx + 1}" },
                            text = optRu,
                            subText = null,
                            isSelected = selectedAnswerIndex == idx,
                            isCorrectOption = idx == drillItem.correctIndex,
                            isRevealed = selectedAnswerIndex != null,
                            onClick = { onSelectAnswer(idx) }
                        )
                    }

                    if (selectedAnswerIndex != null) {
                        DrillFeedbackCard(
                            isCorrect = lastAnswerCorrect == true,
                            masteredJustNow = masteredJustNow,
                            newStreak = displayedStreak,
                            explanationRu = t.hintRu
                        )
                    }
                }
            }
        }

        if (selectedAnswerIndex != null) {
            Button(
                onClick = { if (hasMoreItems) onNext() else onClose() },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
            ) {
                AutoSizeText(
                    text = if (hasMoreItems) "Следующее задание" else "Готово",
                    minFontSize = 10.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun DrillOptionRow(
    letter: String,
    text: String,
    subText: String?,
    isSelected: Boolean,
    isCorrectOption: Boolean,
    isRevealed: Boolean,
    onClick: () -> Unit
) {
    val containerColor = when {
        !isRevealed -> MaterialTheme.colorScheme.surface
        isCorrectOption -> MaterialTheme.colorScheme.secondaryContainer
        isSelected -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        !isRevealed -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        isCorrectOption -> MaterialTheme.colorScheme.secondary
        isSelected -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isRevealed && (isCorrectOption || isSelected)) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = !isRevealed, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                )
                if (!subText.isNullOrBlank()) {
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DrillFeedbackCard(
    isCorrect: Boolean,
    masteredJustNow: Boolean,
    newStreak: Int,
    explanationRu: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isCorrect) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isCorrect) Icons.Default.CheckCircle else Icons.Default.Close,
                    contentDescription = null,
                    tint = if (isCorrect) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        masteredJustNow -> "Освоено! 3/3 подряд — убрано из ошибок"
                        isCorrect -> "Верно! Прогресс серии: $newStreak/3"
                        else -> "Неверно — серия сброшена до 0/3"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCorrect) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Text(
                text = explanationRu,
                style = MaterialTheme.typography.bodySmall,
                color = if (isCorrect) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
