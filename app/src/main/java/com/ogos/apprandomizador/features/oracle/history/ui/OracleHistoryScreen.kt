package com.ogos.apprandomizador.features.oracle.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.ui.component.ConfirmationDialog
import com.ogos.apprandomizador.core.ui.rememberDeviceAuthentication
import com.ogos.apprandomizador.features.oracle.history.ui.components.ClearConfirmDialog
import com.ogos.apprandomizador.features.oracle.history.ui.components.HistoryCard
import com.ogos.apprandomizador.features.oracle.history.ui.components.HistoryEmptyState
import com.ogos.apprandomizador.features.oracle.history.ui.components.OracleHistoryDetailSheet
import java.time.ZoneId

@Composable
fun OracleHistoryRoute(
    viewModel: OracleHistoryViewModel,
    showClearConfirm: Boolean,
    onDismissClearConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    protectHistory: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val authenticate = rememberDeviceAuthentication()
    var revealed by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { revealed = false }

    val hidden = protectHistory && !revealed
    val visibleState = remember(state, hidden) {
        if (hidden) state.copy(items = state.items.map { it.copy(question = null, aiReading = null) })
        else state
    }
    OracleHistoryScreen(
        state = visibleState,
        onReveal = if (hidden) ({ authenticate { revealed = true } }) else null,
        onDelete = viewModel::delete,
        showClearConfirm = showClearConfirm,
        onClearAll = viewModel::clearAll,
        onDismissClearConfirm = onDismissClearConfirm,
        modifier = modifier
    )
}

/**
 * Lista do histórico. O botão de limpar fica na barra superior, controlado pela navegação;
 * aqui só se mostra a confirmação. A seleção do item é estado de tela, não do ViewModel.
 */
@Composable
fun OracleHistoryScreen(
    state: OracleHistoryUiState,
    onDelete: (Long) -> Unit,
    showClearConfirm: Boolean,
    onClearAll: () -> Unit,
    onDismissClearConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    wallClock: WallClock = SystemWallClock,
    onReveal: (() -> Unit)? = null
) {
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val isEmpty = state.items.isEmpty()

    // Sem nada para apagar, a confirmação não faz sentido: fecha em vez de ficar pendente
    // e aparecer de surpresa quando um novo item chegar.
    LaunchedEffect(showClearConfirm, isEmpty) {
        if (showClearConfirm && isEmpty) onDismissClearConfirm()
    }

    val zone = remember { ZoneId.systemDefault() }
    val now = remember(state.items) { wallClock.now() }
    val groups = remember(state.items, now, zone) { groupHistory(state.items, now, zone) }
    // Derivado da lista atual: se o item sumir, a folha fecha sozinha.
    val selected = state.items.firstOrNull { it.id == selectedId }

    when {
        state.isLoading -> Unit
        isEmpty -> HistoryEmptyState(
            icon = Icons.Filled.History,
            title = stringResource(R.string.oracle_history_empty_title),
            body = stringResource(R.string.oracle_history_empty_body),
            modifier = modifier.fillMaxSize()
        )
        else -> LazyColumn(
            modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (onReveal != null) {
                item(key = "reveal-history") {
                    OutlinedButton(onClick = onReveal, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.history_reveal_content))
                    }
                }
            }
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

    selected?.let { item ->
        OracleHistoryDetailSheet(
            item = item,
            timeLabel = historyFullTimeLabel(item.drawnAt, zone),
            onDelete = { pendingDeleteId = item.id },
            onDismiss = { selectedId = null },
            onReveal = onReveal
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmationDialog(
            title = stringResource(R.string.history_delete_title),
            message = stringResource(R.string.history_delete_message),
            confirmLabel = stringResource(R.string.oracle_history_delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                pendingDeleteId = null
                selectedId = null
                onDelete(id)
            },
            onDismiss = { pendingDeleteId = null }
        )
    }

    if (showClearConfirm && !isEmpty) {
        ClearConfirmDialog(
            onConfirm = {
                onClearAll()
                onDismissClearConfirm()
                selectedId = null
            },
            onDismiss = onDismissClearConfirm
        )
    }
}

private fun sectionTitleRes(section: HistorySection): Int = when (section) {
    HistorySection.TODAY -> R.string.oracle_history_section_today
    HistorySection.YESTERDAY -> R.string.oracle_history_section_yesterday
    HistorySection.THIS_WEEK -> R.string.oracle_history_section_this_week
    HistorySection.OLDER -> R.string.oracle_history_section_older
}
