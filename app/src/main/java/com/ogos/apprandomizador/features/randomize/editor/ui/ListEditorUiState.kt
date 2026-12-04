package com.ogos.apprandomizador.features.randomize.editor.ui

import androidx.compose.runtime.Immutable
import com.ogos.apprandomizador.features.randomize.editor.domain.EditorRow
import com.ogos.apprandomizador.features.randomize.editor.domain.ValidationResult

@Immutable
data class ListEditorUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val notFound: Boolean = false,
    val topic: String = "",
    val rows: List<EditorRow> = emptyList(),
    val validationResult: ValidationResult = ValidationResult(),
    val showValidationErrors: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val pendingRemoveRowKey: Long? = null,
    val colorPickerRowKey: Long? = null,
    val showDiscardDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
)

sealed interface ListEditorEvent {
    data object Saved : ListEditorEvent
    data object Deleted : ListEditorEvent
    data object DeleteFailed : ListEditorEvent
    data object Discarded : ListEditorEvent
}
