package com.ogos.apprandomizador.features.randomize.ui

import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.core.ui.voice.TickPlayer
import com.ogos.apprandomizador.features.randomize.domain.SpinTarget
import com.ogos.apprandomizador.features.randomize.ui.component.RouletteWheel
import kotlinx.coroutines.launch

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun RandomizeViewRoute(
    itemID: Long,
    viewModel: RandomizeViewModel,
    soundEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tickPlayer = remember(context.applicationContext) {
        TickPlayer(context.applicationContext, R.raw.roleta_audio)
    }
    val landingPlayer = remember(context.applicationContext) {
        TickPlayer(context.applicationContext, R.raw.roleta_pouso)
    }
    DisposableEffect(tickPlayer) {
        onDispose { tickPlayer.release() }
    }
    DisposableEffect(landingPlayer) {
        onDispose { landingPlayer.release() }
    }
    val currentSoundEnabled by rememberUpdatedState(soundEnabled)
    val isSpinning by viewModel.isSpinning.collectAsState()
    val isDragging by viewModel.isInteracting.collectAsState()
    com.ogos.apprandomizador.features.randomize.ui.component.UsageWriteFailure(viewModel)
    val itemList by viewModel.currentItemList.collectAsState()
    val spinTarget by viewModel.spinTarget.collectAsState()
    val onPerformRoll = { viewModel.performRoll() }
    LaunchedEffect(itemID) {
        viewModel.setCurrentItem(itemID)
    }
    val onSlotCrossed: ((Float) -> Unit)? = if ((isSpinning || isDragging) && soundEnabled) {
        { pitch -> tickPlayer.play(volume = 1f, pitch = pitch) }
    } else {
        null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, tickPlayer, landingPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    tickPlayer.pause()
                    landingPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    tickPlayer.resume()
                    landingPlayer.resume()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    RandomizeViewMain(
        itemList = itemList,
        spinTarget = spinTarget,
        onPerformRoll = onPerformRoll,
        nextShuffleSeed = {
            if (viewModel.isSpinning.value || viewModel.isInteracting.value || viewModel.spinTarget.value != null) null
            else viewModel.nextShuffleSeed()
        },
        onShuffleSound = { if (currentSoundEnabled) tickPlayer.play(volume = 0.75f, pitch = 1.15f) },
        onToggleCenter = { index -> viewModel.toggleCenterItem(index) },
        onReset = { viewModel.resetDisabledItems() },
        onSpinFinished = { viewModel.finishSpin() },
        onSlotCrossed = onSlotCrossed,
        onLanded = { if (currentSoundEnabled) landingPlayer.play(volume = 1f) },
        onDraggingChanged = { viewModel.setInteracting(it) },
        isSpinning = isSpinning,
        isDragging = isDragging,
        modifier = modifier
    )
}

@Composable
fun RandomizeViewMain(
    itemList: ItemList,
    spinTarget: SpinTarget?,
    onPerformRoll: () -> Unit,
    onToggleCenter: (Int) -> Unit,
    onReset: () -> Unit,
    onSpinFinished: () -> Unit,
    onSlotCrossed: ((Float) -> Unit)?,
    onLanded: (() -> Unit)? = null,
    onDraggingChanged: (Boolean) -> Unit = {},
    isSpinning: Boolean,
    isDragging: Boolean = false,
    nextShuffleSeed: () -> ByteArray?,
    modifier: Modifier = Modifier,
    onShuffleSound: () -> Unit = {}
) {
    // Activation changes do not reset the visual order; structural edits do.
    key(itemList.id, itemList.items.map { it.copy(enabled = true) }) {
        val slots = remember(itemList.items) { buildDisplaySequence(itemList.items) }
        var slotOrder by remember { mutableStateOf(slots.indices.toList()) }
        var previousSlotOrder by remember { mutableStateOf(slotOrder) }
        var isShuffling by remember { mutableStateOf(false) }
        val shuffleMotion = remember { Animatable(1f) }
        val scope = rememberCoroutineScope()
        val haptics = LocalHapticFeedback.current
        val displayItems = remember(slots, slotOrder) { slotOrder.map { slots[it] } }
        val shuffleOffsets = remember(slotOrder, previousSlotOrder) {
            calculateShuffleOffsets(previousSlotOrder, slotOrder)
        }
        var centerSlotIndex by remember { mutableIntStateOf(0) }
        var hasLandedResult by remember { mutableStateOf(false) }
        val safeCenterIndex = displayItems.getOrNull(centerSlotIndex)?.itemIndex ?: 0
        val centerItem = itemList.items.getOrNull(safeCenterIndex)
        val centerIsDisabled = centerItem?.enabled == false
        val centerActionLabel = stringResource(if (centerIsDisabled) R.string.roulette_activate else R.string.disable)
        val busy = isSpinning || isDragging || isShuffling || spinTarget != null
        val canToggleCenter = !busy && centerItem != null &&
            (centerIsDisabled || itemList.canDisable(safeCenterIndex))
        val canReset = !busy && itemList.items.any { !it.enabled }
        val canShuffle = !busy && itemList.enabledItems.size >= 2

        Column(modifier = modifier.fillMaxSize()) {
            RandomizeViewContent(
                displayItems = displayItems,
                shuffleOffsets = shuffleOffsets,
                shuffleFraction = { shuffleMotion.value },
                isShuffling = { isShuffling },
                hasLandedResult = hasLandedResult,
                spinTarget = spinTarget,
                uses = itemList.uses,
                isSpinning = isSpinning,
                isDragging = isDragging,
                onSpinFinished = {
                    hasLandedResult = true
                    onSpinFinished()
                },
                onSlotCrossed = onSlotCrossed,
                onLanded = onLanded,
                onCenterSlotChanged = { centerSlotIndex = it },
                onDraggingChanged = onDraggingChanged,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            RandomizeViewBottomBar(
                onPerformRoll = { if (!isShuffling) onPerformRoll() },
                onShuffle = shuffle@{
                    if (canShuffle && !isShuffling) {
                        val seed = nextShuffleSeed() ?: return@shuffle
                        isShuffling = true
                        val shuffled = shuffleDisplayOrder(slotOrder, slots, seed)
                        haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onShuffleSound()
                        scope.launch {
                            try {
                                shuffleMotion.snapTo(0f)
                                previousSlotOrder = slotOrder
                                slotOrder = shuffled
                                hasLandedResult = false
                                shuffleMotion.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
                            } finally {
                                isShuffling = false
                            }
                        }
                    }
                },
                canShuffle = canShuffle,
                onToggleCenter = { if (!isShuffling) onToggleCenter(safeCenterIndex) },
                onReset = { if (!isShuffling) onReset() },
                centerActionLabel = centerActionLabel,
                centerActionIsActivate = centerIsDisabled,
                canToggleCenter = canToggleCenter,
                canReset = canReset,
                canRoll = !busy && itemList.enabledItems.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RandomizeViewContent(
    displayItems: List<DisplaySlot>,
    shuffleOffsets: List<Int>,
    shuffleFraction: () -> Float,
    isShuffling: () -> Boolean,
    hasLandedResult: Boolean,
    spinTarget: SpinTarget?,
    uses: Int,
    isSpinning: Boolean,
    isDragging: Boolean,
    onSpinFinished: () -> Unit,
    onSlotCrossed: ((Float) -> Unit)?,
    onLanded: (() -> Unit)? = null,
    onCenterSlotChanged: (Int) -> Unit = {},
    onDraggingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            RouletteWheel(
                items = displayItems,
                spinTarget = spinTarget,
                centerHighlighted = isSpinning || isDragging || uses > 0 || hasLandedResult,
                canDrag = { !isSpinning && !isShuffling() && spinTarget == null },
                isShuffling = isShuffling(),
                shuffleOffsets = shuffleOffsets,
                shuffleFraction = shuffleFraction,
                onSpinFinished = onSpinFinished,
                onSlotCrossed = onSlotCrossed,
                onLanded = onLanded,
                onCenterChanged = onCenterSlotChanged,
                onDraggingChanged = onDraggingChanged,
                modifier = Modifier.fillMaxSize()
            )

            if (displayItems.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        Modifier
                            .size(width = 12.dp, height = 2.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                    )
                    Box(
                        Modifier
                            .size(width = 12.dp, height = 2.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                    )
                }
            }
        }
    }
}
@Composable
private fun RandomizeViewBottomBar(
    onPerformRoll: () -> Unit,
    onShuffle: () -> Unit,
    canShuffle: Boolean,
    canRoll: Boolean,
    onToggleCenter: () -> Unit,
    onReset: () -> Unit,
    centerActionLabel: String,
    centerActionIsActivate: Boolean,
    canToggleCenter: Boolean,
    canReset: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPerformRoll,
                    enabled = canRoll,
                    shape = CircleShape.copy(topEnd = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.roll), fontWeight = FontWeight.Bold)
                }
                val shuffleInteraction = remember { MutableInteractionSource() }
                val shufflePressed by shuffleInteraction.collectIsPressedAsState()
                val shuffleIconScale by animateFloatAsState(
                    targetValue = if (shufflePressed) 0.92f else 1f,
                    animationSpec = tween(if (shufflePressed) 80 else 140),
                    label = "shuffleIconPressScale"
                )
                Button(
                    onClick = onShuffle,
                    enabled = canShuffle,
                    shape = CircleShape.copy(topStart = CornerSize(0.dp), bottomStart = CornerSize(0.dp)),
                    interactionSource = shuffleInteraction,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.width(56.dp).heightIn(min = 48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.roulette_shuffle),
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            scaleX = shuffleIconScale
                            scaleY = shuffleIconScale
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleCenter,
                    enabled = canToggleCenter,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (centerActionIsActivate) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(centerActionLabel, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onReset,
                    enabled = canReset,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.reset), maxLines = 1)
                }
            }
        }
    }
}

@Preview(showSystemUi = true, showBackground = true)
@Composable
private fun RandomizeViewPreview() {
    RandomizeViewMain(
        itemList = ItemList(
            id = 1L,
            items = listOf(
                RaffleItem("Alpha", 0xFF9D4EDD),
                RaffleItem("Beta", 0xFF4CAF50),
                RaffleItem("Gamma", 0xFFD6E024, enabled = false),
                RaffleItem("Delta", 0xFFD27024),
            ),
            createdAt = java.time.Instant.EPOCH,
        ),
        spinTarget = null,
        onPerformRoll = { },
        nextShuffleSeed = { ByteArray(32) },
        onToggleCenter = { },
        onReset = { },
        onSpinFinished = { },
        onSlotCrossed = null,
        isSpinning = false,
        modifier = Modifier
    )
}
