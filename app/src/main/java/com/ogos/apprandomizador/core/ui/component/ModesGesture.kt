package com.ogos.apprandomizador.core.ui.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

internal data class ModesGesture(
    val open: () -> Boolean,
    val move: (Offset) -> Unit,
    val release: (Offset) -> Unit,
    val cancel: () -> Unit,
    val accessible: () -> Boolean
)

internal fun Modifier.modesGesture(
    onClick: () -> Unit,
    onPressed: (Boolean) -> Unit,
    onOpen: () -> Boolean,
    onMove: (Offset) -> Unit,
    onRelease: (Offset) -> Unit,
    onCancel: () -> Unit
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        onPressed(true)
        var opened = false
        try {
            // A non-null result means the press ended before the long-press timeout.
            val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                val up = waitForUpOrCancellation()
                up?.consume()
                up != null
            }
            if (early != null) {
                if (early) onClick()
                return@awaitEachGesture
            }
            opened = onOpen()
            if (!opened) return@awaitEachGesture
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break
                change.consume()
                if (!change.pressed) {
                    if ((change.position - down.position).getDistance() >= 24.dp.toPx()) {
                        onRelease(change.position)
                    } else {
                        onCancel()
                    }
                    opened = false
                    break
                }
                onMove(change.position)
            }
        } finally {
            if (opened) onCancel()
            onPressed(false)
        }
    }
}
