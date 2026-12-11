package com.example.ui.settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.UserSettings
import com.example.ui.components.AutoSizeText
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppFontFamily
import com.example.ui.tts.TtsStatus
import java.util.Locale
import kotlin.math.roundToInt

private const val TTS_SAMPLE_PHRASE_LT = "Lietuvos valstybė yra nepriklausoma demokratinė respublika."

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    ttsStatus: TtsStatus,
    isSpeaking: Boolean,
    onTestSpeak: (String, Float, Float) -> Boolean,
    onStopSpeak: () -> Unit,
    onOpenMarkerDictionary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val activeTheme = AppColorTheme.resolve(settings.colorThemeId, isSystemInDarkTheme())
    val activeFont = AppFontFamily.resolve(settings.fontFamilyId)
    val context = LocalContext.current

    if (uiState.showResetConfirmation) {
        AlertDialog(
            onDismissRequest = viewModel::dismissResetProgress,
            title = { Text("Сбросить весь прогресс?") },
            text = { Text("Будут удалены история экзаменов, прогресс терминов и список ошибок. База вопросов останется.") },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmResetProgress,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    AutoSizeText("Сбросить", minFontSize = 10.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissResetProgress) {
                    AutoSizeText("Отмена", minFontSize = 10.sp)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Настройки",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Произношение, оформление и управление данными",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. TTS Settings
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Озвучка (TTS)",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        TextButton(onClick = viewModel::resetTtsDefaults) {
                            AutoSizeText("Сбросить TTS", minFontSize = 10.sp)
                        }
                    }

                    TtsStatusBanner(
                        status = ttsStatus,
                        onOpenSystemTts = {
                            val opened = runCatching {
                                context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                                true
                            }.getOrDefault(false)
                            if (!opened) {
                                Toast.makeText(
                                    context,
                                    "Откройте системные настройки синтеза речи на устройстве",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Скорость речи",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f×", settings.ttsSpeechRate),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.ttsSpeechRate,
                            onValueChange = viewModel::updateTtsSpeechRate,
                            valueRange = 0.5f..1.5f,
                            modifier = Modifier.testTag("tts_rate_slider")
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Тон голоса",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f", settings.ttsPitch),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.ttsPitch,
                            onValueChange = viewModel::updateTtsPitch,
                            valueRange = 0.7f..1.4f,
                            modifier = Modifier.testTag("tts_pitch_slider")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Озвучивать пример фразы",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Читать термин вместе с примером из Конституции",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = settings.ttsSpeakContext,
                            onCheckedChange = viewModel::updateTtsSpeakContext,
                            modifier = Modifier.testTag("tts_context_switch")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                viewModel.updateTtsAutoSpeakOnNewCard(!settings.ttsAutoSpeakOnNewCard)
                            }
                            .minimumInteractiveComponentSize()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Автопроизношение слов-маркеров",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Озвучивать слово автоматически при смене карточки на новую",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Checkbox(
                            checked = settings.ttsAutoSpeakOnNewCard,
                            onCheckedChange = viewModel::updateTtsAutoSpeakOnNewCard,
                            modifier = Modifier.testTag("tts_auto_speak_checkbox")
                        )
                    }

                    Button(
                        onClick = {
                            if (isSpeaking) {
                                onStopSpeak()
                            } else {
                                val started = onTestSpeak(
                                    TTS_SAMPLE_PHRASE_LT,
                                    settings.ttsSpeechRate,
                                    settings.ttsPitch
                                )
                                if (!started) {
                                    Toast.makeText(
                                        context,
                                        "Литовский голос (lt-LT) недоступен на устройстве",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("test_tts_button")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AutoSizeText(
                            text = if (isSpeaking) "Остановить" else "Проверить произношение",
                            style = MaterialTheme.typography.titleSmall,
                            minFontSize = 10.sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
        }

        // 2. Study Timer Settings
        item {
            StudyTimerSettingsCard(
                enabled = settings.studyTimerEnabled,
                minutes = settings.studyTimerMinutes,
                onToggleEnabled = viewModel::updateStudyTimerEnabled,
                onMinutesChange = viewModel::updateStudyTimerMinutes
            )
        }

        // 2b. Full Marker Dictionary Editor
        item {
            MarkerDictionarySettingsCard(
                totalMarkersCount = uiState.totalMarkersCount,
                customMarkersCount = uiState.customMarkersCount,
                onOpenDictionary = onOpenMarkerDictionary
            )
        }

        // 3. Color Themes (7 themes)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Цветовая тема (${AppColorTheme.entries.size})",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        items(AppColorTheme.entries, key = { it.id }) { theme ->
            val selected = theme == activeTheme
            ThemeOptionCard(
                theme = theme,
                selected = selected,
                onClick = { viewModel.selectColorTheme(theme.id) }
            )
        }

        // 2b. Font Family selector (4 Lithuanian-complete fonts)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.TextFields,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Шрифт текста (${AppFontFamily.entries.size})",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        items(AppFontFamily.entries, key = { it.id }) { font ->
            val selected = font == activeFont
            FontOptionCard(
                font = font,
                selected = selected,
                onClick = { viewModel.selectFontFamily(font.id) }
            )
        }

        // 3. Reset Statistics (moved from StatsScreen)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Статистика и прогресс",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Очистка истории экзаменов, изученных терминов и списка ошибок.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.progressResetCompleted) {
                        Text(
                            text = "Статистика успешно сброшена",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    OutlinedButton(
                        onClick = viewModel::requestResetProgress,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("reset_progress_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AutoSizeText(
                            text = "Сбросить статистику",
                            minFontSize = 10.sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkerDictionarySettingsCard(
    totalMarkersCount: Int,
    customMarkersCount: Int,
    onOpenDictionary: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_marker_dictionary_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CollectionsBookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Словарь слов-маркеров",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                ) {
                    Text(
                        text = "$totalMarkersCount шт.",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Всего в словаре: $totalMarkersCount (добавленных вами: $customMarkersCount). Здесь можно редактировать и удалять с подтверждением любые маркеры, включая встроенные.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onOpenDictionary,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_open_marker_dictionary_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AutoSizeText(
                    text = "Редактировать весь словарь",
                    minFontSize = 10.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
private fun StudyTimerSettingsCard(
    enabled: Boolean,
    minutes: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onMinutesChange: (Int) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_timer_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Таймер занятий",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (enabled) {
                                "Иконка запуска ($minutes мин) видна в верхней панели"
                            } else {
                                "Включите для запуска отсчёта с любого экрана"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("study_timer_switch")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Длительность (шаг 5 мин)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(
                            alpha = if (enabled) 0.75f else 0.4f
                        )
                    ) {
                        Text(
                            text = if (minutes == 60) "60 мин (1 ч)" else "$minutes мин",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    androidx.compose.material3.IconButton(
                        onClick = { onMinutesChange(minutes - UserSettings.STUDY_TIMER_STEP_MINUTES) },
                        enabled = enabled && minutes > UserSettings.MIN_STUDY_TIMER_MINUTES,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("study_timer_decrease_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Уменьшить время на 5 минут"
                        )
                    }

                    Slider(
                        value = minutes.toFloat(),
                        onValueChange = { onMinutesChange(it.roundToInt()) },
                        valueRange = UserSettings.MIN_STUDY_TIMER_MINUTES.toFloat()..UserSettings.MAX_STUDY_TIMER_MINUTES.toFloat(),
                        steps = (UserSettings.MAX_STUDY_TIMER_MINUTES - UserSettings.MIN_STUDY_TIMER_MINUTES) /
                            UserSettings.STUDY_TIMER_STEP_MINUTES - 1,
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("study_timer_slider")
                    )

                    androidx.compose.material3.IconButton(
                        onClick = { onMinutesChange(minutes + UserSettings.STUDY_TIMER_STEP_MINUTES) },
                        enabled = enabled && minutes < UserSettings.MAX_STUDY_TIMER_MINUTES,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("study_timer_increase_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Увеличить время на 5 минут"
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "5 мин",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "30 мин",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "60 мин",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TtsStatusBanner(
    status: TtsStatus,
    onOpenSystemTts: () -> Unit
) {
    val (label, containerColor, contentColor) = when (status) {
        TtsStatus.READY -> Triple(
            "Литовский язык (lt-LT) готов к озвучке",
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        TtsStatus.INITIALIZING -> Triple(
            "Инициализация синтеза речи...",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        TtsStatus.MISSING_DATA -> Triple(
            "Голосовой пакет lt-LT не загружен в системе",
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
            MaterialTheme.colorScheme.onErrorContainer
        )
        TtsStatus.UNAVAILABLE -> Triple(
            "Движок синтеза речи недоступен на устройстве",
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
            MaterialTheme.colorScheme.onErrorContainer
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
            if (status == TtsStatus.MISSING_DATA || status == TtsStatus.UNAVAILABLE) {
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onOpenSystemTts) {
                    AutoSizeText("Открыть TTS", minFontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    theme: AppColorTheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scheme = theme.colorScheme
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("theme_option_${theme.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Color palette preview swatches
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(scheme.background, scheme.primary, scheme.secondary).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = theme.titleRu,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${theme.subtitleRu} • ${if (theme.isDark) "Тёмная" else "Светлая"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Выбрана",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FontOptionCard(
    font: AppFontFamily,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("font_option_${font.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val previewFamily = font.toFontFamily()
                Text(
                    text = font.titleRu,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = previewFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = font.previewSample,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = previewFamily
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = font.subtitleRu,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Выбран",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
