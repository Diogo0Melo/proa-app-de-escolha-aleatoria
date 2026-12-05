package com.ogos.apprandomizador.features.randomize.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.model.ListVisibility
import com.ogos.apprandomizador.core.ui.voice.TickPlayer
import com.ogos.apprandomizador.features.randomize.ui.component.ListCollection
import com.ogos.apprandomizador.features.randomize.ui.component.ShuffledListDialog
import com.ogos.apprandomizador.features.randomize.ui.component.UsageWriteFailure

@Composable
fun HomeShuffleViewRoute(
    viewModel: RandomizeViewModel,
    modifier: Modifier = Modifier,
    soundEnabled: Boolean = true,
    onEditList: (Long) -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
) {
    UsageWriteFailure(viewModel)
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
    val currentSoundEnabled by rememberUpdatedState(soundEnabled)

    val allItemsList = viewModel.getAllItems(ListVisibility.SHUFFLE).collectAsStateWithLifecycle(initialValue = emptyList()).value

    var openedListId by rememberSaveable { mutableStateOf<Long?>(null) }
    var shuffleSeed by rememberSaveable { mutableStateOf<ByteArray?>(null) }
    val openedList = allItemsList.firstOrNull { it.id == openedListId }
    val seed = shuffleSeed

    ListCollection(
        modifier = modifier,
        allItemsList = allItemsList,
        onNavigateToActive = { listId ->
            shuffleSeed = viewModel.nextShuffleSeed()
            openedListId = listId
        },
        onEdit = onEditList,
        bottomContentPadding = bottomContentPadding,
        mode = ListVisibility.SHUFFLE,
    )

    if (openedList != null && seed != null) {
        ShuffledListDialog(
            list = openedList,
            shuffleSeed = seed,
            onShuffleAgain = { shuffleSeed = viewModel.nextShuffleSeed() },
            onCompleted = viewModel::finishShuffle,
            onDismiss = { openedListId = null },
            onPlayTick = { pitch ->
                if (currentSoundEnabled) tickPlayer.play(volume = 0.55f, pitch = pitch)
            },
            onPlayLanded = {
                if (currentSoundEnabled) landingPlayer.play(volume = 0.8f)
            },
        )
    }
}
