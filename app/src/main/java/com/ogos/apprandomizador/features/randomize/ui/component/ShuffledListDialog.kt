package com.ogos.apprandomizador.features.randomize.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.ListConfiguration
import com.ogos.apprandomizador.core.ui.format.ColorUtils
import com.ogos.apprandomizador.features.randomize.ui.DisplaySlot
import com.ogos.apprandomizador.features.randomize.ui.buildShuffledList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SHUFFLE_TICK_PITCHES = floatArrayOf(0.86f, 0.90f, 0.96f, 1.02f, 1.08f, 1.14f)
private const val INITIAL_SHUFFLE_DELAY_MS = 200L
private const val ITEM_PLACEMENT_DURATION_MS = 500
private const val SHUFFLE_LANDING_PAUSE_MS = 130L

@Composable
fun ShuffledListDialog(
    list: ItemList,
    shuffleSeed: ByteArray,
    onShuffleAgain: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayTick: ((pitch: Float) -> Unit)? = null,
    onPlayLanded: (() -> Unit)? = null,
    onCompleted: (ListConfiguration, ByteArray, List<String>) -> Unit = { _, _, _ -> },
) {
    val targetEntries = remember(list.items, shuffleSeed) {
        buildShuffledList(list.items, shuffleSeed)
    }
    var displayedEntries by remember(list.id) {
        mutableStateOf(list.items.mapIndexed { index, item -> DisplaySlot(index, item) })
    }
    var hasOpened by remember(list.id) { mutableStateOf(false) }

    val currentOnPlayTick by rememberUpdatedState(onPlayTick)
    val currentOnPlayLanded by rememberUpdatedState(onPlayLanded)

    val cardScale = remember { Animatable(0.9f) }
    val cardAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            cardAlpha.animateTo(1f, animationSpec = tween(durationMillis = 320))
        }
        cardScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        )
    }

    LaunchedEffect(shuffleSeed) {
        val configuration = ListConfiguration.from(list)
        if (!hasOpened) {
            delay(INITIAL_SHUFFLE_DELAY_MS)
            hasOpened = true
        }
        if (targetEntries.isNotEmpty()) {
            onCompleted(configuration, shuffleSeed, targetEntries.map { it.item.itemId })
        }
        displayedEntries = targetEntries

        val tickCount = targetEntries.size.coerceIn(1, SHUFFLE_TICK_PITCHES.size)
        val tickWindowMs = ITEM_PLACEMENT_DURATION_MS - SHUFFLE_LANDING_PAUSE_MS
        val tickIntervals = (tickCount - 1).coerceAtLeast(1)
        var previousTickTimeMs = 0L
        repeat(tickCount) { index ->
            val tickTimeMs = tickWindowMs * index / tickIntervals
            delay(tickTimeMs - previousTickTimeMs)
            currentOnPlayTick?.invoke(SHUFFLE_TICK_PITCHES[index])
            previousTickTimeMs = tickTimeMs
        }
        delay(ITEM_PLACEMENT_DURATION_MS - previousTickTimeMs)
        currentOnPlayLanded?.invoke()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                    alpha = cardAlpha.value
                },
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Casino,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = stringResource(R.string.shuffled_list_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = displayedEntries,
                        key = { _, slot -> slot.itemIndex },
                    ) { index, slot ->
                        val baseColor = ColorUtils.baseColorFor(slot.item, slot.itemIndex)
                        val contentColor = if (ColorUtils.isLightBase(baseColor)) Color.Black else Color.White
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(baseColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = tween(durationMillis = 300),
                                    placementSpec = tween(
                                        durationMillis = ITEM_PLACEMENT_DURATION_MS,
                                        easing = FastOutSlowInEasing,
                                    ),
                                    fadeOutSpec = tween(durationMillis = 220),
                                ),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.shuffled_list_item_format,
                                    index + 1,
                                    slot.item.name,
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = contentColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onShuffleAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(stringResource(R.string.shuffled_list_again))
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(stringResource(R.string.shuffled_list_exit))
                    }
                }
            }
        }
    }
}
