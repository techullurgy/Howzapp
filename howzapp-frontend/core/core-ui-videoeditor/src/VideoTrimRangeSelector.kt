package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp

private enum class DragTarget { START, END, WINDOW }

/**
 * A video editor's trim bar: the [frames] strip with the kept part ([range]) framed between two
 * handles and the rest dimmed. Drag a handle to move that end, drag inside the frame to move the
 * whole range. The range always stays inside the video and [minDurationMs]..[maxDurationMs] long.
 *
 * Shows only the strip until the video's length ([VideoFramesState.durationMs]) is known.
 */
@Composable
fun VideoTrimRangeSelector(
    frames: VideoFramesState,
    range: TrimRange,
    onRangeChange: (TrimRange) -> Unit,
    modifier: Modifier = Modifier,
    minDurationMs: Long = 1_000L,
    maxDurationMs: Long = Long.MAX_VALUE,
    handleColor: Color = Color.White,
) {
    val durationMs = frames.durationMs
    val currentRange by rememberUpdatedState(range)
    val currentOnRangeChange by rememberUpdatedState(onRangeChange)
    val handleWidth = 14.dp
    val handleWidthPx = with(LocalDensity.current) { handleWidth.toPx() }

    BoxWithConstraints(modifier = modifier) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        // The strip sits between the handles' outer edges so the ends of the video stay reachable.
        VideoFrameStrip(frames, Modifier.fillMaxSize().padding(horizontal = handleWidth))
        if (durationMs <= 0L) return@BoxWithConstraints

        val trackPx = (widthPx - 2 * handleWidthPx).coerceAtLeast(1f)
        fun xOf(ms: Long) = handleWidthPx + ms.toFloat() / durationMs * trackPx

        var dragTarget by remember { mutableStateOf<DragTarget?>(null) }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(durationMs, trackPx) {
                    var dragStartRange = currentRange
                    var dragPx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val r = currentRange
                            val startX = xOf(r.startMs)
                            val endX = xOf(r.endMs)
                            val grab = handleWidthPx * 1.5f
                            dragTarget = when {
                                offset.x <= startX && offset.x >= startX - grab -> DragTarget.START
                                offset.x >= endX && offset.x <= endX + grab -> DragTarget.END
                                offset.x in startX..endX -> DragTarget.WINDOW
                                else -> null
                            }
                            dragStartRange = r
                            dragPx = 0f
                        },
                        onDragEnd = { dragTarget = null },
                        onDragCancel = { dragTarget = null },
                        onHorizontalDrag = { change, dx ->
                            val target = dragTarget ?: return@detectHorizontalDragGestures
                            change.consume()
                            dragPx += dx
                            val deltaMs = (dragPx / trackPx * durationMs).toLong()
                            val r = dragStartRange
                            val updated = when (target) {
                                DragTarget.START -> r.withStart(r.startMs + deltaMs, minDurationMs, maxDurationMs)
                                DragTarget.END -> r.withEnd(r.endMs + deltaMs, durationMs, minDurationMs, maxDurationMs)
                                DragTarget.WINDOW -> r.shiftedBy(deltaMs, durationMs)
                            }
                            if (updated != currentRange) currentOnRangeChange(updated)
                        },
                    )
                }
        ) {
            val startX = xOf(range.startMs)
            val endX = xOf(range.endMs)
            val dim = Color.Black.copy(alpha = 0.55f)
            // Dim what is cut away.
            drawRect(dim, topLeft = Offset(handleWidthPx, 0f), size = Size((startX - handleWidthPx).coerceAtLeast(0f), size.height))
            drawRect(dim, topLeft = Offset(endX, 0f), size = Size((size.width - handleWidthPx - endX).coerceAtLeast(0f), size.height))
            // Frame around the kept part, with a handle on each side.
            val border = 3.dp.toPx()
            drawRect(handleColor, topLeft = Offset(startX, 0f), size = Size(endX - startX, border))
            drawRect(handleColor, topLeft = Offset(startX, size.height - border), size = Size(endX - startX, border))
            val radius = CornerRadius(4.dp.toPx())
            drawRoundRect(handleColor, topLeft = Offset(startX - handleWidthPx, 0f), size = Size(handleWidthPx, size.height), cornerRadius = radius)
            drawRoundRect(handleColor, topLeft = Offset(endX, 0f), size = Size(handleWidthPx, size.height), cornerRadius = radius)
            // A grip line on each handle.
            val grip = Color.Black.copy(alpha = 0.5f)
            val gripHeight = size.height / 3
            listOf(startX - handleWidthPx / 2, endX + handleWidthPx / 2).forEach { x ->
                drawLine(grip, Offset(x, (size.height - gripHeight) / 2), Offset(x, (size.height + gripHeight) / 2), strokeWidth = 2.dp.toPx())
            }
            if (dragTarget != null) {
                drawRect(handleColor.copy(alpha = 0.15f), topLeft = Offset(startX, 0f), size = Size(endX - startX, size.height), style = Stroke(1f))
            }
        }
    }
}

private data class TrimSelectorPreviewState(val frames: VideoFramesState, val range: TrimRange)

private class VideoTrimRangeSelectorStates : PreviewParameterProvider<TrimSelectorPreviewState> {
    override val values = sequenceOf(
        // Whole video kept, frames still loading.
        TrimSelectorPreviewState(previewFramesState(loaded = 4, status = FramesStatus.LOADING), TrimRange(0, 20_000)),
        // Middle part kept.
        TrimSelectorPreviewState(previewFramesState(loaded = 10, status = FramesStatus.LOADED), TrimRange(5_000, 14_000)),
        // Length not known yet: strip only.
        TrimSelectorPreviewState(previewFramesState(loaded = 0, status = FramesStatus.LOADING, durationMs = 0), TrimRange(0, 0)),
    )
}

@Preview
@Composable
private fun VideoTrimRangeSelectorPreview(@PreviewParameter(VideoTrimRangeSelectorStates::class) state: TrimSelectorPreviewState) {
    Box(Modifier.padding(8.dp)) {
        VideoTrimRangeSelector(
            frames = state.frames,
            range = state.range,
            onRangeChange = {},
            modifier = Modifier.fillMaxWidth().height(56.dp),
        )
    }
}
