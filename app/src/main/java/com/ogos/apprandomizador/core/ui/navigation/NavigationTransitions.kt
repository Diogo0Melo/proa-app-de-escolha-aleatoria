package com.ogos.apprandomizador.core.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute

internal const val SURPRISE_HANDOFF_MILLIS = 180

internal fun surpriseNavigationEnter(): EnterTransition =
    fadeIn(tween(SURPRISE_HANDOFF_MILLIS, easing = LinearEasing))

internal fun surpriseNavigationExit(): ExitTransition =
    fadeOut(tween(SURPRISE_HANDOFF_MILLIS, easing = LinearEasing))

internal val motionEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun NavBackStackEntry.isPrimaryDestination(): Boolean =
    destination.hasRoute<Routes.HomeModes>() ||
        catalogMode()?.let { modeOrigin(it) == Routes.Origin.TAB } == true

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isLateral(): Boolean =
    initialState.isPrimaryDestination() && targetState.isPrimaryDestination()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isContextual(isPop: Boolean): Boolean {
    val parent = if (isPop) targetState else initialState
    val child = if (isPop) initialState else targetState
    return (parent.destination.hasRoute<Routes.HomeModes>() &&
        child.catalogMode()?.let { child.modeOrigin(it) == Routes.Origin.CATALOG } == true) ||
        (parent.destination.hasRoute<Routes.HomeRandomize>() && child.destination.hasRoute<Routes.Randomize>())
}

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.navigationEnter(isPop: Boolean): EnterTransition {
    if (isLateral()) {
        return fadeIn(tween(144, delayMillis = 96, easing = LinearEasing)) +
            scaleIn(tween(240, easing = motionEasing), initialScale = 0.98f)
    }
    val contextual = isContextual(isPop)
    val duration = if (contextual) 300 else 270
    val scale = if (contextual) 0.045f else 0.025f
    return fadeIn(tween(duration - 72, delayMillis = 72, easing = LinearEasing)) +
        scaleIn(tween(duration, easing = motionEasing), initialScale = if (isPop) 1f + scale else 1f - scale)
}

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.navigationExit(isPop: Boolean): ExitTransition {
    if (isLateral()) return fadeOut(tween(96, easing = LinearEasing))
    val contextual = isContextual(isPop)
    val duration = if (contextual) 300 else 270
    val scale = if (contextual) 0.045f else 0.025f
    return fadeOut(tween(120, easing = LinearEasing)) +
        scaleOut(tween(duration, easing = motionEasing), targetScale = if (isPop) 1f - scale else 1f + scale)
}
