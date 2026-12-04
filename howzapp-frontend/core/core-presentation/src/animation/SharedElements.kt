package com.techullurgy.howzapp.core.presentation.animation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * The [SharedTransitionScope] around the app's navigation (`Nav3App` wraps its `NavDisplay` in a
 * `SharedTransitionLayout` and provides it here). Null outside it: previews, tests, single components.
 */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * The [AnimatedVisibilityScope] of the navigation entry being drawn (the scene's `AnimatedContent` scope, provided by
 * `Nav3App`). Null outside navigation.
 */
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Keys of elements that fly from one screen to the next. Both screens must use the same key for the same thing,
 * e.g. the conversation list's avatar and the conversation header's avatar.
 */
object SharedElementKeys {
    fun conversationAvatar(conversationId: String): Any = "conversation-avatar:$conversationId"
    fun conversationTitle(conversationId: String): Any = "conversation-title:$conversationId"
    fun conversationCard(conversationId: String): Any = "conversation-card:$conversationId"
}

/**
 * Marks this element as shared under [key]: while navigating between two screens that both show it, it morphs from
 * its old place and size to the new one. Without a navigation scope (previews, tests) it does nothing.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedElementOrSelf(key: Any): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalNavAnimatedVisibilityScope.current ?: return this
    val motion = AppThemeProvider.motion
    if (!motion.enabled) return this
    return with(sharedScope) {
        this@sharedElementOrSelf.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = SpringyBounds,
        )
    }
}

/**
 * Like [sharedElementOrSelf], but for containers whose content differs between the two screens (a list card that
 * becomes a header): the bounds morph while the two contents cross-fade.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedBoundsOrSelf(key: Any): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalNavAnimatedVisibilityScope.current ?: return this
    if (!AppThemeProvider.motion.enabled) return this
    return with(sharedScope) {
        this@sharedBoundsOrSelf.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = SpringyBounds,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private val SpringyBounds = BoundsTransform { _: Rect, _: Rect ->
    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = Rect.VisibilityThreshold)
}
