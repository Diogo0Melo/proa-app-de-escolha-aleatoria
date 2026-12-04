package com.ogos.apprandomizador.features.randomize.editor.ui.component

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.features.randomize.editor.domain.ListValidator
import kotlinx.coroutines.delay

private const val TAP_STEP = 1
private const val REPEAT_STEP = 2
private const val REPEAT_INTERVAL_MS = 100L

private val INCREMENT_GREEN = Color(0xFF22C55E)

@Composable
fun QuantityStepper(
    quantity: Int,
    enabled: Boolean,
    onIncrement: (Int) -> Unit,
    onDecrement: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canIncrement = enabled && quantity < ListValidator.MAX_QUANTITY
    val decrementTint = if (enabled) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    }
    val incrementTint = if (canIncrement) {
        INCREMENT_GREEN
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        QuantityButton(
            icon = Icons.Outlined.RemoveCircleOutline,
            label = stringResource(R.string.list_editor_decrease_quantity),
            tint = decrementTint,
            enabled = enabled,
            canRepeat = enabled && quantity > ListValidator.MIN_QUANTITY,
            onAdjust = onDecrement,
        )

        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp),
        )

        QuantityButton(
            icon = Icons.Outlined.AddCircleOutline,
            label = stringResource(R.string.list_editor_increase_quantity),
            tint = incrementTint,
            enabled = canIncrement,
            canRepeat = canIncrement,
            onAdjust = onIncrement,
        )
    }
}

@Composable
private fun QuantityButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    canRepeat: Boolean,
    onAdjust: (Int) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var repeating by remember { mutableStateOf(false) }
    val adjust by rememberUpdatedState(onAdjust)

    LaunchedEffect(pressed, canRepeat, repeating) {
        if (!pressed || !canRepeat) {
            repeating = false
        } else if (repeating) {
            while (true) {
                delay(REPEAT_INTERVAL_MS)
                adjust(REPEAT_STEP)
            }
        }
    }

    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false),
                enabled = enabled,
                role = Role.Button,
                onClick = { onAdjust(TAP_STEP) },
                onLongClick = {
                    if (canRepeat) {
                        onAdjust(REPEAT_STEP)
                        repeating = pressed
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}
