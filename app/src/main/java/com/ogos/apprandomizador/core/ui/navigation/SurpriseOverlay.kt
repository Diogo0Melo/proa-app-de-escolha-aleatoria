package com.ogos.apprandomizador.core.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.surprise.domain.SurpriseDraw
import com.ogos.apprandomizador.core.ui.component.CatalogModeIcon
import com.ogos.apprandomizador.core.ui.voice.TickPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Leave clearance beyond the dock's largest 64 dp center button.
private val radialConnectorInset = 42.dp

internal data class SurpriseMenu(val anchor: Offset, val positions: List<Offset>, val diameter: Float) {
    val target: Offset get() = positions[positions.size / 2]
    fun contains(position: Offset) = (position - target).getDistance() <= diameter / 2f
}
internal data class SurpriseSpin(val origin: Offset, val draw: SurpriseDraw, val originDiameter: Float)

internal fun surpriseMenuAt(anchor: Offset, bounds: Rect, unit: Float): SurpriseMenu? {
    val horizontal = minOf(anchor.x - bounds.left, bounds.right - anchor.x)
    val vertical = anchor.y - bounds.top - 66 * unit
    val diameter = if (horizontal >= 148 * unit && vertical >= 128 * unit) 56 * unit else 48 * unit
    val radius = minOf(144 * unit, (horizontal - diameter / 2f - 4 * unit) / 0.8660254f, vertical)
    // Adjacent targets 30 degrees apart need disjoint touch areas and 8 dp clearance.
    if (radius >= (diameter + 8 * unit) / 0.5176381f) {
        val positions = (-2..2).map { slot ->
            val angle = Math.toRadians(slot * 30.0)
            anchor + Offset((sin(angle) * radius).toFloat(), (-cos(angle) * radius).toFloat())
        }
        if (positions.all { it.y + diameter / 2f <= bounds.bottom }) {
            return SurpriseMenu(anchor, positions, diameter)
        }
    }
    // Compact windows can still show the only implemented action when five slots do not fit.
    val compactRadius = minOf(100 * unit, vertical)
    if (horizontal < 28 * unit || compactRadius < (radialConnectorInset.value + 24 + 10) * unit) return null
    val target = anchor - Offset(0f, compactRadius)
    if (target.y + 24 * unit > bounds.bottom) return null
    return SurpriseMenu(anchor, listOf(target), 48 * unit)
}

@Composable
internal fun SurpriseOverlay(
    bounds: Rect,
    menu: SurpriseMenu?,
    focused: Boolean,
    spin: SurpriseSpin?,
    soundEnabled: Boolean,
    onSelect: () -> Boolean,
    onEnterWinner: (SurpriseSpin) -> Boolean,
    onHandoffFinished: (SurpriseSpin) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val tick = remember(context, soundEnabled) {
        if (soundEnabled) TickPlayer(context, R.raw.roleta_audio) else null
    }
    val landing = remember(context, soundEnabled) {
        if (soundEnabled) TickPlayer(context, R.raw.roleta_pouso) else null
    }
    DisposableEffect(tick, landing) {
        onDispose {
            tick?.release()
            landing?.release()
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val audioScope = rememberCoroutineScope()
    var whooshJob by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(lifecycle, soundEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) whooshJob?.cancel()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            whooshJob?.cancel()
        }
    }

    if (menu == null && spin == null) return
    Box(modifier.fillMaxSize()
        .pointerInput(Unit) {
            // The original pointer remains captured by Modos. Block additional touches.
            awaitPointerEventScope {
                while (true) awaitPointerEvent().changes.forEach { it.consume() }
            }
        }
    ) {
        if (spin != null) {
            SurpriseWheel(
                spin, bounds, tick, landing, soundEnabled,
                onWhoosh = { samples ->
                    whooshJob?.cancel()
                    audioScope.launch { playSurpriseWhoosh(samples) }.also { whooshJob = it }
                },
                onEnterWinner = onEnterWinner,
                onHandoffFinished = onHandoffFinished
            )
        } else if (menu != null) {
            SurpriseRadialMenu(menu, bounds, focused, onSelect)
        }
    }
}

@Composable
private fun BoxScope.SurpriseRadialMenu(menu: SurpriseMenu, bounds: Rect, focused: Boolean, onSelect: () -> Boolean) {
    val scrim = MaterialTheme.colorScheme.scrim
    val reveal = remember(menu) { Animatable(0f) }
    LaunchedEffect(menu) { reveal.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(scrim.copy(alpha = 0.28f * reveal.value))
    }
    RadialAction(
        anchor = menu.anchor - bounds.topLeft,
        center = menu.target - bounds.topLeft,
        diameterPx = menu.diameter,
        reveal = { reveal.value },
        focused = focused,
        iconRes = R.drawable.ic_modes_catalog,
        label = stringResource(R.string.navigation_surprise),
        boundsWidth = bounds.width,
        onSelect = onSelect
    )
}

@Composable
private fun BoxScope.RadialAction(
    anchor: Offset,
    center: Offset,
    diameterPx: Float,
    reveal: () -> Float,
    focused: Boolean,
    iconRes: Int,
    label: String,
    boundsWidth: Float,
    onSelect: () -> Boolean
) {
    val colors = MaterialTheme.colorScheme
    val focus by animateFloatAsState(if (focused) 1f else 0f, tween(130), label = "radialActionFocus")
    val diameter = with(LocalDensity.current) { diameterPx.toDp() }
    val delta = center - anchor
    Canvas(Modifier.fillMaxSize()) {
        val progress = reveal()
        val startFraction = radialConnectorInset.toPx() / delta.getDistance()
        if (progress <= startFraction) return@Canvas
        drawLine(
            color = lerp(lerp(colors.outline, colors.scrim, 0.25f), colors.primary, focus)
                .copy(alpha = progress),
            start = anchor + delta * startFraction,
            end = anchor + delta * progress,
            strokeWidth = (2f + focus).dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
        )
    }
    Box(
        Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset { (anchor + delta * reveal()).centeredOffset(diameterPx) }
            .size(diameter)
            .graphicsLayer { alpha = reveal(); scaleX = 0.82f + 0.18f * reveal(); scaleY = scaleX }
            .background(lerp(colors.surfaceContainerHigh, colors.primaryContainer, focus), CircleShape)
            .border(2.dp, lerp(colors.outlineVariant, colors.primary, focus), CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick { onSelect() }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(iconRes), null, Modifier.size(28.dp),
            lerp(colors.onSurface, colors.onPrimaryContainer, focus))
    }
    val labelWidth = with(LocalDensity.current) { boundsWidth.toDp() }.coerceAtMost(220.dp)
    val labelWidthPx = with(LocalDensity.current) { labelWidth.toPx() }
    val labelY = with(LocalDensity.current) { 64.dp.toPx() }
    Text(
        label,
        modifier = Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset {
            IntOffset((center.x - labelWidthPx / 2).coerceIn(0f, (boundsWidth - labelWidthPx).coerceAtLeast(0f)).roundToInt(), (center.y - labelY).coerceAtLeast(0f).roundToInt())
        }.width(labelWidth).graphicsLayer { alpha = ((reveal() - 0.8f) / 0.2f).coerceIn(0f, 1f) }.clearAndSetSemantics { }
            .background(colors.surfaceContainerHigh, RoundedCornerShape(50))
            .padding(vertical = 5.dp, horizontal = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = colors.onSurface
    )
}

@Composable
private fun SurpriseWheel(
    spin: SurpriseSpin,
    bounds: Rect,
    tick: TickPlayer?,
    landing: TickPlayer?,
    soundEnabled: Boolean,
    onWhoosh: (ShortArray) -> Job,
    onEnterWinner: (SurpriseSpin) -> Boolean,
    onHandoffFinished: (SurpriseSpin) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val enterWinner by rememberUpdatedState(onEnterWinner)
    val finishHandoff by rememberUpdatedState(onHandoffFinished)
    val startWhoosh by rememberUpdatedState(onWhoosh)
    val currentTick by rememberUpdatedState(tick)
    val currentLanding by rememberUpdatedState(landing)
    val playSound by rememberUpdatedState(soundEnabled)
    val travel = remember(spin) { Animatable(0f) }
    val rotation = remember(spin) { Animatable(0f) }
    val zoom = remember(spin) { Animatable(0f) }
    var revealed by remember(spin) { mutableStateOf(false) }
    val modes = remember(spin) { spin.draw.modeIds.map { requireNotNull(ModeCatalog.find(it)) } }
    val winner = modes[spin.draw.winnerIndex]
    LaunchedEffect(spin) {
        val whooshSamples = if (playSound) async { createSurpriseWhoosh() } else null
        currentTick?.play(volume = 0.42f)
        travel.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
        if (modes.size > 1) {
            val sweep = spin.draw.segmentSweep
            var lastSegment = 0
            rotation.animateTo(spin.draw.finalRotation, tween(1800, easing = LinearOutSlowInEasing)) {
                val segment = ((value + sweep / 2) / sweep).toInt()
                if (segment != lastSegment) {
                    currentTick?.play(volume = 0.42f)
                    lastSegment = segment
                }
            }
        }
        revealed = true
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        currentLanding?.play(volume = 0.65f)
        delay(520)
        val whoosh = if (playSound) whooshSamples?.await()?.let(startWhoosh) else null
        var handedOff = false
        try {
            handedOff = enterWinner(spin)
            if (handedOff) {
                haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                zoom.animateTo(1f, tween(380, easing = LinearEasing))
                finishHandoff(spin)
            }
        } finally {
            if (!handedOff) whoosh?.cancel()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()
        .graphicsLayer {
            val reveal = ((zoom.value - 0.55f) / 0.45f).coerceIn(0f, 1f)
            alpha = 1f - LinearOutSlowInEasing.transform(reveal)
        }
        .background(colors.scrim.copy(alpha = 0.28f + 0.48f * travel.value))) {
        val density = LocalDensity.current
        val showLabels = maxHeight >= 152.dp && maxWidth >= 96.dp
        val heightBudget = maxHeight - (if (showLabels) 100.dp else 8.dp)
        val maxDiameter = minOf(320.dp, maxWidth - 8.dp, heightBudget).coerceAtLeast(1.dp)
        val initialDiameter = minOf(with(density) { spin.originDiameter.toDp() }, maxWidth, maxHeight)
        val diameter = initialDiameter + (maxDiameter - initialDiameter) * travel.value
        val diameterPx = with(density) { diameter.toPx() }
        val endCenter = with(density) { Offset(maxWidth.toPx() / 2f, maxHeight.toPx() / 2f) }
        val origin = spin.origin - bounds.topLeft
        val center = origin + (endCenter - origin) * travel.value
        val segmentAlpha = ((travel.value - 0.28f) / 0.72f).coerceIn(0f, 1f)
        val step = spin.draw.segmentSweep
        val zoomProgress = FastOutSlowInEasing.transform(zoom.value)
        val labelAlpha = segmentAlpha * (1f - zoomProgress)
        val iconSize = minOf(30.dp, diameter / 7, diameter * 1.5f / modes.size)
        val iconPx = with(density) { iconSize.toPx() }
        val radius = diameterPx * 0.32f
        fun iconOffset(index: Int): Offset {
            val angle = Math.toRadians(spin.draw.segmentCenter(index, rotation.value % 360f).toDouble())
            return Offset((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat())
        }
        Box(
            Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset { center.centeredOffset(diameterPx) }.size(diameter)
                .graphicsLayer { alpha = 1f - zoomProgress }
                .shadow(minOf(12.dp, diameter / 12), CircleShape)
                .background(colors.primaryContainer, CircleShape)
                .border(minOf(2.dp, diameter / 24), colors.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val inset = minOf(4.dp.toPx(), size.minDimension * 0.07f)
                val wheelSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                val displayRotation = rotation.value % 360f
                modes.forEachIndexed { index, mode ->
                    val angle = spin.draw.segmentCenter(index, displayRotation) - step / 2
                    val base = if (revealed && index == spin.draw.winnerIndex) colors.primaryContainer
                        else lerp(colors.surfaceContainerHigh, mode.dockAccent, if (index % 2 == 0) 0.24f else 0.13f)
                    drawArc(base.copy(alpha = segmentAlpha), angle, step, true, topLeft, wheelSize)
                    if (modes.size > 1) {
                        val radians = Math.toRadians(angle.toDouble())
                        val radius = wheelSize.minDimension / 2
                        drawLine(colors.outlineVariant.copy(alpha = segmentAlpha), this.center,
                            this.center + Offset((cos(radians) * radius).toFloat(), (sin(radians) * radius).toFloat()), 1.dp.toPx())
                    }
                }
                if (revealed) {
                    drawArc(colors.primary, -90f - step / 2, step, false, topLeft, wheelSize, style = Stroke(minOf(3.dp.toPx(), size.minDimension * 0.04f)))
                }
                val pointer = Path().apply {
                    moveTo(size.width / 2 - minOf(8.dp.toPx(), size.minDimension * 0.065f), inset / 2)
                    lineTo(size.width / 2 + minOf(8.dp.toPx(), size.minDimension * 0.065f), inset / 2)
                    lineTo(size.width / 2, inset / 2 + minOf(15.dp.toPx(), size.minDimension * 0.10f))
                    close()
                }
                drawPath(pointer, colors.primary.copy(alpha = segmentAlpha))
            }
            modes.forEachIndexed { index, mode ->
                if (!revealed || index != spin.draw.winnerIndex) {
                    Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset {
                        (Offset(diameterPx / 2, diameterPx / 2) + iconOffset(index)).centeredOffset(iconPx)
                    }
                        .size(iconSize).graphicsLayer { alpha = segmentAlpha * if (revealed) 0.60f else 1f },
                        contentAlignment = Alignment.Center) {
                        CatalogModeIcon(mode, Modifier.fillMaxSize(), colors.onSurface)
                    }
                }
            }
            val hub = minOf(42.dp, diameter * (0.75f - 0.39f * travel.value))
            Box(Modifier.size(hub).background(colors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_modes_catalog), null, Modifier.size(minOf(28.dp, hub * 0.67f)), colors.onPrimaryContainer)
            }
        }
        if (revealed) {
            val winnerLabel = stringResource(winner.titleRes)
            if (showLabels) {
                Text(winnerLabel, modifier = Modifier.align(Alignment.TopCenter)
                    .absoluteOffset(y = (maxHeight / 2 - maxDiameter / 2 - 48.dp).coerceAtLeast(0.dp))
                    .graphicsLayer { alpha = labelAlpha }
                    .semantics { liveRegion = LiveRegionMode.Polite },
                    color = Color.White, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.navigation_surprise_result),
                    modifier = Modifier.align(Alignment.TopCenter)
                        .absoluteOffset(y = maxHeight / 2 + maxDiameter / 2 + 12.dp)
                        .graphicsLayer { alpha = labelAlpha },
                    color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
            val winnerStart = center + iconOffset(spin.draw.winnerIndex)
            val winnerCenter = winnerStart + (endCenter - winnerStart) * zoomProgress
            Box(Modifier.fillMaxSize().background(colors.primaryContainer.copy(alpha = zoomProgress)))
            val zoomIconSize = minOf(iconSize * 4, 112.dp)
            val zoomIconPx = with(density) { zoomIconSize.toPx() }
            val initialScale = iconSize / zoomIconSize
            Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset { winnerCenter.centeredOffset(zoomIconPx) }
                .size(zoomIconSize).graphicsLayer {
                    scaleX = initialScale + (1f - initialScale) * zoomProgress
                    scaleY = scaleX
                }.semantics {
                    if (!showLabels) {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = winnerLabel
                    }
                }, contentAlignment = Alignment.Center) {
                CatalogModeIcon(winner, Modifier.fillMaxSize(), colors.onPrimaryContainer)
            }
        }
    }
}

private fun Offset.centeredOffset(diameter: Float) = IntOffset(
    (x - diameter / 2).roundToInt(), (y - diameter / 2).roundToInt()
)
