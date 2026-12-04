package com.ogos.apprandomizador.features.randomize.editor.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.format.ColorUtils
import com.ogos.apprandomizador.features.randomize.editor.domain.EditorRow
import com.ogos.apprandomizador.features.randomize.editor.domain.ListValidator
import com.ogos.apprandomizador.features.randomize.editor.domain.RowError

@Composable
fun ItemRow(
    index: Int,
    row: EditorRow,
    error: RowError?,
    onNameChange: (String) -> Unit,
    onColorClick: () -> Unit,
    onIncrement: (Int) -> Unit,
    onDecrement: (Int) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    nameModifier: Modifier = Modifier,
) {
    val displayColor = if (row.color != 0L) row.color else ColorUtils.palettePair(index).first
    val placeholderRes = when (index) {
        0 -> R.string.list_editor_item_placeholder_1
        1 -> R.string.list_editor_item_placeholder_2
        2 -> R.string.list_editor_item_placeholder_3
        3 -> R.string.list_editor_item_placeholder_4
        4 -> R.string.list_editor_item_placeholder_5
        else -> R.string.list_editor_item_placeholder_generic
    }
    val errorMessage = when (error) {
        RowError.TOO_LONG -> stringResource(R.string.list_editor_error_item_too_long)
        RowError.INVALID_QUANTITY -> stringResource(R.string.list_editor_error_quantity)
        RowError.DUPLICATE -> stringResource(R.string.list_editor_error_duplicate)
        null -> null
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.list_editor_item_label, index + 1),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = row.name,
                onValueChange = onNameChange,
                placeholder = {
                    Text(
                        text = stringResource(placeholderRes),
                        maxLines = 1,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { onNext() }),
                isError = errorMessage != null,
                shape = RoundedCornerShape(8.dp),
                modifier = nameModifier.weight(1f).onEditorEnter(onNext),
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(displayColor))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.list_editor_pick_color),
                        onClick = onColorClick,
                    ),
            )

            QuantityStepper(
                quantity = row.quantity,
                enabled = !row.isEmpty,
                onIncrement = onIncrement,
                onDecrement = onDecrement,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${row.name.length}/${ListValidator.ITEM_NAME_MAX_LENGTH}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal fun Modifier.onEditorEnter(onNext: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    if (event.key != Key.Enter && event.key != Key.NumPadEnter) return@onPreviewKeyEvent false
    if (event.type == KeyEventType.KeyUp) onNext()
    true
}
