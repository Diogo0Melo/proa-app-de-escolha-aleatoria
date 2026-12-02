package com.ogos.apprandomizador.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.navigation.ModeCatalog
import com.ogos.apprandomizador.core.ui.navigation.ModeEntry

@Composable
fun BottomBar(
    slots: List<String?>,
    selectedId: String?,
    onEditSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onModeClick: ((String) -> Unit)? = null,
    onModesClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val dockShape = RoundedCornerShape(28.dp)
    BoxWithConstraints(modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        val margin = (maxWidth - 240.dp).coerceIn(0.dp, 32.dp) / 2
        val slotWidth = (maxWidth - margin * 2) / 5
        val centerSize = slotWidth.coerceAtMost(64.dp)
        Box(Modifier.fillMaxWidth().padding(horizontal = margin)) {
            Box(
                Modifier.matchParentSize()
                    .padding(top = 18.dp)
                    .shadow(3.dp, dockShape)
                    .background(colors.surfaceContainerHigh, dockShape)
                    .border(1.dp, colors.outlineVariant, dockShape)
            )
            Row(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(min = 94.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.Bottom
            ) {
                for (column in 0..4) {
                    val cell = Modifier.weight(1f)
                    if (column == 2) {
                        ModesButton(centerSize, selectedId == ModeCatalog.MODES_ID, onModesClick, cell)
                    } else {
                        val position = if (column < 2) column else column - 1
                        val mode = ModeCatalog.find(slots[position])
                        key(mode?.id ?: position) {
                            ShortcutButton(
                                mode = mode,
                                selected = mode != null && mode.id == selectedId,
                                onClick = {
                                    if (mode != null && onModeClick != null) onModeClick(mode.id)
                                    else onEditSlot(position)
                                },
                                onLongClick = if (mode != null) ({ onEditSlot(position) }) else null,
                                modifier = cell
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutButton(
    mode: ModeEntry?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(if (pressed) 80 else 120))
    val selectionScale by animateFloatAsState(if (selected) 1.08f else 1f, tween(200))
    val selection by animateFloatAsState(if (selected) 1f else 0f, tween(200))
    val tint by animateColorAsState(if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant, tween(200))
    Box(
        modifier.heightIn(min = 64.dp)
            .clip(RoundedCornerShape(17.dp))
            .semantics { this.selected = selected }
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(),
                role = if (mode == null) Role.Button else Role.Tab,
                onLongClickLabel = onLongClick?.let { stringResource(R.string.navigation_edit_shortcut) },
                onLongClick = onLongClick,
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.widthIn(max = 52.dp).fillMaxWidth().height(34.dp)
                    .drawBehind {
                        val radius = 17.dp.toPx()
                        if (mode == null) {
                            drawRoundRect(colors.outlineVariant, cornerRadius = CornerRadius(radius), style = Stroke(1.dp.toPx()))
                        } else {
                            drawRoundRect(colors.primaryContainer.copy(alpha = selection), cornerRadius = CornerRadius(radius))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val glyph = Modifier.size(24.dp).graphicsLayer {
                    scaleX = pressScale * selectionScale
                    scaleY = scaleX
                }
                if (mode == null) Icon(Icons.Filled.Add, null, glyph, tint)
                else CatalogModeIcon(mode, glyph, tint)
            }
            DockLabel(mode?.titleRes ?: R.string.navigation_add, selected, tint)
        }
    }
}

@Composable
private fun ModesButton(size: Dp, selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(if (pressed) 80 else 140))
    val halo by animateFloatAsState(if (selected) 0.38f else 0f, tween(220))
    val background by animateColorAsState(if (selected) colors.primary else colors.primaryContainer, tween(220))
    val foreground by animateColorAsState(if (selected) colors.onPrimary else colors.onPrimaryContainer, tween(220))
    val labelColor by animateColorAsState(if (selected) colors.primary else colors.onSurfaceVariant, tween(200))
    val action = if (onClick == null) Modifier else Modifier
        .semantics { this.selected = selected }
        .combinedClickable(interactionSource = interaction, indication = ripple(), role = Role.Tab, onClick = onClick)
    Column(
        modifier.then(action).padding(top = 6.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(size).graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.drawBehind {
                drawCircle(colors.primary.copy(alpha = halo), radius = this.size.minDimension / 2 + 3.dp.toPx(),
                    style = Stroke(2.dp.toPx()))
            }.shadow(5.dp, CircleShape).background(background, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_modes_catalog), null, Modifier.size(28.dp), foreground)
        }
        Spacer(Modifier.height(4.dp))
        DockLabel(R.string.modes, selected, labelColor)
    }
}

@Composable
private fun DockLabel(titleRes: Int, selected: Boolean, color: Color) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}
