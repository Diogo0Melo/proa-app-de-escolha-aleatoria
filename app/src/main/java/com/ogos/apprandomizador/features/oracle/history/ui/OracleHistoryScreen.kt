package com.ogos.apprandomizador.features.oracle.history.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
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

    val canDelete = onReveal == null
    LaunchedEffect(showClearConfirm, isEmpty, canDelete) {
        if (showClearConfirm && (isEmpty || !canDelete)) onDismissClearConfirm()
        if (!canDelete) pendingDeleteId = null
    }

    val zone = remember { ZoneId.systemDefault() }
    val now = remember(state.items) { wallClock.now() }
    val groups = remember(state.items, now, zone) { groupHistory(state.items, now, zone) }
    // Derivado da lista atual: se o item sumir, a folha fecha sozinha.
    val selected = state.items.firstOrNull { it.id == selectedId }

    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> Unit
                isEmpty -> HistoryEmptyState(
                    icon = Icons.Filled.History,
                    title = stringResource(R.string.oracle_history_empty_title),
                    body = stringResource(R.string.oracle_history_empty_body),
                    modifier = Modifier.fillMaxSize()
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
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

        if (onReveal != null && !isEmpty) {
            val sweep = rememberInfiniteTransition(label = "historyUnlock")
                .animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(durationMillis = 1900, easing = LinearEasing)),
                    label = "sweep"
                )
            FloatingActionButton(
                onClick = onReveal,
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).size(60.dp),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val bandWidth = size.width * 0.55f
                            val highlight = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.24f), Color.Transparent),
                                endX = bandWidth
                            )
                            onDrawBehind {
                                translate(left = (size.width + bandWidth) * sweep.value - bandWidth) {
                                    drawRect(highlight, size = Size(bandWidth, size.height))
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.history_reveal_content))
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

    pendingDeleteId?.takeIf { canDelete }?.let { id ->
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

    if (showClearConfirm && !isEmpty && canDelete) {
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
