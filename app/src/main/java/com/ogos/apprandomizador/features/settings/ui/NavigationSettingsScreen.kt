package com.ogos.apprandomizador.features.settings.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.component.BottomBar
import com.ogos.apprandomizador.core.ui.component.CatalogModeIcon
import com.ogos.apprandomizador.core.ui.navigation.ModeCatalog

@Composable
fun NavigationSettingsScreen(
    slots: List<String?>,
    onEditSlot: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.navigation_bar_description),
            Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BottomBar(slots = slots, selectedId = null, onEditSlot = onEditSlot)
        Column(
            Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slots.forEachIndexed { position, id ->
                val mode = ModeCatalog.find(id)
                SettingsGroupCard {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(role = Role.Button) { onEditSlot(position) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val tint = MaterialTheme.colorScheme.primary
                        if (mode == null) Icon(Icons.Filled.Add, null, tint = tint)
                        else CatalogModeIcon(mode, tint = tint)
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(mode?.titleRes ?: R.string.navigation_add_mode),
                                style = MaterialTheme.typography.titleMedium
                            )
                            val textRes = if (position < 2) R.string.navigation_slot_left else R.string.navigation_slot_right
                            Text(
                                stringResource(textRes, position + 1),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Filled.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        OutlinedButton(
            onClick = onReset,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) { Text(stringResource(R.string.navigation_restore_default)) }
        Text(
            stringResource(R.string.navigation_bar_hint),
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun StartupScreenPicker(
    currentId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.navigation_startup_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                Text(
                    stringResource(R.string.navigation_startup_hint),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                StartupOption(ModeCatalog.MODES_ID, R.string.navigation_startup_default, currentId, onSelect)
                ModeCatalog.entries.forEach { mode ->
                    StartupOption(mode.id, mode.titleRes, currentId, onSelect)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun StartupOption(id: String, titleRes: Int, currentId: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected = id == currentId, role = Role.RadioButton, onClick = { onSelect(id) }),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = id == currentId, onClick = null)
        Text(stringResource(titleRes), style = MaterialTheme.typography.bodyLarge)
    }
}
