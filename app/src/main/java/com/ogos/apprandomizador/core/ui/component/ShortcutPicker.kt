package com.ogos.apprandomizador.core.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.navigation.ModeCatalog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutPicker(
    position: Int,
    slots: List<String?>,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val current = slots[position]
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(Modifier.fillMaxWidth().selectableGroup()) {
            item {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)) {
                    Text(
                        stringResource(if (current == null) R.string.navigation_add_mode else R.string.navigation_edit_shortcut),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        stringResource(R.string.navigation_slot_position, position + 1),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(ModeCatalog.entries, key = { it.id }) { mode ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = mode.id == current,
                            role = Role.RadioButton,
                            onClick = { onSelect(mode.id) }
                        )
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CatalogModeIcon(mode, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(mode.titleRes),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    when {
                        mode.id == current -> Icon(Icons.Filled.Check, contentDescription = null)
                        mode.id in slots -> Text(
                            stringResource(R.string.navigation_move_shortcut),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (current != null) {
                item {
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                    Text(
                        stringResource(R.string.navigation_remove_shortcut),
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { onSelect(null) }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
