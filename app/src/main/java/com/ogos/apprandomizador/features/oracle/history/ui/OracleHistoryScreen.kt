package com.ogos.apprandomizador.features.oracle.history.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.ui.component.ConfirmationDialog
import com.ogos.apprandomizador.core.ui.component.HistoryRevealFab
import com.ogos.apprandomizador.core.ui.rememberDeviceAuthentication
import com.ogos.apprandomizador.features.oracle.history.ui.components.ClearConfirmDialog
import com.ogos.apprandomizador.features.oracle.history.ui.components.HistoryCard
import com.ogos.apprandomizador.features.oracle.history.ui.components.HistoryEmptyState
import com.ogos.apprandomizador.features.oracle.history.ui.components.OracleHistoryDetailSheet
import java.time.ZoneId

@Composable
fun OracleHistoryRoute(
    viewModel: OracleHistoryViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    historyLocked: Boolean,
    onHistoryRevealed: () -> Unit,
    onHistorySessionEnded: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val authenticate = rememberDeviceAuthentication()
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE, onEvent = onHistorySessionEnded)

    val visibleState = remember(state, historyLocked) {
        if (historyLocked) {
            state.copy(items = state.items.map { it.copy(question = null, aiReading = null) })
        } else {
            state
        }
    }
    OracleHistoryScreen(
        state = visibleState,
        onReveal = if (historyLocked) ({ authenticate(onHistoryRevealed) }) else null,
        onDelete = viewModel::delete,
        onDeleteMany = viewModel::deleteMany,
        onClearAll = viewModel::clearAll,
        onBack = onBack,
        modifier = modifier
    )
}

/**
 * O histórico controla sua barra contextual e a seleção permanece como estado de tela.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OracleHistoryScreen(
    state: OracleHistoryUiState,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    wallClock: WallClock = SystemWallClock,
    onReveal: (() -> Unit)? = null,
    onDeleteMany: (Set<Long>) -> Unit = {}
) {
    var showClearConfirm by remember { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val isEmpty = state.items.isEmpty()
    val hasRecords = !isEmpty || state.unreadable

    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var pendingIds by remember { mutableStateOf<Set<Long>?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var active by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        active = false
        selectedIds = emptySet()
        pendingIds = null
        pendingDeleteId = null
        showClearConfirm = false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { active = true }
    val canDelete = onReveal == null && active && !state.deleting
    val currentCanDelete by rememberUpdatedState(canDelete)
    fun canConfirm() = currentCanDelete && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
    val selecting = canDelete && selectedIds.isNotEmpty()
    BackHandler(selecting) { selectedIds = emptySet(); pendingIds = null }
    LaunchedEffect(state.items) {
        selectedIds = selectedIds.intersect(state.items.map { it.id }.toSet())
    }
    LaunchedEffect(canDelete) {
        if (!canDelete) { selectedIds = emptySet(); pendingIds = null }
    }
    LaunchedEffect(showClearConfirm, hasRecords, canDelete, selecting) {
        if (showClearConfirm && (!hasRecords || !canDelete || selecting)) showClearConfirm = false
        if (!canDelete) pendingDeleteId = null
    }

    val zone = remember { ZoneId.systemDefault() }
    val now = remember(state.items) { wallClock.now() }
    val groups = remember(state.items, now, zone) { groupHistory(state.items, now, zone) }
    // Derivado da lista atual: se o item sumir, a folha fecha sozinha.
    val selected = state.items.firstOrNull { it.id == selectedId }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(if (selecting) pluralStringResource(R.plurals.history_selected, selectedIds.size, selectedIds.size)
                        else stringResource(R.string.oracle_history_title), fontWeight = FontWeight.SemiBold)
                },
                navigationIcon = {
                    IconButton(onClick = { if (selecting) selectedIds = emptySet() else onBack() }) {
                        Icon(if (selecting) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack,
                            stringResource(if (selecting) R.string.close else R.string.back))
                    }
                },
                actions = {
                    IconButton(enabled = canDelete && hasRecords && !state.deleting, onClick = {
                        if (selecting) pendingIds = selectedIds else showClearConfirm = true
                    }) {
                        Icon(Icons.Filled.DeleteSweep, stringResource(if (selecting) R.string.delete else R.string.oracle_history_clear_all))
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> Unit
                isEmpty -> HistoryEmptyState(
                    icon = Icons.Filled.History,
                    title = stringResource(if (state.unreadable) R.string.oracle_history_unavailable_title else R.string.oracle_history_empty_title),
                    body = stringResource(if (state.unreadable) R.string.oracle_history_read_error else R.string.oracle_history_empty_body),
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (state.deleteFailed) {
                        item(key = "write-error") {
                            Text(stringResource(R.string.history_write_error), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (state.unreadable) {
                        item(key = "read-error") {
                            Text(
                                stringResource(R.string.oracle_history_read_error),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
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
                                onClick = {
                                    if (selecting) selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
                                    else selectedId = item.id
                                },
                                selecting = selecting,
                                isSelected = item.id in selectedIds,
                                onLongClick = if (canDelete) ({ selectedId = null; selectedIds = selectedIds + item.id }) else null
                            )
                        }
                    }
                }
            }

            if (onReveal != null && hasRecords) {
                HistoryRevealFab(
                    onClick = onReveal,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp)
                )
            }
        }
    }

    pendingIds?.takeIf { canDelete }?.let { ids ->
        ConfirmationDialog(
            title = pluralStringResource(R.plurals.history_confirm_selected, ids.size, ids.size),
            message = stringResource(R.string.oracle_history_delete_many_body),
            confirmLabel = stringResource(R.string.delete), dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                if (canConfirm()) onDeleteMany(ids)
                pendingIds = null
                selectedIds = emptySet()
            },
            onDismiss = { pendingIds = null }
        )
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

    pendingDeleteId?.takeIf { canDelete }?.let { id ->
        ConfirmationDialog(
            title = stringResource(R.string.history_delete_title),
            message = stringResource(R.string.history_delete_message),
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                pendingDeleteId = null
                selectedId = null
                if (canConfirm()) onDelete(id)
            },
            onDismiss = { pendingDeleteId = null }
        )
    }

    if (showClearConfirm && hasRecords && canDelete && !selecting) {
        ClearConfirmDialog(
            onConfirm = {
                if (canConfirm()) onClearAll()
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
