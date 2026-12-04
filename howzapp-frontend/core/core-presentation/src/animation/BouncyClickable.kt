package com.techullurgy.howzapp.core.presentation.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.effects.glass
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import kotlinx.coroutines.flow.collectLatest

/**
 * [clickable] that squishes while pressed and springs back with a wobble on release. The scale is an [Animatable]
 * driven by the press interactions, and only the graphics layer reads it.
 */
@Composable
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = Role.Button,
    onClick: () -> Unit,
): Modifier {
    val motion = AppThemeProvider.motion
    val interactions = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(interactions, motion) {
        if (!motion.enabled) return@LaunchedEffect
        interactions.interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> scale.animateTo(motion.pressScale, motion.effects())
                is PressInteraction.Release, is PressInteraction.Cancel -> scale.animateTo(1f, motion.spatial())
            }
        }
    }
    return this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(
            interactionSource = interactions,
            indication = LocalIndication.current,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
}

@Preview
@Composable
private fun BouncyClickablePreview() {
    AppPreview {
        Box(Modifier.glass().bouncyClickable {}.padding(horizontal = 24.dp, vertical = 14.dp)) { AppText("Press me") }
    }
}
