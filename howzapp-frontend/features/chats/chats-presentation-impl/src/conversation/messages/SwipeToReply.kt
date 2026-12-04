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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import com.techullurgy.howzapp.core.presentation.effects.brandGradient
import kotlinx.coroutines.flow.collectLatest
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

/** The length of the reply icon's reveal; the drag seeks through it. */
private const val RevealMillis = 300

/** How far a message moves left before letting go replies to it. */
internal val SwipeToReplyDistance = 72.dp

/**
 * Swiping [content] left by [SwipeToReplyDistance] calls [onReply] once it settles there, then
 * springs back. A reply icon grows, spins upright and fills with the brand gradient behind the
 * message while it is dragged: a [SeekableTransitionState] that the drag distance seeks, so the icon
 * follows the finger exactly (and plays backwards when the message springs back).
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

    val reveal = remember { SeekableTransitionState(SwipeToReplyAnchor.Resting) }
    LaunchedEffect(reveal, distancePx) {
        snapshotFlow { ((state.offset.takeUnless { it.isNaN() } ?: 0f).let(::abs) / distancePx).coerceIn(0f, 1f) }
            .collectLatest { fraction ->
                if (fraction == 0f) reveal.snapTo(SwipeToReplyAnchor.Resting)
                else reveal.seekTo(fraction, targetState = SwipeToReplyAnchor.Reply)
            }
    }
    val transition = rememberTransition(reveal, label = "swipeToReply")
    val iconScale = transition.animateFloat(
        transitionSpec = {
            keyframes {
                durationMillis = RevealMillis
                0.3f at 0
                1.25f at (RevealMillis * 0.8f).toInt()
                1.05f at RevealMillis
            }
        },
        label = "replyIconScale",
    ) { if (it == SwipeToReplyAnchor.Reply) 1.05f else 0.3f }
    val iconTurn = transition.animateFloat(
        transitionSpec = { tween(RevealMillis, easing = LinearEasing) },
        label = "replyIconTurn",
    ) { if (it == SwipeToReplyAnchor.Reply) 0f else -140f }
    val fill = transition.animateFloat(
        transitionSpec = { tween(RevealMillis, easing = LinearEasing) },
        label = "replyIconFill",
    ) { if (it == SwipeToReplyAnchor.Reply) 1f else 0f }
    val brand = brandGradient()
    val idleTint = AppThemeProvider.colors.contentColor
    val onBrand = AppThemeProvider.colors.onPrimaryColor

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .size(36.dp)
                .graphicsLayer {
                    alpha = fill.value.coerceAtLeast(0.001f)
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                    rotationZ = iconTurn.value
                }
                .drawBehind { drawCircle(brand, alpha = fill.value) }
        ) {
            AppIcon(
                imageVector = reply,
                contentDescription = null,
                tint = lerp(idleTint, onBrand, fill.value),
                modifier = Modifier.size(20.dp)
            )
        }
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
