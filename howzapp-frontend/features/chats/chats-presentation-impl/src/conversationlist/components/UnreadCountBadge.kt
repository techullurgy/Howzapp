package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * Pill with the number of unread messages ("99+" above 99), in the accent gradient. Draws nothing for 0. A new count
 * rolls in (up when it grows, down when it shrinks) and a growing count makes the pill pop.
 */
@Composable
internal fun UnreadCountBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion

    val pop = remember { Animatable(1f) }
    var previous by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        if (count > previous && motion.enabled) {
            pop.snapTo(1.35f)
            pop.animateTo(1f, motion.spatial())
        }
        previous = count
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
            .clip(AppThemeProvider.shapes.chip)
            .background(Brush.linearGradient(listOf(colors.accentColor, colors.secondaryColor)))
            .padding(horizontal = 7.dp)
    ) {
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                val up = targetState > initialState
                (slideInVertically(motion.spatial()) { if (up) it else -it } + fadeIn(motion.effects())) togetherWith
                    (slideOutVertically(motion.spatial()) { if (up) -it else it } + fadeOut(motion.effects()))
            },
            label = "unreadCount",
        ) { value ->
            AppText(
                text = unreadCountLabel(value),
                style = TextStyle(color = Color(0xFF0B0820), fontSize = 12.sp, fontWeight = FontWeight.Black)
            )
        }
    }
}

internal fun unreadCountLabel(count: Int): String = if (count > 99) "99+" else count.toString()

private class UnreadCountPreviewProvider : PreviewParameterProvider<Int> {
    override val values = sequenceOf(0, 1, 12, 99, 250)
}

@Preview
@Composable
private fun UnreadCountBadgePreview(@PreviewParameter(UnreadCountPreviewProvider::class) count: Int) {
    AppPreview { UnreadCountBadge(count) }
}
