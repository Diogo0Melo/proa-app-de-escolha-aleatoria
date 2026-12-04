package com.ogos.apprandomizador.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.navigation.ModeCatalog
import com.ogos.apprandomizador.core.ui.navigation.ModeEntry

@Composable
internal fun BottomBar(
    slots: List<String?>,
    selectedId: String?,
    onEditSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onModeClick: ((String) -> Unit)? = null,
    onModesClick: (() -> Unit)? = null,
    modesGesture: ModesGesture? = null,
    onModesPositioned: (Offset) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val modesLabel = stringResource(R.string.modes)
    val layoutDirection = LocalLayoutDirection.current
    val rotation = remember { Animatable(0f) }
    var previousSelectedId by remember { mutableStateOf(selectedId) }
    LaunchedEffect(selectedId) {
        val previousSlot = previousSelectedId?.let(slots::indexOf) ?: -1
        previousSelectedId = selectedId
        rotation.snapTo(0f)
        if (selectedId == ModeCatalog.MODES_ID && previousSlot >= 0) {
            val movingRight = (previousSlot < 2) == (layoutDirection == LayoutDirection.Ltr)
            rotation.animateTo(if (movingRight) 360f else -360f, tween(300))
        }
    }
    val labelHeight = with(density) {
        textMeasurer.measure(modesLabel, style = labelStyle, maxLines = 1, softWrap = false)
            .size.height.toDp()
    }
    BoxWithConstraints(modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        val margin = ((maxWidth - 280.dp) / 2).coerceIn(0.dp, 8.dp)
        val dockWidth = (maxWidth - margin * 2).coerceAtMost(480.dp)
        val edgePadding = 2.dp
        val innerWidth = (dockWidth - edgePadding * 2).coerceAtLeast(0.dp)
        val preferredCenter = if (dockWidth >= 400.dp) 64.dp else 56.dp
        val centerWidth = (innerWidth - 192.dp).coerceIn(48.dp, preferredCenter)
            .coerceAtMost(innerWidth / 5 + 16.dp)
        val sideWidth = ((innerWidth - centerWidth) / 2).coerceAtLeast(0.dp)
        // Single geometry source for the center slot, elevated button and border opening.
        // Both halves keep the same width while the active shortcut expands.
        val centerStart = edgePadding + sideWidth
        val lift = 22.dp
        val dockRadius = 16.dp
        val dockHeight = (centerWidth + labelHeight + 8.dp - lift)
            .coerceAtLeast(56.dp)
            .coerceAtLeast(labelHeight + 16.dp)

        Box(Modifier.align(Alignment.TopCenter).width(dockWidth).selectableGroup()) {
            Box(
                Modifier.matchParentSize()
                    .padding(top = lift)
                    .background(colors.surfaceContainerHigh, RoundedCornerShape(dockRadius))
                    .dockOutline(
                        color = colors.outlineVariant.copy(alpha = 0.85f),
                        centerStart = centerStart,
                        centerWidth = centerWidth,
                        cornerRadius = dockRadius
                    )
            )
            Row(
                Modifier.fillMaxWidth().padding(top = lift)
                    .padding(horizontal = edgePadding)
                    .heightIn(min = dockHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (side in 0..1) {
                    if (side == 1) Spacer(Modifier.width(centerWidth))
                    val first = side * 2
                    val firstMode = ModeCatalog.find(slots.getOrNull(first))
                    val secondMode = ModeCatalog.find(slots.getOrNull(first + 1))
                    val firstActive = firstMode != null && firstMode.id == selectedId
                    val secondActive = secondMode != null && secondMode.id == selectedId
                    val minCell = 48.dp.coerceAtMost(sideWidth / 2)
                    val targetFirstWidth = when {
                        firstActive -> sideWidth - minCell
                        secondActive -> minCell
                        else -> sideWidth / 2
                    }
                    val animatedFirstWidth by animateDpAsState(
                        targetFirstWidth, tween(200), label = "dockSlotWidth$side"
                    )
                    // Both cells share a fixed half of the dock; neither can move the center.
                    val firstWidth = animatedFirstWidth.coerceIn(minCell, sideWidth - minCell)
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        for (offset in 0..1) {
                            val position = first + offset
                            val mode = if (offset == 0) firstMode else secondMode
                            val active = if (offset == 0) firstActive else secondActive
                            val cellWidth = if (offset == 0) firstWidth else sideWidth - firstWidth
                            ShortcutButton(
                                mode = mode,
                                active = active,
                                iconFirst = side == 0,
                                cellWidth = cellWidth,
                                onClick = {
                                    if (mode != null && onModeClick != null) onModeClick(mode.id)
                                    else onEditSlot(position)
                                },
                                onLongClick = if (mode != null) ({ onEditSlot(position) }) else null,
                                modifier = if (offset == 0) Modifier.width(firstWidth) else Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            ModesButton(
                size = centerWidth,
                selected = selectedId == ModeCatalog.MODES_ID,
                iconRotation = { rotation.value },
                onClick = onModesClick,
                gesture = modesGesture,
                onPositioned = onModesPositioned,
                modifier = Modifier.align(Alignment.TopStart).offset(x = centerStart).width(centerWidth)
            )
        }
    }
}

// Match the outline opening to the center button so the stroke clears its label.
private fun Modifier.dockOutline(
    color: Color,
    centerStart: Dp,
    centerWidth: Dp,
    cornerRadius: Dp
): Modifier = drawBehind {
    val stroke = 1.dp.toPx()
    val inset = stroke / 2f
    val left = inset
    val top = inset
    val right = size.width - inset
    val bottom = size.height - inset
    if (right <= left || bottom <= top) return@drawBehind
    val radius = (cornerRadius.toPx() - inset)
        .coerceIn(0f, minOf(right - left, bottom - top) / 2f)
    val logicalCenter = centerStart.toPx() + centerWidth.toPx() / 2f
    val center = if (layoutDirection == LayoutDirection.Rtl) size.width - logicalCenter else logicalCenter
    val halfGap = centerWidth.toPx() / 2f + 3.dp.toPx()
    val gapStart = (center - halfGap).coerceIn(left + radius, right - radius)
    val gapEnd = (center + halfGap).coerceIn(gapStart, right - radius)

    // One continuous open path: top right, both ends, bottom, top left.
    // Do not close the path: that would draw a line across the center again.
    val outline = Path().apply {
        moveTo(gapEnd, top)
        lineTo(right - radius, top)
        arcTo(Rect(right - 2f * radius, top, right, top + 2f * radius), -90f, 90f, false)
        lineTo(right, bottom - radius)
        arcTo(Rect(right - 2f * radius, bottom - 2f * radius, right, bottom), 0f, 90f, false)
        lineTo(left + radius, bottom)
        arcTo(Rect(left, bottom - 2f * radius, left + 2f * radius, bottom), 90f, 90f, false)
        lineTo(left, top + radius)
        arcTo(Rect(left, top, left + 2f * radius, top + 2f * radius), 180f, 90f, false)
        lineTo(gapStart, top)
    }
    drawPath(outline, color, style = Stroke(width = stroke, cap = StrokeCap.Round))
}

@Composable
private fun ShortcutButton(
    mode: ModeEntry?,
    active: Boolean,
    iconFirst: Boolean,
    cellWidth: Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val accent = mode?.dockAccent ?: colors.outline
    val sway = remember { Animatable(0f) }
    var clickCount by remember { mutableIntStateOf(0) }
    val currentOnClick by rememberUpdatedState(onClick)
    LaunchedEffect(clickCount) {
        if (clickCount == 0) return@LaunchedEffect
        sway.snapTo(0f)
        sway.animateTo(0f, keyframes {
            durationMillis = 300
            (-14f) at 55
            12f at 125
            (-7f) at 195
            3f at 250
        })
        if (mode == null) currentOnClick()
    }
    val activeTint = lerp(accent, colors.onSurface, if (colors.surface.luminance() > 0.5f) 0.65f else 0.22f)
    val label = stringResource(mode?.titleRes ?: R.string.navigation_add)
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(if (pressed) 80 else 140), label = "dockPress")
    val fill by animateColorAsState(
        if (active) lerp(colors.surface, accent, 0.30f) else Color.Transparent,
        tween(180), label = "dockFill"
    )
    val tint by animateColorAsState(
        if (active) activeTint else colors.onSurfaceVariant, tween(180), label = "dockTint"
    )
    val pill = RoundedCornerShape(50)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val fullLabelWidth = with(density) {
        textMeasurer.measure(label, style = labelStyle, maxLines = 1, softWrap = false)
            .size.width.toDp()
    }
    val showLabel = active && mode != null && cellWidth - 37.dp >= fullLabelWidth.coerceAtMost(26.dp)
    val glyph: @Composable () -> Unit = {
        val iconModifier = Modifier.size(if (mode == null) 24.dp else 22.dp).graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
            rotationZ = sway.value
        }
        if (mode == null) Icon(Icons.Filled.Add, null, iconModifier, tint)
        else CatalogModeIcon(mode, iconModifier, tint)
    }
    val labelContent: @Composable (Modifier) -> Unit = { textModifier ->
        Text(
            text = label,
            color = tint,
            style = labelStyle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = textModifier
        )
    }

    val itemSize = if (mode == null) {
        Modifier.wrapContentWidth().size(48.dp)
    } else {
        Modifier.heightIn(min = 48.dp)
    }
    Box(
        modifier.then(itemSize)
            .clip(pill)
            .background(fill)
            .semantics {
                if (!showLabel) contentDescription = label
                if (mode != null) selected = active
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = if (mode == null) Role.Button else Role.Tab,
                onLongClickLabel = onLongClick?.let { stringResource(R.string.navigation_edit_shortcut) },
                onLongClick = onLongClick?.let { edit ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        edit()
                    }
                },
                hapticFeedbackEnabled = false,
                onClick = {
                    clickCount++
                    haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    if (mode != null) onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (mode == null) {
            glyph()
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!showLabel || iconFirst) glyph()
                if (showLabel) {
                    labelContent(Modifier.weight(1f, fill = false))
                    if (!iconFirst) glyph()
                }
            }
        }
    }
}

@Composable
private fun ModesButton(
    size: Dp,
    selected: Boolean,
    iconRotation: () -> Float,
    onClick: (() -> Unit)?,
    gesture: ModesGesture?,
    onPositioned: (Offset) -> Unit,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var gesturePressed by remember { mutableStateOf(false) }
    val isPressed = pressed || gesturePressed
    val scale by animateFloatAsState(if (isPressed) 0.94f else 1f, tween(if (isPressed) 80 else 160), label = "modesPress")
    val elevation by animateDpAsState(if (selected) 7.dp else 3.dp, tween(200), label = "modesElevation")
    val labelColor by animateColorAsState(
        if (selected) colors.secondary else colors.onSurfaceVariant, tween(200), label = "modesLabel"
    )
    val ringColor by animateColorAsState(
        if (selected) colors.secondary.copy(alpha = 0.9f) else colors.outlineVariant,
        tween(200), label = "modesRing"
    )
    val diamond = RoundedCornerShape(12.dp)
    val glowAlpha by animateFloatAsState(
        if (selected) 0.24f else 0f, tween(220), label = "modesGlow"
    )
    // Use a stable light/dark foreground for the whole gradient and preserve
    // contrast even when a theme has very bright accent colors.
    val glyphTint = if (colors.primaryContainer.luminance() < 0.179f) Color.White else Color.Black
    val gradientTop by animateColorAsState(
        centerGradientStop(lerp(colors.primaryContainer, colors.primary, if (selected) 0.62f else 0.42f), glyphTint),
        tween(220), label = "modesGradientTop"
    )
    val gradientMiddle by animateColorAsState(
        centerGradientStop(lerp(colors.primaryContainer, colors.secondaryContainer, if (selected) 0.22f else 0.12f), glyphTint),
        tween(220), label = "modesGradientMiddle"
    )
    val gradientBottom by animateColorAsState(
        centerGradientStop(lerp(colors.secondaryContainer, colors.secondary, if (selected) 0.72f else 0.45f), glyphTint),
        tween(220), label = "modesGradientBottom"
    )
    val haptics = LocalHapticFeedback.current
    val currentClick by rememberUpdatedState(onClick)
    val currentGesture by rememberUpdatedState(gesture)
    val currentPositioned by rememberUpdatedState(onPositioned)
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val quickActionsLabel = stringResource(R.string.navigation_quick_actions)
    val glyphCenterY = with(LocalDensity.current) { size.toPx() / 2f }
    fun rootPosition(local: Offset): Offset? = coordinates?.takeIf { it.isAttached }?.localToRoot(local)
    fun reportAnchor() {
        val layout = coordinates?.takeIf { it.isAttached } ?: return
        rootPosition(Offset(layout.size.width / 2f, glyphCenterY))?.let(currentPositioned)
    }
    fun click() {
        haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
        currentClick?.invoke()
    }
    val action = when {
        onClick == null -> Modifier
        gesture == null -> Modifier.semantics { this.selected = selected }
            .combinedClickable(interactionSource = interaction, indication = null, role = Role.Tab) { click() }
        else -> Modifier
            .onGloballyPositioned { coordinates = it; reportAnchor() }
            .semantics(mergeDescendants = true) {
                this.selected = selected
                role = Role.Tab
                this.onClick { click(); true }
                this.onLongClick(label = quickActionsLabel) {
                    reportAnchor()
                    currentGesture?.accessible?.invoke() == true
                }
            }
            .onKeyEvent { event ->
                if (event.key == Key.Enter || event.key == Key.Spacebar || event.key == Key.DirectionCenter) {
                    if (event.type == KeyEventType.KeyUp) click()
                    true
                } else false
            }
            .focusable()
            .modesGesture(
                onClick = { click() },
                onPressed = { gesturePressed = it },
                onOpen = { reportAnchor(); currentGesture?.open?.invoke() == true },
                onMove = { position -> rootPosition(position)?.let { currentGesture?.move?.invoke(it) } },
                onRelease = { position ->
                    val root = rootPosition(position)
                    if (root == null) currentGesture?.cancel?.invoke() else currentGesture?.release?.invoke(root)
                },
                onCancel = { currentGesture?.cancel?.invoke() }
            )
    }
    Column(
        modifier.padding(bottom = 4.dp).then(action),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(size).drawBehind {
                if (glowAlpha > 0f && this.size.minDimension > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.secondary.copy(alpha = glowAlpha), Color.Transparent),
                            center = center,
                            radius = this.size.minDimension * 0.64f
                        ),
                        radius = this.size.minDimension * 0.64f
                    )
                }
            }.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(size * 0.72f).rotate(45f)
                    .shadow(elevation, diamond, ambientColor = colors.primary, spotColor = colors.secondary)
                    .background(
                        Brush.linearGradient(
                            0f to gradientTop,
                            0.52f to gradientMiddle,
                            1f to gradientBottom
                        ), diamond
                    )
                    .border(1.dp, ringColor, diamond)
            )
            Icon(
                painterResource(R.drawable.ic_modes_catalog), null,
                Modifier.size(26.dp.coerceAtMost(size * 0.48f)).graphicsLayer {
                    rotationZ = iconRotation()
                },
                glyphTint
            )
        }
        Text(
            stringResource(R.string.modes),
            color = labelColor,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// Keep the gradient within a readable luminance range for its foreground.
// This runs only when the target colors change, not as an infinite animation.
private fun centerGradientStop(color: Color, foreground: Color): Color {
    val darken = foreground == Color.White
    val contrastBackground = if (darken) Color.Black else Color.White
    fun readable(value: Color): Boolean {
        val luminance = value.luminance()
        return if (darken) luminance <= 0.183f else luminance >= 0.175f
    }
    if (readable(color)) return color
    var low = 0f
    var high = 1f
    repeat(8) {
        val mid = (low + high) / 2f
        if (readable(lerp(color, contrastBackground, mid))) high = mid else low = mid
    }
    return lerp(color, contrastBackground, high)
}
