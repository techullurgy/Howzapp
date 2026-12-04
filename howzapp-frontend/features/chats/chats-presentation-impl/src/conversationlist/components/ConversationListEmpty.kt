package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.check_mark
import com.techullurgy.howzapp.core.presentation.theme.icons.send
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationFilter

/** What the list says when nothing passes the [filter]: a floating, breathing orb and a line of text. */
@Composable
internal fun ConversationListEmpty(filter: ConversationFilter, modifier: Modifier = Modifier) {
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    val breath: State<Float> = if (motion.enabled && !LocalInspectionMode.current) {
        rememberInfiniteTransition(label = "emptyOrb").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "emptyOrbBreath",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxWidth().padding(vertical = 64.dp, horizontal = 24.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(120.dp)
                .graphicsLayer {
                    translationY = (breath.value - 0.5f) * 16.dp.toPx()
                    val scale = 0.94f + breath.value * 0.08f
                    scaleX = scale
                    scaleY = scale
                }
                .drawBehind {
                    drawCircle(Brush.radialGradient(listOf(colors.tertiaryColor.copy(alpha = 0.55f), colors.tertiaryColor.copy(alpha = 0f))))
                    drawCircle(Brush.linearGradient(listOf(colors.primaryColor, colors.secondaryColor)), radius = size.minDimension * 0.32f)
                },
        ) {
            AppIcon(
                imageVector = if (filter == ConversationFilter.Unread) check_mark else send,
                contentDescription = null,
                tint = colors.onPrimaryColor,
                modifier = Modifier.size(34.dp),
            )
        }
        AppText(
            text = if (filter == ConversationFilter.Unread) "All caught up" else "No conversations yet",
            style = AppThemeProvider.typography.headline.copy(textAlign = TextAlign.Center),
        )
        AppText(
            text = if (filter == ConversationFilter.Unread) "Nothing unread. Enjoy the quiet." else "Start one with the button below.",
            style = AppThemeProvider.typography.body.copy(color = colors.mutedContentColor, textAlign = TextAlign.Center),
        )
    }
}

private class EmptyPreviewProvider : PreviewParameterProvider<ConversationFilter> {
    override val values = ConversationFilter.entries.asSequence()
}

@Preview
@Composable
private fun ConversationListEmptyPreview(@PreviewParameter(EmptyPreviewProvider::class) filter: ConversationFilter) {
    AppPreview { ConversationListEmpty(filter) }
}
