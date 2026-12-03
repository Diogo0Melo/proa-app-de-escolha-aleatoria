package com.ogos.apprandomizador.core.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics

internal data class DockTransition(val selection: String?, val progress: State<Float>)

@Composable
internal fun AnimatedVisibilityScope.TrackDockTransition(
    entryId: String,
    selection: String?,
    transitions: MutableMap<String, DockTransition>
) {
    val progress = transition.animateFloat(
        transitionSpec = { tween(240, easing = motionEasing) },
        label = "navigationDockVisibility"
    ) { state -> if (selection != null && state == EnterExitState.Visible) 1f else 0f }
    DisposableEffect(entryId, selection, progress, transitions) {
        transitions[entryId] = DockTransition(selection, progress)
        onDispose { transitions.remove(entryId) }
    }
}

@Composable
internal fun NavigationDock(interactive: Boolean, progress: () -> Float, content: @Composable () -> Unit) {
    Layout(
        content = content,
        modifier = if (interactive) Modifier else Modifier.clearAndSetSemantics { }
    ) { measurables, constraints ->
        val dock = measurables.single().measure(constraints)
        // Keep the measured height even while hidden so each destination owns stable padding.
        layout(dock.width, dock.height) {
            val fraction = progress()
            if (fraction > 0f) {
                dock.placeRelativeWithLayer(0, 0) {
                    alpha = fraction
                    translationY = dock.height * 0.25f * (1f - fraction)
                }
            }
        }
    }
}
