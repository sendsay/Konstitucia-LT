package com.example.ui.exam

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.ArticleBadge
import com.example.ui.components.AutoSizeText
import com.example.ui.components.RealExamBadge
import com.example.ui.components.formatDurationMmSs
import kotlin.math.roundToInt

@Composable
fun ExamScreen(
    viewModel: ExamViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val phase = uiState.phase) {
        is ExamPhase.Intro -> {
            ExamIntroContent(
                totalBankQuestions = uiState.totalBankQuestions,
                translationHintEnabled = uiState.translationHintEnabled,
                personalExamDateMillis = uiState.personalExamDateMillis,
                onToggleTranslationHint = viewModel::setTranslationHintEnabled,
                onSetPersonalExamDate = viewModel::setPersonalExamDate,
                onStartExam = viewModel::startExam,
                modifier = modifier
            )
        }

        is ExamPhase.InProgress -> {
            ExamInProgressContent(
                phase = phase,
                translationHintEnabled = uiState.translationHintEnabled,
                onSelectOption = viewModel::selectOption,
                onToggleHint = viewModel::toggleHintForCurrent,
                onPrevious = viewModel::previousQuestion,
                onNextOrFinish = viewModel::nextOrFinish,
                onJumpToQuestion = viewModel::goToQuestion,
                onFinishEarly = viewModel::finishEarly,
                onExitToIntro = viewModel::returnToIntro,
                modifier = modifier
            )
        }

        is ExamPhase.Finished -> {
            ExamResultsContent(
                phase = phase,
                showOnlyMistakes = uiState.showOnlyMistakesInResults,
                onToggleMistakesFilter = viewModel::toggleMistakesFilter,
                onRetakeExam = viewModel::startExam,
                onBackToIntro = viewModel::returnToIntro,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ExamIntroContent(
    totalBankQuestions: Int,
    translationHintEnabled: Boolean,
    personalExamDateMillis: Long?,
    onToggleTranslationHint: (Boolean) -> Unit,
    onSetPersonalExamDate: (Long?) -> Unit,
    onStartExam: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_exam_hero),
                    contentDescription = "Здание Сейма Литовской Республики",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    Color(0xFF0C131F).copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "LR KONSTITUCIJOS EGZAMINAS",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE6AC39)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Симулятор госэкзамена",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Официальные формулировки на литовском языке",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExamRuleCard(
                value = "${ExamViewModel.EXAM_QUESTION_COUNT}",
                label = "вопросов",
                modifier = Modifier.weight(1f)
            )
            ExamRuleCard(
                value = "20:00",
                label = "минут",
                modifier = Modifier.weight(1f)
            )
            ExamRuleCard(
                value = "14 / 20",
                label = "порог 70%",
                modifier = Modifier.weight(1f)
            )
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Подсказка перевода",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (translationHintEnabled) {
                                "Кнопка перевода доступна во время теста"
                            } else {
                                "Боевой режим: только литовский язык"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = translationHintEnabled,
                    onCheckedChange = onToggleTranslationHint,
                    modifier = Modifier.testTag("hint_toggle_switch")
                )
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "В базе $totalBankQuestions актуальных вопроса по всем главам Конституции ЛР. Все ошибочные ответы автоматически попадают во вкладку «Ошибки».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ExamScheduleCard(
            personalExamDateMillis = personalExamDateMillis,
            onSetPersonalExamDate = onSetPersonalExamDate
        )

        Button(
            onClick = onStartExam,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .testTag("start_exam_button")
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            AutoSizeText(
                text = "Начать экзамен",
                style = MaterialTheme.typography.titleMedium,
                minFontSize = 11.sp,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamScheduleCard(
    personalExamDateMillis: Long?,
    onSetPersonalExamDate: (Long?) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var isRulesExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = personalExamDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onSetPersonalExamDate)
                        showDatePicker = false
                    },
                    enabled = datePickerState.selectedDateMillis != null
                ) {
                    AutoSizeText("Сохранить", minFontSize = 10.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    AutoSizeText("Отмена", minFontSize = 10.sp)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val openExternalUrl: (String) -> Unit = { url ->
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) {
            Toast.makeText(
                context,
                "Не удалось открыть браузер. Адрес: $url",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_schedule_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Event,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Моя дата экзамена",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (personalExamDateMillis != null) {
                                formatExamDateRu(personalExamDateMillis)
                            } else {
                                "Отсчёт дней и памятка по записи"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (personalExamDateMillis != null) {
                    val daysUntil = calculateDaysUntilExam(personalExamDateMillis)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (daysUntil in 0..7) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = formatDaysRemainingBadgeRu(daysUntil),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (daysUntil in 0..7) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pick_exam_date_button")
                ) {
                    AutoSizeText(
                        text = if (personalExamDateMillis == null) "Выбрать дату" else "Изменить дату",
                        minFontSize = 10.sp
                    )
                }

                if (personalExamDateMillis != null) {
                    IconButton(
                        onClick = { onSetPersonalExamDate(null) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_exam_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Сбросить дату экзамена",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { isRulesExpanded = !isRulesExpanded }
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("toggle_schedule_info_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Как узнать расписание и записаться",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (isRulesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isRulesExpanded) "Свернуть памятку" else "Раскрыть памятку",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(
                visible = isRulesExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "• Экзамен проводит Национальное агентство образования (NŠA), обычно в 14:00 электронно в базовых школах городов Литвы.\n" +
                            "• Регистрация идёт через портал MIGRIS и закрывается за 15 календарных дней до даты экзамена.\n" +
                            "• Государственная пошлина за экзамен составляет 21 €.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { openExternalUrl("https://www.nsa.smsm.lt") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_nsa_schedule_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AutoSizeText(
                                text = "График NŠA",
                                minFontSize = 9.sp,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }

                        OutlinedButton(
                            onClick = { openExternalUrl("https://www.migracija.lt") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_migris_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AutoSizeText(
                                text = "Запись MIGRIS",
                                minFontSize = 9.sp,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamRuleCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AutoSizeText(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                minFontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            AutoSizeText(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minFontSize = 8.sp
            )
        }
    }
}

@Composable
private fun ExamInProgressContent(
    phase: ExamPhase.InProgress,
    translationHintEnabled: Boolean,
    onSelectOption: (Int) -> Unit,
    onToggleHint: () -> Unit,
    onPrevious: () -> Unit,
    onNextOrFinish: () -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onFinishEarly: () -> Unit,
    onExitToIntro: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }

    BackHandler {
        showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Завершить попытку?") },
            text = { Text("Вы можете сдать ответы прямо сейчас или выйти без сохранения результата.") },
            confirmButton = {
                Button(onClick = {
                    showExitDialog = false
                    onFinishEarly()
                }) {
                    AutoSizeText("Сдать тест", minFontSize = 10.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onExitToIntro()
                }) {
                    AutoSizeText("Выйти", minFontSize = 10.sp)
                }
            }
        )
    }

    val question = phase.currentQuestion
    val optionLetters = listOf("A", "B", "C")
    val isLowTime = phase.remainingSeconds < 120

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Top Status Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AutoSizeText(
                text = "Вопрос ${phase.currentIndex + 1} / ${phase.questions.size}",
                style = MaterialTheme.typography.titleMedium,
                minFontSize = 10.sp,
                modifier = Modifier.weight(1f, fill = false)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isLowTime) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Таймер экзамена",
                        tint = if (isLowTime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatDurationMmSs(phase.remainingSeconds),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isLowTime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            TextButton(
                onClick = { showExitDialog = true },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                AutoSizeText("Сдать", minFontSize = 10.sp)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (phase.answeredCount.toFloat() / phase.questions.size.coerceAtLeast(1)) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )

        Spacer(modifier = Modifier.height(10.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val questionStripState = rememberLazyListState()
            val density = LocalDensity.current
            val itemSizeDp = 34.dp
            val itemSpacingDp = 6.dp
            val viewportWidthPx = with(density) { maxWidth.roundToPx() }
            val itemWidthPx = with(density) { itemSizeDp.roundToPx() }
            val spacingPx = with(density) { itemSpacingDp.roundToPx() }

            LaunchedEffect(phase.currentIndex, phase.questions.size, viewportWidthPx) {
                val total = phase.questions.size
                if (total <= 0 || viewportWidthPx <= 0) return@LaunchedEffect
                val stepPx = (itemWidthPx + spacingPx).coerceAtLeast(1)
                val totalContentWidthPx = total * itemWidthPx + (total - 1).coerceAtLeast(0) * spacingPx
                val maxScrollPx = (totalContentWidthPx - viewportWidthPx).coerceAtLeast(0)
                if (maxScrollPx == 0) {
                    questionStripState.animateScrollToItem(0, 0)
                    return@LaunchedEffect
                }
                val itemCenterPx = phase.currentIndex * stepPx + itemWidthPx / 2
                val desiredScrollPx = itemCenterPx - viewportWidthPx / 2
                when {
                    desiredScrollPx <= 0 -> {
                        questionStripState.animateScrollToItem(0, 0)
                    }
                    desiredScrollPx >= maxScrollPx -> {
                        questionStripState.animateScrollToItem(total - 1, 0)
                    }
                    else -> {
                        val rawIndex = (desiredScrollPx / stepPx).coerceIn(0, total - 1)
                        val rawOffset = desiredScrollPx - rawIndex * stepPx
                        if (rawOffset > itemWidthPx && rawIndex < total - 1) {
                            questionStripState.animateScrollToItem(rawIndex + 1, 0)
                        } else {
                            questionStripState.animateScrollToItem(rawIndex, rawOffset.coerceAtLeast(0))
                        }
                    }
                }
            }

            LazyRow(
                state = questionStripState,
                horizontalArrangement = Arrangement.spacedBy(itemSpacingDp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(phase.questions) { index, q ->
                    val isCurrent = index == phase.currentIndex
                    val isAnswered = phase.selectedAnswers.containsKey(q.id)
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (isCurrent) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .size(itemSizeDp)
                            .clip(CircleShape)
                            .clickable { onJumpToQuestion(index) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.onPrimary
                                    isAnswered -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (question.isRealExam) {
                                RealExamBadge(modifier = Modifier.testTag("real_exam_badge"))
                            }
                            Text(
                                text = question.chapter,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (translationHintEnabled) {
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = onToggleHint,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_hint_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = "Показать перевод",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                AutoSizeText(
                                    text = if (phase.isHintRevealed) "Скрыть" else "Перевод",
                                    minFontSize = 10.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = question.questionLt,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    AnimatedVisibility(
                        visible = translationHintEnabled && phase.isHintRevealed,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = question.questionRu,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            question.optionsLt.forEachIndexed { index, optionTextLt ->
                val isSelected = phase.currentSelection == index
                val letter = optionLetters.getOrElse(index) { "${index + 1}" }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSelectOption(index) }
                        .testTag("option_card_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = optionTextLt,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            AnimatedVisibility(visible = translationHintEnabled && phase.isHintRevealed) {
                                Text(
                                    text = question.optionsRu.getOrElse(index) { "" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPrevious,
                enabled = phase.currentIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 50.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                AutoSizeText(
                    text = "Назад",
                    minFontSize = 10.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            val isLast = phase.currentIndex == phase.questions.lastIndex
            Button(
                onClick = onNextOrFinish,
                modifier = Modifier
                    .weight(1.4f)
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("next_question_button")
            ) {
                AutoSizeText(
                    text = if (isLast) "Завершить" else "Далее",
                    minFontSize = 10.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (isLast) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
private fun ExamResultsContent(
    phase: ExamPhase.Finished,
    showOnlyMistakes: Boolean,
    onToggleMistakesFilter: (Boolean) -> Unit,
    onRetakeExam: () -> Unit,
    onBackToIntro: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackToIntro() }

    val percent = ((phase.score.toFloat() / phase.totalQuestions.coerceAtLeast(1)) * 100f).roundToInt()
    val mistakesCount = phase.reviewItems.count { !it.isCorrect }
    val displayedItems = if (showOnlyMistakes) {
        phase.reviewItems.filter { !it.isCorrect }
    } else {
        phase.reviewItems
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (phase.passed) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (phase.passed) Icons.Default.CheckCircle else Icons.Default.Close,
                        contentDescription = null,
                        tint = if (phase.passed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (phase.passed) "Экзамен сдан!" else "Экзамен не сдан",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (phase.passed) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${phase.score} из ${phase.totalQuestions} ($percent%) • Время: ${formatDurationMmSs(phase.durationSeconds)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (phase.passed) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (mistakesCount > 0) {
                            "Ошибки ($mistakesCount) добавлены в тренажёр «Ошибки»"
                        } else {
                            "Безупречный результат!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (phase.passed) {
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                        }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToIntro,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    AutoSizeText(
                        text = "К настройкам",
                        minFontSize = 10.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Button(
                    onClick = onRetakeExam,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoSizeText(
                        text = "Новый тест",
                        minFontSize = 10.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showOnlyMistakes,
                    onClick = { onToggleMistakesFilter(false) },
                    label = { AutoSizeText("Все (${phase.reviewItems.size})", minFontSize = 10.sp) }
                )
                FilterChip(
                    selected = showOnlyMistakes,
                    onClick = { onToggleMistakesFilter(true) },
                    label = { AutoSizeText("Ошибки ($mistakesCount)", minFontSize = 10.sp) }
                )
            }
        }

        items(displayedItems, key = { it.question.id }) { item ->
            val letters = listOf("A", "B", "C")
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (item.isCorrect) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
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
                        ArticleBadge(article = item.question.article)
                        Text(
                            text = if (item.isCorrect) "Верно" else "Ошибка",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (item.isCorrect) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = item.question.questionLt,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = item.question.questionRu,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!item.isCorrect) {
                        val userText = item.selectedOptionIndex?.let { idx ->
                            "${letters.getOrElse(idx) { "" }}: ${item.question.optionsLt.getOrElse(idx) { "" }}"
                        } ?: "Ответ не выбран"
                        Text(
                            text = "Ваш ответ: $userText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    val correctIdx = item.question.correctIndex
                    Text(
                        text = "Правильно (${letters.getOrElse(correctIdx) { "" }}): ${item.question.optionsLt.getOrElse(correctIdx) { "" }}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = item.question.explanationRu,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
