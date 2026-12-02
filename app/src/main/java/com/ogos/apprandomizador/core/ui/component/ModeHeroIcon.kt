package com.ogos.apprandomizador.core.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp

@Composable
internal fun ModeHeroIcon(painter: Painter, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val progress = rememberInfiniteTransition(label = "modeHeroHalo").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloProgress"
    )
    Box(modifier.size(116.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(108.dp)
                .graphicsLayer {
                    val fraction = progress.value
                    alpha = 0.18f + 0.18f * fraction
                    scaleX = 0.94f + 0.10f * fraction
                    scaleY = scaleX
                }
                .background(colors.primary, CircleShape)
        )
        Box(
            Modifier.size(88.dp).background(colors.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painter, contentDescription = null, modifier = Modifier.size(36.dp), tint = colors.onPrimary)
        }
    }
}
