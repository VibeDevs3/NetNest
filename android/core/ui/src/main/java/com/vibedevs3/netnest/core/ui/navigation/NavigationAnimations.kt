package com.vibedevs3.netnest.core.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.navigation.NavBackStackEntry

/**
 * Commercial-grade Material 3 screen transitions for Jetpack Compose Navigation.
 *
 * Implements standard Android full-screen transitions:
 * - Forward Navigation: Incoming screen slides in from right with fade; outgoing screen recedes left with 25% parallax and fade.
 * - Backward Navigation (Pop): Incoming screen returns from left with parallax; outgoing screen slides away to right with fade.
 * - Tab Navigation: Material 3 Fade-Through crossfade avoiding horizontal sliding fatigue.
 */
object NavigationAnimations {
    const val SLIDE_DURATION_MS = 350
    const val FADE_IN_DURATION_MS = 250
    const val FADE_OUT_DURATION_MS = 200
    const val TAB_FADE_IN_MS = 220
    const val TAB_FADE_OUT_MS = 90
    const val TAB_DELAY_MS = 60

    fun AnimatedContentTransitionScope<NavBackStackEntry>.enterFullScreenTransition(): EnterTransition {
        return slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = tween(SLIDE_DURATION_MS, easing = FastOutSlowInEasing)
        ) + fadeIn(
            animationSpec = tween(FADE_IN_DURATION_MS, easing = LinearOutSlowInEasing)
        )
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.exitFullScreenTransition(): ExitTransition {
        return slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            targetOffset = { fullWidth -> fullWidth / 4 },
            animationSpec = tween(SLIDE_DURATION_MS, easing = FastOutSlowInEasing)
        ) + fadeOut(
            animationSpec = tween(FADE_OUT_DURATION_MS, easing = FastOutLinearInEasing)
        )
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnterFullScreenTransition(): EnterTransition {
        return slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            initialOffset = { fullWidth -> -fullWidth / 4 },
            animationSpec = tween(SLIDE_DURATION_MS, easing = FastOutSlowInEasing)
        ) + fadeIn(
            animationSpec = tween(FADE_IN_DURATION_MS, easing = LinearOutSlowInEasing)
        )
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popExitFullScreenTransition(): ExitTransition {
        return slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(SLIDE_DURATION_MS, easing = FastOutSlowInEasing)
        ) + fadeOut(
            animationSpec = tween(FADE_IN_DURATION_MS, easing = FastOutLinearInEasing)
        )
    }

    fun tabFadeThroughTransition(): ContentTransform {
        return fadeIn(
            animationSpec = tween(
                durationMillis = TAB_FADE_IN_MS,
                delayMillis = TAB_DELAY_MS,
                easing = LinearOutSlowInEasing
            )
        ) togetherWith fadeOut(
            animationSpec = tween(
                durationMillis = TAB_FADE_OUT_MS,
                easing = FastOutLinearInEasing
            )
        )
    }
}
