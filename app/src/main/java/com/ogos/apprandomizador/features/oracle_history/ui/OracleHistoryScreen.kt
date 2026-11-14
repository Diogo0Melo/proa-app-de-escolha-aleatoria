package com.ogos.apprandomizador.features.oracle_history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.features.oracle_history.ui.components.ClearConfirmDialog
import com.ogos.apprandomizador.features.oracle_history.ui.components.HistoryCard
import com.ogos.apprandomizador.features.oracle_history.ui.components.HistoryEmptyState
import com.ogos.apprandomizador.features.oracle_history.ui.components.OracleHistoryDetailSheet
import java.time.Instant
import java.time.ZoneId

@Composable
fun OracleHistoryRoute(viewModel: OracleHistoryViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OracleHistoryScreen(
        state = state,
        onDelete = viewModel::delete,
        onClearAll = viewModel::clearAll,
        modifier = modifier
    )
}

/**
 * Lista do histórico. Busca, item selecionado e confirmação de limpeza são estado de tela:
 * ficam aqui e não no ViewModel. Sem filtros de resposta, de propósito.
 */
@Composable
fun OracleHistoryScreen(
    state: OracleHistoryUiState,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }

    val zone = remember { ZoneId.systemDefault() }
    val visible = remember(state.items, query) { filterByQuery(state.items, query) }
    val now = remember(visible) { Instant.now() }
    val groups = remember(visible, now, zone) { groupHistory(visible, now, zone) }
    // Derivado da lista atual: se o item sumir (apagado em outro lugar), a folha fecha sozinha.
    val selected = state.items.firstOrNull { it.id == selectedId }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!state.isLoading && state.items.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text(stringResource(R.string.oracle_history_search)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
                )
                IconButton(onClick = { showClearConfirm = true }) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = stringResource(R.string.oracle_history_clear_all)
                    )
                }
            }
        }

        when {
            state.isLoading -> Unit
            state.items.isEmpty() -> HistoryEmptyState(
                icon = Icons.Filled.History,
                title = stringResource(R.string.oracle_history_empty_title),
                body = stringResource(R.string.oracle_history_empty_body)
            )
            groups.isEmpty() -> HistoryEmptyState(
                icon = Icons.Filled.Search,
                title = stringResource(R.string.oracle_history_search_empty, query.trim()),
                body = null,
                action = {
                    TextButton(onClick = { query = "" }) {
                        Text(stringResource(R.string.oracle_history_clear_search))
                    }
                }
            )
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                groups.forEach { group ->
                    item(key = "section-${group.section.name}") {
                        Text(
                            text = stringResource(sectionTitleRes(group.section)),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, top = 8.dp)
                                .semantics { heading() }
                        )
                    }
                    items(group.items, key = { it.id }) { item ->
                        HistoryCard(
                            item = item,
                            timeLabel = historyTimeLabel(item.drawnAt, now, zone),
                            onClick = { selectedId = item.id }
                        )
                    }
                }
            }
        }
    }

    selected?.let { item ->
        OracleHistoryDetailSheet(
            item = item,
            timeLabel = historyFullTimeLabel(item.drawnAt, zone),
            onDelete = {
                onDelete(item.id)
                selectedId = null
            },
            onDismiss = { selectedId = null }
        )
    }

    if (showClearConfirm) {
        ClearConfirmDialog(
            onConfirm = {
                onClearAll()
                showClearConfirm = false
                selectedId = null
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

private fun sectionTitleRes(section: HistorySection): Int = when (section) {
    HistorySection.TODAY -> R.string.oracle_history_section_today
    HistorySection.YESTERDAY -> R.string.oracle_history_section_yesterday
    HistorySection.THIS_WEEK -> R.string.oracle_history_section_this_week
    HistorySection.OLDER -> R.string.oracle_history_section_older
}
