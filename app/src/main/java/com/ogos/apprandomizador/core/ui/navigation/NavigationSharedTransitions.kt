package com.ogos.apprandomizador.core.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute

internal sealed interface NavigationSharedKey {
    data class ModeCard(val id: String) : NavigationSharedKey
    data class ListCard(val id: Long) : NavigationSharedKey
}

@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalNavigationSharedScope = compositionLocalOf<SharedTransitionScope?> { null }

internal data class SharedDestination(
    val entry: NavBackStackEntry,
    val animationScope: AnimatedVisibilityScope
)

internal val LocalNavigationSharedDestination = compositionLocalOf<SharedDestination?> { null }

internal fun NavBackStackEntry.sharedContainerKey(): NavigationSharedKey? = when {
    destination.hasRoute<Routes.Randomize>() -> NavigationSharedKey.ListCard(toRoute<Routes.Randomize>().itemID)
    else -> catalogMode()?.takeIf { modeOrigin(it) == Routes.Origin.CATALOG }
        ?.let { NavigationSharedKey.ModeCard(it.id) }
}

private fun NavBackStackEntry.acceptsSharedContainer(key: NavigationSharedKey): Boolean =
    sharedContainerKey() == key || when (key) {
        is NavigationSharedKey.ModeCard -> destination.hasRoute<Routes.HomeModes>()
        is NavigationSharedKey.ListCard -> destination.hasRoute<Routes.HomeRandomize>()
    }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.navigationSharedContainer(key: NavigationSharedKey?): Modifier {
    if (key == null) return this
    val scope = LocalNavigationSharedScope.current ?: return this
    val destination = LocalNavigationSharedDestination.current ?: return this
    if (!destination.entry.acceptsSharedContainer(key)) return this
    return with(scope) {
        this@navigationSharedContainer.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = destination.animationScope,
            boundsTransform = BoundsTransform { _, _ -> tween(320, easing = motionEasing) },
            enter = fadeIn(tween(180, delayMillis = 140, easing = LinearEasing)),
            exit = fadeOut(tween(180, easing = LinearEasing)),
            // Keep the screen and lazy card measured at their own sizes; do not compress their layouts.
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop, Alignment.Center),
            clipInOverlayDuringTransition = OverlayClip(RectangleShape)
        )
    }
}
