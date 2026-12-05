package com.ogos.apprandomizador.features.settings.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.model.ListVisibility

@Composable
fun VisibilitySettingsRoute(viewModel: SettingsHubViewModel, onEdit: (Long) -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(stringResource(R.string.settings_visibility_description), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!state.preferencesReady) item { CircularProgressIndicator() }
        else if (state.lists.isEmpty()) item { Text(stringResource(R.string.settings_visibility_empty)) }
        items(state.lists, key = { it.id }) { list ->
            SettingsGroupCard {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(list.topic, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { onEdit(list.id) }) {
                        Icon(Icons.Filled.Edit, stringResource(R.string.edit_item))
                    }
                }
                ListVisibility.entries.forEach { mode ->
                    val checked = mode.isVisible(list)
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch,
                        onValueChange = { viewModel.setVisibility(list.id, mode, it) }).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(when (mode) {
                            ListVisibility.DRAW -> R.string.visibility_draw
                            ListVisibility.SHUFFLE -> R.string.visibility_shuffle
                            ListVisibility.ORACLE -> R.string.visibility_oracle
                        }), Modifier.weight(1f))
                        Switch(checked, onCheckedChange = null)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
