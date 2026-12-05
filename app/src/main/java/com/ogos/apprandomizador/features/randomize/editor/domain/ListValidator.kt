package com.ogos.apprandomizador.features.randomize.editor.domain

import com.ogos.apprandomizador.core.model.RaffleItem

data class EditorRow(
    val key: Long,
    val name: String = "",
    val color: Long,
    val quantity: Int = 1,
    val enabled: Boolean = true,
    val itemId: String = "",
) {
    val isEmpty: Boolean
        get() = name.trim().isEmpty()
}

enum class TitleError {
    EMPTY,
    TOO_LONG,
}

enum class RowError {
    TOO_LONG,
    INVALID_QUANTITY,
    DUPLICATE,
}

data class ValidationResult(
    val titleError: TitleError? = null,
    val rowErrors: Map<Long, RowError> = emptyMap(),
    val tooFewItems: Boolean = false,
) {
    val isValid: Boolean
        get() = titleError == null && rowErrors.isEmpty() && !tooFewItems
}

object ListValidator {
    const val TITLE_MAX_LENGTH = 30
    const val ITEM_NAME_MAX_LENGTH = 27
    const val MIN_ITEMS = 2
    const val MIN_QUANTITY = 1
    const val MAX_QUANTITY = 99

    fun validate(topic: String, rows: List<EditorRow>): ValidationResult {
        val trimmedTopic = topic.trim()
        val titleError = when {
            trimmedTopic.isEmpty() -> TitleError.EMPTY
            trimmedTopic.length > TITLE_MAX_LENGTH -> TitleError.TOO_LONG
            else -> null
        }

        val nonEmptyRows = rows.filterNot { it.isEmpty }
        val rowErrors = mutableMapOf<Long, RowError>()
        val seenKeys = mutableSetOf<Pair<String, Long>>()

        for (row in nonEmptyRows) {
            val trimmedName = row.name.trim()
            val duplicateKey = trimmedName.lowercase() to row.color
            when {
                trimmedName.length > ITEM_NAME_MAX_LENGTH ->
                    rowErrors[row.key] = RowError.TOO_LONG
                row.quantity !in MIN_QUANTITY..MAX_QUANTITY ->
                    rowErrors[row.key] = RowError.INVALID_QUANTITY
                !seenKeys.add(duplicateKey) ->
                    rowErrors[row.key] = RowError.DUPLICATE
            }
        }

        return ValidationResult(
            titleError = titleError,
            rowErrors = rowErrors,
            tooFewItems = nonEmptyRows.size < MIN_ITEMS,
        )
    }

    /**
     * Garante que a última linha seja sempre vazia para permitir inserção contínua,
     * preservando linhas vazias intermediárias durante a sessão de edição.
     */
    fun normalizeRows(
        rows: List<EditorRow>,
        createEmptyRow: () -> EditorRow,
    ): List<EditorRow> {
        if (rows.isEmpty() || !rows.last().isEmpty) {
            return rows + createEmptyRow()
        }
        return rows
    }

    fun hasUnsavedChanges(
        originalTopic: String,
        originalItems: List<RaffleItem>,
        currentTopic: String,
        currentRows: List<EditorRow>,
    ): Boolean {
        if (currentTopic.trim() != originalTopic.trim()) return true
        val currentNonEmpty = currentRows.filterNot { it.isEmpty }
        if (currentNonEmpty.size != originalItems.size) return true
        return currentNonEmpty.zip(originalItems).any { (row, orig) ->
            (orig.itemId.isNotEmpty() && row.itemId != orig.itemId) ||
            row.name.trim() != orig.name.trim() ||
                row.color != orig.color ||
                row.quantity != orig.quantity ||
                row.enabled != orig.enabled
        }
    }
}
