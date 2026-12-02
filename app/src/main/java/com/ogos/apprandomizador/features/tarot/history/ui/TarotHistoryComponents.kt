package com.ogos.apprandomizador.features.tarot.history.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.outcome.StoredTarotCard
import com.ogos.apprandomizador.core.outcome.StoredTarotReading
import com.ogos.apprandomizador.core.ui.component.HistoryDetailActions
import com.ogos.apprandomizador.core.ui.component.LockedHistoryStrip
import com.ogos.apprandomizador.features.tarot.domain.TarotCard
import com.ogos.apprandomizador.features.tarot.domain.TarotCardAssets
import com.ogos.apprandomizador.features.tarot.history.domain.TarotHistoryItem
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val fullDate = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", Locale.forLanguageTag("pt-BR"))
private val positions = listOf(R.string.tarot_position_past, R.string.tarot_position_present, R.string.tarot_position_future)

private fun TarotHistoryItem.typeLabel() =
    if (outcome.cards.size == 1) R.string.tarot_history_one_short else R.string.tarot_history_three_short

@Composable
internal fun TarotHistoryCardContent(
    item: TarotHistoryItem,
    cards: Map<String, TarotCard>,
    time: String,
    locked: Boolean,
    selecting: Boolean,
    selected: Boolean
) {
    val outcome = item.outcome
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tarot_history_metadata, stringResource(item.typeLabel()), time),
                Modifier.weight(1f),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium
            )
            if (selecting) {
                Checkbox(selected, onCheckedChange = null)
            } else if (!locked && outcome.aiReading != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, Modifier.size(16.dp), tint = colors.tertiary)
                    Text(
                        stringResource(R.string.oracle_history_ai_badge),
                        color = colors.tertiary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        if (outcome.cards.size == 1) {
            val card = outcome.cards.single()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TarotThumbnail(card, Modifier.width(46.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TarotHistoryQuestion(outcome.question, locked)
                    TarotCardName(card, cards, highlight = true)
                }
                if (!selecting) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
            }
        } else {
            TarotHistoryQuestion(outcome.question, locked)
            TarotCards(item, cards, false)
            if (!selecting) Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                Modifier.align(Alignment.End).size(18.dp), tint = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TarotHistoryQuestion(question: String?, locked: Boolean) {
    if (locked) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val color = MaterialTheme.colorScheme.onSurfaceVariant
            Icon(Icons.Filled.Lock, null, Modifier.size(16.dp), tint = color)
            Text(stringResource(R.string.tarot_history_locked_question), color = color,
                style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        Text(
            question ?: stringResource(R.string.tarot_history_no_question),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TarotCards(item: TarotHistoryItem, cards: Map<String, TarotCard>, large: Boolean) {
    val drawn = item.outcome.cards
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        drawn.forEachIndexed { index, card ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TarotThumbnail(card, Modifier.width(if (large) 80.dp else 50.dp))
                if (drawn.size == 3) {
                    Text(stringResource(positions[index]), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                TarotCardName(card, cards)
            }
        }
    }
}

@Composable
private fun TarotThumbnail(card: StoredTarotCard, modifier: Modifier) {
    val path = TarotCardAssets.assetPathFor(card.cardId)
    var failed by remember(path) { mutableStateOf(false) }
    Box(modifier.aspectRatio(424f / 632f), contentAlignment = Alignment.Center) {
        if (path == null || failed) {
            Icon(Icons.Filled.ImageNotSupported, stringResource(R.string.tarot_history_unknown))
        } else {
            AsyncImage(
                model = "file:///android_asset/$path",
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().rotate(if (card.reversed) 180f else 0f),
                onError = { failed = true }
            )
        }
    }
}

@Composable
private fun TarotCardName(card: StoredTarotCard, cards: Map<String, TarotCard>, highlight: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Text(
        cards[card.cardId]?.name ?: stringResource(R.string.tarot_history_unknown),
        textAlign = if (highlight) TextAlign.Start else TextAlign.Center,
        color = if (highlight) colors.primary else colors.onSurface,
        style = MaterialTheme.typography.bodySmall
    )
    if (card.reversed) Text(stringResource(R.string.tarot_reversed),
        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TarotHistoryDetails(
    item: TarotHistoryItem,
    cards: Map<String, TarotCard>,
    zone: ZoneId,
    locked: Boolean,
    onReveal: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(50), color = colors.secondaryContainer) {
                    Text(
                        stringResource(item.typeLabel()),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSecondaryContainer
                    )
                }
                Text(
                    fullDate.format(item.drawnAt.atZone(zone)),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (!locked) {
                TarotDetailPanel {
                    Text(
                        item.outcome.question?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.tarot_history_no_question),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            TarotCards(item, cards, true)
            if (locked) {
                LockedHistoryStrip(onClick = onReveal)
            } else {
                ReadingSnapshot(R.string.tarot_history_offline, item.outcome.offlineReading)
                item.outcome.aiReading?.let { ReadingSnapshot(R.string.oracle_history_ai_label, it.reading, it.model) }
                Text(
                    stringResource(R.string.tarot_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            HistoryDetailActions(
                onClose = onDismiss,
                onDelete = onDelete,
                deleteEnabled = !locked
            )
        }
    }
}

@Composable
private fun TarotDetailPanel(
    accent: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = accent?.let { lerp(colors.surfaceContainer, it, 0.07f) } ?: colors.surfaceContainer
        ),
        border = BorderStroke(
            1.dp, accent?.let { lerp(colors.outlineVariant, it, 0.35f) } ?: colors.outlineVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun ReadingSnapshot(label: Int, reading: StoredTarotReading, model: String? = null) {
    val colors = MaterialTheme.colorScheme
    val isAiReading = label == R.string.oracle_history_ai_label
    TarotDetailPanel(accent = if (isAiReading) colors.tertiary else null) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isAiReading) Icon(Icons.Filled.AutoAwesome, null, Modifier.size(20.dp), tint = colors.tertiary)
            Text(
                stringResource(label), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isAiReading) colors.tertiary else colors.onSurface
            )
        }
        if (model != null) Text(stringResource(R.string.tarot_history_model, model), style = MaterialTheme.typography.labelMedium)
        reading.title?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
        reading.opening?.let { Text(it) }
        if (reading.summary.isNotEmpty()) Text(reading.summary)
        reading.sections.forEach { section ->
            val position = when (section.position) {
                "PAST" -> R.string.tarot_position_past
                "PRESENT" -> R.string.tarot_position_present
                "FUTURE" -> R.string.tarot_position_future
                else -> null
            }
            val title = if (position == null) section.title else
                stringResource(R.string.tarot_history_metadata, stringResource(position), section.title)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(section.text)
            }
        }
        reading.guidance?.let { Text(it) }
        reading.synthesis?.let { Text(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TarotFilterSheet(
    draft: TarotFilters,
    locked: Boolean,
    onChange: (TarotFilters) -> Unit,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.tarot_history_filter),
                    Modifier.padding(bottom = 8.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FilterGroup(R.string.tarot_history_type, DrawType.entries,
                    listOf(R.string.tarot_history_all_types, R.string.tarot_history_one, R.string.tarot_history_three), draft.type) {
                    onChange(draft.copy(type = it))
                }
                if (!locked) {
                    HorizontalDivider()
                    FilterGroup(R.string.tarot_history_ai, AiFilter.entries,
                        listOf(R.string.tarot_history_all_ai, R.string.tarot_history_with_ai, R.string.tarot_history_without_ai), draft.ai) {
                        onChange(draft.copy(ai = it))
                    }
                }
                HorizontalDivider()
                FilterGroup(R.string.tarot_history_period, Period.entries,
                    listOf(R.string.tarot_history_all_time, R.string.oracle_history_section_today,
                        R.string.tarot_history_week, R.string.tarot_history_month), draft.period) {
                    onChange(draft.copy(period = it))
                }
            }
            HorizontalDivider()
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { onChange(TarotFilters()) }) { Text(stringResource(R.string.tarot_history_reset_filters)) }
                Button(onClick = onApply) { Text(stringResource(R.string.tarot_history_apply)) }
            }
        }
    }
}

@Composable
private fun <T> FilterGroup(label: Int, values: List<T>, labels: List<Int>, selection: T, onSelect: (T) -> Unit) {
    Column(Modifier.selectableGroup().padding(vertical = 8.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        values.forEachIndexed { index, value ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(selected = selection == value, onClick = { onSelect(value) }, role = Role.RadioButton),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RadioButton(selected = selection == value, onClick = null)
                Text(stringResource(labels[index]))
            }
        }
    }
}
