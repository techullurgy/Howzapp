package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp

/**
 * The frames of a [VideoFramesState] side by side, like the timeline strip of a video editor: one
 * equal-width slot per requested frame, each cropped to fill its slot. Slots whose frame has not
 * arrived yet show [placeholderColor], so the strip fills in from left to right while loading.
 *
 * Load as many frames as fit: e.g. `frameCount = stripWidth / (stripHeight * 9 / 16)` for portrait video.
 */
@Composable
fun VideoFrameStrip(
    state: VideoFramesState,
    modifier: Modifier = Modifier,
    placeholderColor: Color = Color(0xFF2A2A2A),
) {
    Row(modifier = modifier.clip(RoundedCornerShape(6.dp))) {
        repeat(state.frameCount) { index ->
            val frame = state.frames.getOrNull(index)
            Box(Modifier.weight(1f).fillMaxHeight().background(placeholderColor)) {
                if (frame != null) {
                    Image(
                        bitmap = frame.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                    )
                }
            }
        }
    }
}

private class VideoFrameStripStates : PreviewParameterProvider<VideoFramesState> {
    override val values = sequenceOf(
        previewFramesState(loaded = 0, status = FramesStatus.LOADING),
        previewFramesState(loaded = 4, status = FramesStatus.LOADING),
        previewFramesState(loaded = 10, status = FramesStatus.LOADED),
        previewFramesState(loaded = 3, status = FramesStatus.FAILED),
    )
}

@Preview
@Composable
private fun VideoFrameStripPreview(@PreviewParameter(VideoFrameStripStates::class) state: VideoFramesState) {
    VideoFrameStrip(state = state, modifier = Modifier.fillMaxWidth().height(56.dp).padding(8.dp))
}
