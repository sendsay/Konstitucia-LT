package com.example.ui.markers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ArticleBadge
import com.example.ui.components.AutoSizeText

@Composable
fun MarkerDictionaryScreen(
    viewModel: MarkerDictionaryViewModel,
    onSelectFromConstitution: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val editingEntry = uiState.editingEntry
    if (editingEntry != null) {
        MarkerEditDialog(
            entry = editingEntry,
            validationError = uiState.editValidationError,
            onConfirm = viewModel::saveEdit,
            onDismiss = viewModel::dismissEdit
        )
    }

    val deletingEntry = uiState.deletingEntry
    if (deletingEntry != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text("Удалить маркер?") },
            text = {
                Text(
                    "Маркер «${deletingEntry.termLt}» (${deletingEntry.translationRu}) будет удалён из словаря и перестанет подсвечиваться в тексте Конституции."
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("confirm_delete_marker_button")
                ) {
                    AutoSizeText("Удалить", minFontSize = 10.sp)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissDelete,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    AutoSizeText("Отмена", minFontSize = 10.sp)
                }
            },
            modifier = Modifier.testTag("delete_marker_dialog")
        )
    }

    if (uiState.showRestoreBuiltInsConfirmation) {
        AlertDialog(
            onDismissRequest = viewModel::dismissRestoreBuiltIns,
            title = { Text("Восстановить встроенные маркеры?") },
            text = {
                Text(
                    "Все изменения и удаления встроенных маркеров будут отменены. Добавленные вами пользовательские маркеры сохранятся."
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmRestoreBuiltIns,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("confirm_restore_builtins_button")
                ) {
                    AutoSizeText("Восстановить", minFontSize = 10.sp)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissRestoreBuiltIns,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    AutoSizeText("Отмена", minFontSize = 10.sp)
                }
            },
            modifier = Modifier.testTag("restore_builtins_dialog")
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "dictionary_info_card") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dictionary_warning_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Внимание, редактировать текст в ручную не рекомендуется.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSelectFromConstitution,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dictionary_go_to_constitution_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AutoSizeText("Выделить в Конституции", minFontSize = 10.sp)
                }
                if (uiState.hasBuiltInChanges) {
                    TextButton(
                        onClick = viewModel::requestRestoreBuiltIns,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("restore_builtin_markers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AutoSizeText("Восстановить встроенные маркеры", minFontSize = 10.sp)
                    }
                }
            }
        }

        item(key = "dictionary_search_and_filter") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text("Поиск по слову или переводу...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.updateSearchQuery("") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Очистить поиск"
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dictionary_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedFilter == DictionaryFilter.ALL,
                        onClick = { viewModel.selectFilter(DictionaryFilter.ALL) },
                        label = {
                            AutoSizeText(
                                text = "Все (${uiState.totalMarkersCount})",
                                minFontSize = 9.sp
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dictionary_filter_all")
                    )

                    FilterChip(
                        selected = uiState.selectedFilter == DictionaryFilter.CUSTOM,
                        onClick = { viewModel.selectFilter(DictionaryFilter.CUSTOM) },
                        label = {
                            AutoSizeText(
                                text = "Мои (${uiState.customMarkers.size})",
                                minFontSize = 9.sp
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dictionary_filter_custom")
                    )

                    FilterChip(
                        selected = uiState.selectedFilter == DictionaryFilter.BUILT_IN,
                        onClick = { viewModel.selectFilter(DictionaryFilter.BUILT_IN) },
                        label = {
                            AutoSizeText(
                                text = "База (${uiState.builtInMarkers.size})",
                                minFontSize = 9.sp
                            )
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dictionary_filter_builtin")
                    )
                }
            }
        }

        val itemsList = uiState.filteredEntries
        if (itemsList.isEmpty()) {
            item(key = "empty_markers_state") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dictionary_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CollectionsBookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = when {
                                uiState.searchQuery.isNotBlank() -> "По вашему запросу ничего не найдено"
                                uiState.selectedFilter == DictionaryFilter.CUSTOM -> "Пользовательских маркеров пока нет"
                                else -> "Словарь маркеров пуст"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        if (uiState.searchQuery.isBlank()) {
                            Text(
                                text = "Откройте текст Конституции, включите режим выделения и нажмите на нужное слово или фразу.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        } else {
            items(itemsList, key = { it.entryKey }) { entry ->
                DictionaryMarkerRowCard(
                    entry = entry,
                    onEdit = { viewModel.startEdit(entry) },
                    onDelete = { viewModel.requestDelete(entry) }
                )
            }
        }
    }
}

@Composable
private fun DictionaryMarkerRowCard(
    entry: DictionaryMarkerEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isCustom = entry is DictionaryMarkerEntry.Custom
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isCustom) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = if (isCustom) 0.32f else 0.25f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("marker_card_${entry.entryKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.termLt,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = entry.translationRu,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                when (entry) {
                    is DictionaryMarkerEntry.Custom -> {
                        if (entry.marker.sourceArticleNumber.isNotBlank()) {
                            ArticleBadge(article = entry.marker.sourceArticleNumber)
                        } else {
                            MarkerKindPill(text = "Мой маркер")
                        }
                    }
                    is DictionaryMarkerEntry.BuiltIn -> {
                        MarkerKindPill(
                            text = if (entry.isModified) "Встроенный · изменён" else "Встроенный"
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_marker_${entry.entryKey}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Редактировать маркер ${entry.termLt}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_marker_${entry.entryKey}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Удалить маркер ${entry.termLt}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkerKindPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MarkerEditDialog(
    entry: DictionaryMarkerEntry,
    validationError: String?,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var termLt by remember(entry.entryKey) { mutableStateOf(entry.termLt) }
    var translationRu by remember(entry.entryKey) { mutableStateOf(entry.translationRu) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Редактировать маркер",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = termLt,
                    onValueChange = { termLt = it },
                    label = { Text("Слово или фраза (LT)") },
                    singleLine = true,
                    isError = validationError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_marker_lt_input")
                )
                OutlinedTextField(
                    value = translationRu,
                    onValueChange = { translationRu = it },
                    label = { Text("Перевод (RU)") },
                    singleLine = true,
                    isError = validationError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_marker_ru_input")
                )
                if (validationError != null) {
                    Text(
                        text = validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(termLt, translationRu) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_edit_marker_button")
            ) {
                AutoSizeText("Сохранить", minFontSize = 10.sp)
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
        modifier = Modifier.testTag("edit_marker_dialog")
    )
}
