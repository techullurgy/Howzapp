package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.reply
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.TextMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.filter

internal enum class SwipeToReplyAnchor { Resting, Reply }

/** How far a message moves left before letting go replies to it. */
internal val SwipeToReplyDistance = 72.dp

/**
 * Swiping [content] left by [SwipeToReplyDistance] calls [onReply] once it settles there, then
 * springs back. A reply icon fades in behind the message while it is dragged.
 */
@Composable
internal fun SwipeToReply(
    onReply: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val distancePx = with(LocalDensity.current) { SwipeToReplyDistance.toPx() }
    val state = remember { AnchoredDraggableState(SwipeToReplyAnchor.Resting) }
    val anchors = remember(distancePx) {
        DraggableAnchors {
            SwipeToReplyAnchor.Resting at 0f
            SwipeToReplyAnchor.Reply at -distancePx
        }
    }
    SideEffect { state.updateAnchors(anchors) }

    val currentOnReply by rememberUpdatedState(onReply)
    LaunchedEffect(state) {
        snapshotFlow { state.settledValue }
            .filter { it == SwipeToReplyAnchor.Reply }
            .collect {
                currentOnReply()
                state.animateTo(SwipeToReplyAnchor.Resting)
            }
    }

    val offset = state.offset.takeUnless { it.isNaN() } ?: 0f

    Box(modifier = modifier.fillMaxWidth()) {
        AppIcon(
            imageVector = reply,
            contentDescription = null,
            tint = AppThemeProvider.colors.contentColor,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .size(22.dp)
                .alpha((abs(offset) / distancePx).coerceIn(0f, 1f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offset.roundToInt(), 0) }
                .anchoredDraggable(
                    state = state,
                    reverseDirection = false,
                    orientation = Orientation.Horizontal,
                    enabled = enabled
                ),
            content = content
        )
    }
}

private class SwipeToReplyPreviewProvider : PreviewParameterProvider<Boolean> {
    // Whether swiping is enabled (it is not while messages are being selected).
    override val values = sequenceOf(true, false)
}

@Preview
@Composable
private fun SwipeToReplyPreview(@PreviewParameter(SwipeToReplyPreviewProvider::class) enabled: Boolean) {
    AppPreview {
        SwipeToReply(onReply = {}, enabled = enabled) {
            PreviewBubble(ChatPreview.other()) { TextMessageUiItem(TextMessage(ChatPreview.shortText), Modifier.padding(4.dp)) }
        }
    }
}
