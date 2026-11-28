package com.ogos.apprandomizador.features.randomize.ui

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.entropy.shuffleStreamFrom
import com.ogos.apprandomizador.core.entropy.uniformInt
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.core.ui.voice.TickPlayer
import com.ogos.apprandomizador.features.randomize.domain.SpinTarget
import com.ogos.apprandomizador.features.randomize.ui.component.RouletteWheel

/**
 * A display sequence frozen right after a spin landed, paired with the list id
 * it was built from — keeps the winner centered until the next spin or list switch.
 */
private data class LockedDisplaySequence(
    val listId: Long,
    val sequence: List<DisplaySlot>,
)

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
    val itemList by viewModel.currentItemList.collectAsState()
    val spinTarget by viewModel.spinTarget.collectAsState()
    val color = MaterialTheme.colorScheme.primary.toArgb().toLong()
    val onPerformRoll = { viewModel.performRoll() }
    LaunchedEffect(itemID) {
        viewModel.setCurrentItem(itemID)
    }
    LaunchedEffect(color) {
        if (viewModel.currentItemList.value.uses == 0) {
            viewModel.defaultText(defaultString = context.getString(R.string.default_shuffle_text), color = color)
        }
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
    modifier: Modifier = Modifier
) {
    var centerItemIndex by remember(itemList.id) { mutableIntStateOf(0) }
    val safeCenterIndex = centerItemIndex.takeIf { it in itemList.items.indices } ?: 0
    val centerItem = itemList.items.getOrNull(safeCenterIndex)
    val centerIsDisabled = centerItem?.enabled == false
    val centerActionLabel = if (centerIsDisabled) {
        stringResource(R.string.roulette_activate)
    } else {
        stringResource(R.string.disable)
    }
    val canToggleCenter = !isSpinning && !isDragging && centerItem != null &&
        (centerIsDisabled || itemList.canDisable(safeCenterIndex))
    val canReset = !isSpinning && !isDragging && itemList.items.any { !it.enabled }

    Column(modifier = modifier.fillMaxSize()) {

        RandomizeViewContent(
            listId = itemList.id,
            items = itemList.items,
            spinTarget = spinTarget,
            uses = itemList.uses,
            isSpinning = isSpinning,
            isDragging = isDragging,
            onSpinFinished = onSpinFinished,
            onSlotCrossed = onSlotCrossed,
            onLanded = onLanded,
            onCenterItemChanged = { centerItemIndex = it },
            onDraggingChanged = onDraggingChanged,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        RandomizeViewBottomBar(
            onPerformRoll = onPerformRoll,
            onToggleCenter = { onToggleCenter(safeCenterIndex) },
            onReset = onReset,
            centerActionLabel = centerActionLabel,
            centerActionIsActivate = centerIsDisabled,
            canToggleCenter = canToggleCenter,
            canReset = canReset,
            isSpinning = isSpinning,
            isDragging = isDragging,
            modifier = Modifier
                .fillMaxWidth()
        )
    }
}

@Composable
fun RandomizeViewContent(
    listId: Long,
    items: List<RaffleItem>,
    spinTarget: SpinTarget?,
    uses: Int,
    isSpinning: Boolean,
    isDragging: Boolean,
    onSpinFinished: () -> Unit,
    onSlotCrossed: ((Float) -> Unit)?,
    onLanded: (() -> Unit)? = null,
    onCenterItemChanged: (Int) -> Unit = {},
    onDraggingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // Sequence for the active spin. Keyed only by requestId so items
        // changes during the animation do not rebuild the animated sequence.
        val spinSequence = remember(spinTarget?.requestId) {
            val target = spinTarget
            if (target != null) {
                val stream = shuffleStreamFrom(target.shuffleSeed)
                buildDisplaySequence(items) { bound ->
                    stream.uniformInt(bound)
                }
            } else {
                emptyList()
            }
        }

        // Idle sequence rebuilt when the real list changes.
        val idleSequence = remember(items) {
            buildDisplaySequence(items)
        }

        // Lock the landed sequence after the spin finishes so the winner stays centered.
        var lockedSequence by remember(listId) { mutableStateOf<LockedDisplaySequence?>(null) }
        val locked = lockedSequence
        val lockedMatches = locked != null &&
            locked.listId == listId &&
            locked.sequence.all { it.itemIndex in items.indices }

        val displayItems = when {
            spinTarget != null -> spinSequence.ifEmpty { idleSequence }
            lockedMatches -> locked.sequence.map { slot ->
                DisplaySlot(slot.itemIndex, items[slot.itemIndex])
            }
            else -> idleSequence
        }

        val hasLandedResult = lockedMatches

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            RouletteWheel(
                items = displayItems,
                spinTarget = spinTarget,
                centerHighlighted = isSpinning || isDragging || uses > 0 || hasLandedResult,
                canDrag = !isSpinning && spinTarget == null,
                onSpinFinished = {
                    if (spinTarget != null && displayItems.isNotEmpty()) {
                        lockedSequence = LockedDisplaySequence(
                            listId = listId,
                            sequence = displayItems,
                        )
                    }
                    onSpinFinished()
                },
                onSlotCrossed = onSlotCrossed,
                onLanded = onLanded,
                onCenterChanged = { slotIdx ->
                    val realIndex = displayItems.getOrNull(slotIdx)?.itemIndex ?: 0
                    onCenterItemChanged(realIndex)
                },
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
fun RandomizeViewBottomBar(
    onPerformRoll: () -> Unit,
    onToggleCenter: () -> Unit,
    onReset: () -> Unit,
    centerActionLabel: String,
    centerActionIsActivate: Boolean,
    canToggleCenter: Boolean,
    canReset: Boolean,
    isSpinning: Boolean,
    isDragging: Boolean,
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
            Button(
                onClick = onPerformRoll,
                enabled = !isSpinning && !isDragging,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.roll),
                    fontWeight = FontWeight.Bold
                )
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
        ),
        spinTarget = null,
        onPerformRoll = { },
        onToggleCenter = { },
        onReset = { },
        onSpinFinished = { },
        onSlotCrossed = null,
        isSpinning = false,
        modifier = Modifier
    )
}
