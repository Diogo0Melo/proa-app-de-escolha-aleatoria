package com.ogos.apprandomizador.features.randomize.editor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.features.randomize.editor.domain.ListAiProposalCodec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListAiSheet(
    state: ListAiSheetState,
    aiReady: Boolean,
    hasCurrentItems: Boolean,
    onDescriptionChange: (String) -> Unit,
    onColorsChange: (Boolean) -> Unit,
    onGenerate: () -> Unit,
    onApply: () -> Unit,
    onEditDescription: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val preview = state.preview
    val listState = rememberLazyListState()
    LaunchedEffect(preview != null) { listState.scrollToItem(0) }
    LaunchedEffect(state.error, state.providerError) {
        if (state.error != null || state.providerError != null) listState.animateScrollToItem(3)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = preview == null,
        dragHandle = if (preview == null) ({ BottomSheetDefaults.DragHandle() }) else null,
    ) {
        if (preview != null) {
            BottomSheetDefaults.DragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(if (preview == null) R.string.list_ai_action else R.string.list_ai_review_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (preview == null) {
                    item {
                        Text(
                            stringResource(if (hasCurrentItems) R.string.list_ai_edit_hint else R.string.list_ai_create_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = state.description,
                            onValueChange = onDescriptionChange,
                            enabled = !state.loading,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.list_ai_description)) },
                            placeholder = { Text(stringResource(R.string.list_ai_placeholder)) },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(18.dp),
                            supportingText = {
                                Text(stringResource(R.string.list_ai_counter, state.description.length, ListAiProposalCodec.MAX_DESCRIPTION_LENGTH))
                            },
                        )
                    }
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .toggleable(
                                        value = state.generateColors,
                                        enabled = !state.loading,
                                        role = Role.Switch,
                                        onValueChange = onColorsChange,
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stringResource(R.string.list_ai_colors), style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        stringResource(if (state.generateColors) R.string.list_ai_colors_on else R.string.list_ai_colors_off),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Switch(checked = state.generateColors, onCheckedChange = null, enabled = !state.loading)
                            }
                        }
                    }
                    item {
                        Text(
                            stringResource(R.string.list_ai_data_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val error = state.providerError ?: when (state.error) {
                            ListAiError.INVALID -> stringResource(R.string.list_ai_invalid)
                            ListAiError.UNAVAILABLE -> stringResource(R.string.list_ai_unavailable)
                            null -> if (!aiReady) stringResource(R.string.list_ai_unavailable) else null
                        }
                        if (error != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    item {
                        Text(preview.topic, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            stringResource(R.string.list_ai_preview_hint, preview.rows.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (preview.fallbackColors > 0) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                stringResource(R.string.list_ai_color_fallback, preview.fallbackColors),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(preview.rows, key = { it.key }) { row ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(row.color))
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(row.name, style = MaterialTheme.typography.bodyLarge)
                                    if (!row.enabled) Text(stringResource(R.string.list_ai_disabled_item), style = MaterialTheme.typography.bodySmall)
                                }
                                Text(stringResource(R.string.list_ai_quantity, row.quantity), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when {
                    state.loading -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.list_ai_loading, state.attempt), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                    preview != null -> {
                        Button(onClick = onApply, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.list_ai_apply))
                        }
                        OutlinedButton(onClick = onEditDescription, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.list_ai_edit_description))
                        }
                        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.list_ai_discard))
                        }
                    }
                    else -> {
                        Button(
                            onClick = { focus.clearFocus(); onGenerate() },
                            enabled = aiReady && state.description.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.list_ai_generate))
                        }
                    }
                }
            }
        }
    }
}
