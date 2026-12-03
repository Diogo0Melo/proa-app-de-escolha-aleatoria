package com.ogos.apprandomizador.core.ui.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics

@Composable
internal fun NavigationDock(visible: Boolean, content: @Composable () -> Unit) {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(240, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
        label = "navigationDockVisibility"
    )
    Layout(
        content = content,
        modifier = if (visible) Modifier else Modifier.clearAndSetSemantics { }
    ) { measurables, constraints ->
        val dock = measurables.single().measure(constraints)
        // Keep the measured height even while hidden so each destination owns stable padding.
        layout(dock.width, dock.height) {
            if (progress > 0f) {
                dock.placeRelativeWithLayer(0, 0) {
                    alpha = progress
                    translationY = dock.height * 0.25f * (1f - progress)
                }
            }
        }
    }
}
