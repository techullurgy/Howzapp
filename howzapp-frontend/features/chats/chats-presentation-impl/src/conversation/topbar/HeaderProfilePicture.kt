package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * The header's avatar ([AppAvatar]: picture, else the [title]'s initials). When [isOnline] an accent ring pulses
 * around it (an infinite transition that only redraws) and a dot sits on its corner.
 */
@Composable
internal fun HeaderProfilePicture(
    title: String,
    pictureUrl: String?,
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    val shape = AppThemeProvider.shapes.avatar
    val pulse: State<Float> = if (isOnline && motion.enabled && !LocalInspectionMode.current) {
        rememberInfiniteTransition(label = "onlinePulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearOutSlowInEasing)),
            label = "onlinePulseProgress",
        )
    } else {
        remember { mutableFloatStateOf(0.35f) }
    }

    BoxWithConstraints(
        modifier = modifier.drawBehind {
            if (isOnline) {
                val p = pulse.value
                val grow = 1f + p * 0.35f
                val outline = shape.createOutline(size * grow, layoutDirection, this)
                translate(left = -size.width * (grow - 1f) / 2f, top = -size.height * (grow - 1f) / 2f) {
                    drawOutline(outline, color = colors.onlineIndicatorColor.copy(alpha = (1f - p) * 0.6f), style = Stroke(width = 2.dp.toPx()))
                }
            }
        }
    ) {
        AppAvatar(url = pictureUrl, name = title, size = maxWidth)
        if (isOnline) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(maxWidth * 0.28f)
                    .background(colors.backgroundColor, CircleShape)
                    .padding(2.dp)
                    .background(colors.onlineIndicatorColor, CircleShape)
            )
        }
    }
}

private data class HeaderPicturePreviewState(val pictureUrl: String?, val isOnline: Boolean, val title: String = "Alice Cooper")

private class HeaderPicturePreviewProvider : PreviewParameterProvider<HeaderPicturePreviewState> {
    override val values = sequenceOf(
        HeaderPicturePreviewState("https://example.com/alice.jpg", isOnline = false),
        HeaderPicturePreviewState("https://example.com/alice.jpg", isOnline = true),
        HeaderPicturePreviewState(null, isOnline = false),
        HeaderPicturePreviewState(null, isOnline = true),
    )
}

@Preview
@Composable
private fun HeaderProfilePicturePreview(@PreviewParameter(HeaderPicturePreviewProvider::class) state: HeaderPicturePreviewState) {
    AppPreview { HeaderProfilePicture(state.title, state.pictureUrl, state.isOnline, Modifier.size(48.dp)) }
}
