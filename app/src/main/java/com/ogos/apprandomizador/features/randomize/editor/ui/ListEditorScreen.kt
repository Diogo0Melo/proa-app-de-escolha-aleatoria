package com.ogos.apprandomizador.features.randomize.editor.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.component.ConfirmationDialog
import com.ogos.apprandomizador.core.ui.format.ColorUtils
import com.ogos.apprandomizador.features.randomize.editor.domain.ListValidator
import com.ogos.apprandomizador.features.randomize.editor.domain.TitleError
import com.ogos.apprandomizador.features.randomize.editor.ui.component.ColorPickerDialog
import com.ogos.apprandomizador.features.randomize.editor.ui.component.ItemRow
import com.ogos.apprandomizador.features.randomize.editor.ui.component.onEditorEnter
import kotlinx.coroutines.launch

@Composable
fun ListEditorRoute(
    listId: Long?,
    viewModel: ListEditorViewModel,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
    onDiscarded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(listId) {
        if (listId == null) {
            viewModel.initForCreate()
        } else {
            viewModel.initForEdit(listId)
        }
    }

    val context = LocalContext.current
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                ListEditorEvent.Saved -> onSaved()
                ListEditorEvent.Deleted -> onDeleted()
                ListEditorEvent.DeleteFailed -> Toast.makeText(context, R.string.list_editor_delete_error, Toast.LENGTH_SHORT).show()
                ListEditorEvent.Discarded -> onDiscarded()
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.notFound) {
        if (uiState.notFound) {
            onDiscarded()
        }
    }

    uiState.aiSheet?.let { sheet ->
        ListAiSheet(
            state = sheet,
            aiReady = uiState.aiReady,
            hasCurrentItems = uiState.topic.isNotBlank() || uiState.rows.any { !it.isEmpty },
            onDescriptionChange = viewModel::changeAiDescription,
            onColorsChange = viewModel::changeAiColors,
            onGenerate = viewModel::generateAiProposal,
            onApply = viewModel::applyAiProposal,
            onEditDescription = viewModel::editAiDescription,
            onCancel = viewModel::cancelAiGeneration,
            onDismiss = viewModel::closeAiSheet,
        )
    }

    ListEditorScreen(
        uiState = uiState,
        onTopicChange = viewModel::onTopicChange,
        onItemNameChange = viewModel::onItemNameChange,
        onIncrementQuantity = viewModel::onIncrementQuantity,
        onDecrementQuantity = viewModel::onDecrementQuantity,
        onOpenColorPicker = viewModel::onOpenColorPicker,
        onDismissColorPicker = viewModel::onDismissColorPicker,
        onColorSelected = viewModel::onColorSelected,
        onConfirmRemoveRow = viewModel::onConfirmRemoveRow,
        onDismissRemoveRow = viewModel::onDismissRemoveRow,
        onSaveClick = viewModel::onSaveClick,
        onDeleteClick = viewModel::onDeleteClick,
        onConfirmDelete = viewModel::onConfirmDelete,
        onDismissDelete = viewModel::onDismissDelete,
        onDiscardClick = viewModel::onDiscardClick,
        onConfirmDiscard = viewModel::onConfirmDiscard,
        onDismissDiscard = viewModel::onDismissDiscard,
        modifier = modifier,
    )
}

@Composable
fun ListEditorScreen(
    uiState: ListEditorUiState,
    onTopicChange: (String) -> Unit,
    onItemNameChange: (Long, String) -> Unit,
    onIncrementQuantity: (Long, Int) -> Unit,
    onDecrementQuantity: (Long, Int) -> Unit,
    onOpenColorPicker: (Long) -> Unit,
    onDismissColorPicker: () -> Unit,
    onColorSelected: (Long, Long) -> Unit,
    onConfirmRemoveRow: () -> Unit,
    onDismissRemoveRow: () -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onDiscardClick: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = uiState.hasUnsavedChanges || uiState.isSaving || uiState.isLoading) {
        onDiscardClick()
    }

    if (uiState.pendingRemoveRowKey != null) {
        ConfirmationDialog(
            title = stringResource(R.string.list_editor_remove_item_title),
            message = stringResource(R.string.list_editor_remove_item_message),
            confirmLabel = stringResource(R.string.list_editor_remove_confirm),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = onConfirmRemoveRow,
            onDismiss = onDismissRemoveRow,
        )
    }

    if (uiState.showDiscardDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.list_editor_discard_title),
            message = stringResource(R.string.list_editor_discard_message),
            confirmLabel = stringResource(R.string.list_editor_discard_confirm),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = onConfirmDiscard,
            onDismiss = onDismissDiscard,
        )
    }

    if (uiState.showDeleteDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.list_editor_delete_title),
            message = stringResource(R.string.list_editor_delete_message),
            confirmLabel = stringResource(R.string.list_editor_delete_button),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDelete,
        )
    }

    val colorPickerKey = uiState.colorPickerRowKey
    if (colorPickerKey != null) {
        val rowIndex = uiState.rows.indexOfFirst { it.key == colorPickerKey }
        val row = uiState.rows.getOrNull(rowIndex)
        if (row != null) {
            val initialColor = if (row.color != 0L) {
                row.color
            } else {
                ColorUtils.palettePair(rowIndex).first
            }
            ColorPickerDialog(
                initialColor = initialColor,
                onConfirm = { newColor -> onColorSelected(row.key, newColor) },
                onDismiss = onDismissColorPicker,
            )
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val nextFieldFocus = remember { FocusRequester() }
    var pendingRowKey by remember { mutableStateOf<Long?>(null) }

    fun advanceToRow(index: Int) {
        val rowKey = uiState.rows.getOrNull(index)?.key ?: return
        scope.launch {
            if (listState.layoutInfo.visibleItemsInfo.none { it.key == rowKey }) {
                listState.scrollToItem(index + 1)
            }
            pendingRowKey = rowKey
        }
    }

    val titleErrorText = if (uiState.showValidationErrors) {
        when (uiState.validationResult.titleError) {
            TitleError.EMPTY -> stringResource(R.string.list_editor_error_title_empty)
            TitleError.TOO_LONG -> stringResource(R.string.list_editor_error_title_too_long)
            null -> null
        }
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.list_editor_topic_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = uiState.topic,
                            onValueChange = onTopicChange,
                            placeholder = {
                                Text(stringResource(R.string.list_editor_topic_placeholder))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { advanceToRow(0) }),
                            isError = titleErrorText != null,
                            supportingText = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = titleErrorText.orEmpty(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${uiState.topic.length}/${ListValidator.TITLE_MAX_LENGTH}",
                                        textAlign = TextAlign.End,
                                    )
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().onEditorEnter { advanceToRow(0) },
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            itemsIndexed(
                items = uiState.rows,
                key = { _, row -> row.key },
            ) { index, row ->
                val rowError = if (uiState.showValidationErrors) {
                    uiState.validationResult.rowErrors[row.key]
                } else {
                    null
                }
                val shouldFocus = pendingRowKey == row.key
                if (shouldFocus) {
                    LaunchedEffect(row.key) {
                        nextFieldFocus.requestFocus()
                        pendingRowKey = null
                    }
                }
                ItemRow(
                    index = index,
                    row = row,
                    error = rowError,
                    onNameChange = { onItemNameChange(row.key, it) },
                    onColorClick = { onOpenColorPicker(row.key) },
                    onIncrement = { step -> onIncrementQuantity(row.key, step) },
                    onDecrement = { step -> onDecrementQuantity(row.key, step) },
                    onNext = { advanceToRow(index + 1) },
                    nameModifier = if (shouldFocus) Modifier.focusRequester(nextFieldFocus) else Modifier,
                )
            }
        }

        if (uiState.showValidationErrors && uiState.validationResult.tooFewItems) {
            Text(
                text = stringResource(R.string.list_editor_error_min_items),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }

        EditorBottomBar(
            isEditMode = uiState.isEditMode,
            isSaving = uiState.isSaving,
            onSaveClick = onSaveClick,
            onDeleteClick = onDeleteClick,
            onDiscardClick = onDiscardClick,
        )
    }
}

@Composable
private fun EditorBottomBar(
    isEditMode: Boolean,
    isSaving: Boolean,
    onSaveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onDiscardClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isEditMode) {
                    Button(
                        onClick = onSaveClick,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.list_editor_save_button),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = onDeleteClick,
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.list_editor_delete_button),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        OutlinedButton(
                            onClick = onDiscardClick,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.list_editor_discard_button),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDiscardClick,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.list_editor_discard_button),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Button(
                            onClick = onSaveClick,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.list_editor_create_button),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
