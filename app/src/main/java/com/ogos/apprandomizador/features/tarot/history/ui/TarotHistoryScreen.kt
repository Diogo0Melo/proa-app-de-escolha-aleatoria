package com.ogos.apprandomizador.features.tarot.history.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.ui.component.HistoryRevealFab
import com.ogos.apprandomizador.core.ui.rememberDeviceAuthentication
import com.ogos.apprandomizador.features.tarot.history.domain.TarotHistoryItem
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.coroutines.delay

internal enum class DrawType { ALL, ONE, THREE }
internal enum class AiFilter { ALL, YES, NO }
internal enum class Period(val days: Long) { ALL(0), TODAY(1), WEEK(7), MONTH(30) }
internal data class TarotFilters(
    val type: DrawType = DrawType.ALL,
    val ai: AiFilter = AiFilter.ALL,
    val period: Period = Period.ALL
)

private val marks = Regex("\\p{M}+")
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val dateTimeFormat = DateTimeFormatter.ofPattern("dd MMM · HH:mm", Locale.forLanguageTag("pt-BR"))

private fun String.searchKey() = Normalizer.normalize(trim(), Normalizer.Form.NFD)
    .replace(marks, "").lowercase(Locale.ROOT)

private fun visibleGroups(
    items: List<TarotHistoryItem>, filters: TarotFilters, query: String, today: LocalDate, zone: ZoneId
): Map<Int, List<TarotHistoryItem>> {
    val needle = query.searchKey()
    val yesterday = today.minusDays(1)
    val sunday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    return items.filter { item ->
        val outcome = item.outcome
        val date = item.drawnAt.atZone(zone).toLocalDate()
        val typeMatches = when (filters.type) {
            DrawType.ALL -> true
            DrawType.ONE -> outcome.cards.size == 1
            DrawType.THREE -> outcome.cards.size == 3
        }
        val aiMatches = when (filters.ai) {
            AiFilter.ALL -> true
            AiFilter.YES -> outcome.aiReading != null
            AiFilter.NO -> outcome.aiReading == null
        }
        val periodMatches = filters.period == Period.ALL ||
            date in today.minusDays(filters.period.days - 1)..today
        typeMatches && aiMatches && periodMatches &&
            (needle.isEmpty() || outcome.question?.searchKey()?.contains(needle) == true)
    }.groupBy {
        val date = it.drawnAt.atZone(zone).toLocalDate()
        when {
            date >= today -> R.string.oracle_history_section_today
            date == yesterday -> R.string.oracle_history_section_yesterday
            date >= sunday -> R.string.oracle_history_section_this_week
            else -> R.string.oracle_history_section_older
        }
    }
}

private fun TarotHistoryItem.publicCopy() = copy(outcome = outcome.copy(
    question = null,
    offlineReading = com.ogos.apprandomizador.core.outcome.StoredTarotReading("", emptyList()),
    aiReading = null
))

private enum class DeleteAction { SINGLE, SELECTED, ALL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarotHistoryRoute(
    viewModel: TarotHistoryViewModel,
    protectHistory: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val authenticate = rememberDeviceAuthentication()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var revealed by remember(lifecycle, protectHistory) { mutableStateOf(false) }
    var active by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    val locked = protectHistory && (!revealed || !active)
    val currentProtection by rememberUpdatedState(protectHistory)
    val currentLocked by rememberUpdatedState(locked)
    var query by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(TarotFilters()) }
    var draft by remember { mutableStateOf<TarotFilters?>(null) }
    var detailId by remember { mutableStateOf<Long?>(null) }
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var confirmation by remember { mutableStateOf<DeleteAction?>(null) }
    fun clearSensitiveState() {
        query = ""
        filters = filters.copy(ai = AiFilter.ALL)
        draft = null
        detailId = null
        selected = emptySet()
        confirmation = null
        focus.clearFocus()
        keyboard?.hide()
    }
    var now by remember { mutableStateOf(SystemWallClock.now()) }
    var zone by remember { mutableStateOf(ZoneId.systemDefault()) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    active = false
                    if (currentProtection && revealed) clearSensitiveState()
                    revealed = false
                }
                Lifecycle.Event.ON_RESUME -> {
                    active = true
                    now = SystemWallClock.now()
                    zone = ZoneId.systemDefault()
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(locked) { if (locked) clearSensitiveState() }
    LaunchedEffect(active) {
        while (active) {
            val instant = SystemWallClock.now()
            val localZone = ZoneId.systemDefault()
            now = instant
            zone = localZone
            val nextDay = instant.atZone(localZone).toLocalDate().plusDays(1).atStartOfDay(localZone).toInstant()
            delay((nextDay.toEpochMilli() - instant.toEpochMilli()).coerceAtLeast(1L))
        }
    }
    val onReveal: () -> Unit = {
        if (locked) authenticate {
            if (currentProtection && lifecycle.currentState == Lifecycle.State.RESUMED) revealed = true
        }
    }
    val rawItems = state.history?.items.orEmpty()
    val publicItems = remember(rawItems, locked) { if (locked) rawItems.map { it.publicCopy() } else rawItems }
    val ids = remember(publicItems) { publicItems.map { it.id }.toSet() }
    val selectedIds = if (locked) emptySet() else selected.intersect(ids)
    val selecting = selectedIds.isNotEmpty()
    val applied = if (locked) filters.copy(ai = AiFilter.ALL) else filters
    val currentQuery = if (locked) "" else query
    val today = now.atZone(zone).toLocalDate()
    val groups = remember(publicItems, applied, currentQuery, today, zone) {
        visibleGroups(publicItems, applied, currentQuery, today, zone)
    }
    val detail = publicItems.firstOrNull { it.id == detailId }
    LaunchedEffect(ids) {
        selected = selected.intersect(ids)
        if (detailId !in ids) detailId = null
    }
    BackHandler(selecting) { selected = emptySet() }
    val hasRecords = rawItems.isNotEmpty() || state.history?.unreadable == true
    val colors = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                    title = {
                        Text(if (selecting) pluralStringResource(R.plurals.tarot_history_selected, selectedIds.size, selectedIds.size)
                            else stringResource(R.string.tarot_history_title), fontWeight = FontWeight.SemiBold)
                    },
                    navigationIcon = {
                        IconButton(onClick = { if (selecting) selected = emptySet() else onBack() }) {
                            Icon(if (selecting) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack,
                                stringResource(if (selecting) R.string.close else R.string.back))
                        }
                    },
                    actions = {
                        if (!selecting) IconButton(onClick = { draft = applied }) {
                            Icon(Icons.Filled.FilterList, stringResource(R.string.tarot_history_filter),
                                tint = if (applied != TarotFilters()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            enabled = !locked && hasRecords && !state.deleting,
                            onClick = { confirmation = if (selecting) DeleteAction.SELECTED else DeleteAction.ALL }
                        ) {
                            Icon(Icons.Filled.DeleteSweep, stringResource(
                                if (selecting) R.string.delete else R.string.oracle_history_clear_all
                            ))
                        }
                    }
                )
                HorizontalDivider(color = colors.outlineVariant)
            }
        },
        floatingActionButton = {
            if (locked && hasRecords) HistoryRevealFab(onClick = onReveal)
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 16.dp)) {
            if (!selecting) OutlinedTextField(
                value = currentQuery,
                onValueChange = { if (!locked) query = it },
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerHigh,
                    unfocusedContainerColor = colors.surfaceContainerHigh,
                    disabledContainerColor = colors.surfaceContainerHigh,
                    unfocusedBorderColor = colors.outlineVariant,
                    disabledBorderColor = colors.outlineVariant,
                    disabledPlaceholderColor = colors.onSurfaceVariant,
                    disabledLeadingIconColor = colors.onSurfaceVariant
                ),
                enabled = !locked,
                singleLine = true,
                placeholder = { Text(stringResource(if (locked) R.string.tarot_history_locked_search else R.string.tarot_history_search)) },
                leadingIcon = { Icon(if (locked) Icons.Filled.Lock else Icons.Filled.Search, null) },
                trailingIcon = if (currentQuery.isNotEmpty()) ({
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, stringResource(R.string.tarot_history_clear_search))
                    }
                }) else null
            )
            if (state.deleteFailed) Text(stringResource(R.string.tarot_history_write_error), color = MaterialTheme.colorScheme.error)
            val readError = state.loadFailed || state.history?.unreadable == true
            if (readError) {
                Text(stringResource(R.string.tarot_history_read_error), Modifier.padding(top = 12.dp))
                TextButton(onClick = viewModel::reload) { Text(stringResource(R.string.tarot_history_retry)) }
            }
            when {
                state.history == null && !state.loadFailed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                groups.isEmpty() && (!readError || rawItems.isNotEmpty()) -> {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(if (hasRecords) Icons.Filled.Search else Icons.Filled.History, null,
                            Modifier.size(40.dp), tint = colors.primary)
                        Text(stringResource(if (hasRecords) R.string.tarot_history_no_match else R.string.tarot_history_empty),
                            Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(if (hasRecords) R.string.tarot_history_no_match_body else R.string.tarot_history_empty_body),
                            Modifier.padding(top = 8.dp, bottom = 8.dp),
                            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center)
                        if (hasRecords) TextButton(onClick = { filters = TarotFilters(); query = "" }) {
                            Text(stringResource(R.string.tarot_history_reset_search))
                        }
                    }
                }
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
                ) {
                    groups.forEach { (section, records) ->
                        item(key = section) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(section), style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                                HorizontalDivider(Modifier.weight(1f))
                                Text(pluralStringResource(R.plurals.tarot_history_count, records.size, records.size),
                                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                        items(records, key = { it.id }) { item ->
                            val local = item.drawnAt.atZone(zone)
                            val time = (if (local.toLocalDate() == today) timeFormat else dateTimeFormat).format(local)
                            val isSelected = item.id in selectedIds
                            val selectLabel = stringResource(R.string.tarot_history_select)
                            Card(
                                modifier = Modifier.fillMaxWidth()
                                    .semantics { if (selecting) this.selected = isSelected }
                                    .combinedClickable(
                                        onClick = {
                                            if (!currentLocked && selecting) selected =
                                                if (isSelected) selectedIds - item.id else selectedIds + item.id
                                            else detailId = item.id
                                        },
                                        onLongClickLabel = if (locked) null else selectLabel,
                                        onLongClick = if (locked) null else ({ if (!currentLocked) selected = selectedIds + item.id })
                                    ),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) colors.surfaceContainerHigh else colors.surfaceContainer
                                ),
                                border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outlineVariant)
                            ) {
                                TarotHistoryCardContent(item, viewModel.cards, time, locked, selecting, isSelected)
                            }
                        }
                    }
                }
            }
        }
    }
    draft?.let { value ->
        TarotFilterSheet(
            draft = if (locked) value.copy(ai = AiFilter.ALL) else value,
            locked = locked,
            onChange = { draft = it },
            onDismiss = { draft = null },
            onApply = { filters = if (currentLocked) value.copy(ai = AiFilter.ALL) else value; draft = null }
        )
    }
    detail?.let { item ->
        TarotHistoryDetails(item, viewModel.cards, zone, locked, onReveal, { detailId = null }) {
            if (!currentLocked) confirmation = DeleteAction.SINGLE
        }
    }
    confirmation?.takeUnless { locked }?.let { action ->
        val singleId = detail?.id
        val title = when (action) {
            DeleteAction.SINGLE -> stringResource(R.string.history_delete_title)
            DeleteAction.SELECTED -> pluralStringResource(R.plurals.tarot_history_confirm_selected, selectedIds.size, selectedIds.size)
            DeleteAction.ALL -> stringResource(R.string.oracle_history_clear_title)
        }
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text(title) },
            text = { Text(stringResource(if (action == DeleteAction.ALL) R.string.tarot_history_clear_body else R.string.tarot_history_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    if (!currentLocked && lifecycle.currentState == Lifecycle.State.RESUMED) {
                        when (action) {
                            DeleteAction.SINGLE -> if (singleId != null) viewModel.delete(setOf(singleId))
                            DeleteAction.SELECTED -> if (selectedIds.isNotEmpty()) viewModel.delete(selectedIds)
                            DeleteAction.ALL -> viewModel.delete(null)
                        }
                    }
                    confirmation = null
                }) { Text(stringResource(if (action == DeleteAction.ALL) R.string.oracle_history_clear_confirm else R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
