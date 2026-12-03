package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.status.presentation.impl.common.StatusAvatar

/**
 * A profile picture inside a ring of one arc per status: [segmentsSeen] lists them oldest first,
 * a seen one is drawn grey, an unseen one in the accent colour. No segments: no ring.
 */
@Composable
internal fun StatusRingAvatar(
    name: String,
    avatarUrl: String?,
    segmentsSeen: List<Boolean>,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val colors = AppThemeProvider.colors
    val unseenColor = colors.onlineIndicatorColor
    val seenColor = colors.contentColor.copy(alpha = 0.35f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .drawBehind {
                val count = segmentsSeen.size
                if (count == 0) return@drawBehind
                val stroke = 3.dp.toPx()
                val gap = if (count == 1) 0f else 8f
                val sweep = 360f / count - gap
                segmentsSeen.forEachIndexed { index, seen ->
                    drawArc(
                        color = if (seen) seenColor else unseenColor,
                        startAngle = -90f + index * (360f / count) + gap / 2,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(this.size.width - stroke, this.size.height - stroke),
                        style = Stroke(width = stroke)
                    )
                }
            }
            .padding(6.dp)
            .clip(CircleShape)
            .background(colors.messageCardOtherColor)
    ) {
        StatusAvatar(name = name, avatarUrl = avatarUrl, size = size - 12.dp)
    }
}

private data class StatusRingPreviewState(val name: String, val avatarUrl: String?, val segmentsSeen: List<Boolean>)

private class StatusRingPreviewProvider : PreviewParameterProvider<StatusRingPreviewState> {
    override val values = sequenceOf(
        StatusRingPreviewState("Alice", "https://example.com/alice.jpg", listOf(false)),
        StatusRingPreviewState("Alice", "https://example.com/alice.jpg", listOf(true)),
        StatusRingPreviewState("Bob", null, listOf(true, false, false)),
        StatusRingPreviewState("Carol", null, listOf(true, true, true, true, false, false)),
        StatusRingPreviewState("Dave", null, emptyList()),
    )
}

@Preview
@Composable
private fun StatusRingAvatarPreview(@PreviewParameter(StatusRingPreviewProvider::class) state: StatusRingPreviewState) {
    AppPreview { StatusRingAvatar(state.name, state.avatarUrl, state.segmentsSeen) }
}
