package com.techullurgy.howzapp.core.presentation.animation

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.effects.glass
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * Fades, lifts and un-shrinks this element in when it first appears, [index] steps (`AppMotion.staggerMillis`) after
 * its list's first item, so a list cascades in.
 *
 * The transition is deferred: it starts from a hidden [MutableTransitionState] whose target is flipped to visible
 * right away, so it runs on first composition only. Whether it already ran is saved, so lazy-list items scrolled back
 * into view (and restored screens) don't animate again. Only the graphics layer changes, never the layout.
 */
@Composable
fun Modifier.staggeredEntrance(index: Int, rise: Dp = 28.dp): Modifier {
    val motion = AppThemeProvider.motion
    val skip = !motion.enabled || LocalInspectionMode.current
    var entered by rememberSaveable { mutableStateOf(skip) }
    val visibility = remember { MutableTransitionState(entered).apply { targetState = true } }
    LaunchedEffect(visibility.isIdle) { if (visibility.isIdle) entered = true }

    val transition = rememberTransition(visibility, label = "entrance")
    val progress = transition.animateFloat(transitionSpec = { motion.entrance(index) }, label = "entranceProgress") { visible ->
        if (visible) 1f else 0f
    }
    val risePx = with(LocalDensity.current) { rise.toPx() }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * risePx
        val scale = 0.94f + 0.06f * p
        scaleX = scale
        scaleY = scale
    }
}

/** Six cards cascading in. */
@Preview
@Composable
private fun StaggeredEntrancePreview() {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(6) { Column(Modifier.staggeredEntrance(it).size(width = 200.dp, height = 32.dp).glass()) {} }
        }
    }
}
