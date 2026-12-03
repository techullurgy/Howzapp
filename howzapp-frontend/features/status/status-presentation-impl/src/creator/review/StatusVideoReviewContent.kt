package com.techullurgy.howzapp.feature.status.presentation.impl.creator.review

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.ui.videoeditor.TrimRange
import com.techullurgy.howzapp.core.ui.videoeditor.VideoFramesState
import com.techullurgy.howzapp.core.ui.videoeditor.VideoTrimRangeSelector
import com.techullurgy.howzapp.feature.status.presentation.impl.common.formatClock
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CaptionBar
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.CreatorPreview

/**
 * A video before posting. The large picture is [player] (the playing kept part) over the frame at
 * the start of the kept part, which shows until the video plays or where it can't; under it
 * the trim bar (frames + handles), the kept length ("0:04 – 0:34 · 30s"), and the caption with
 * send. While [trimProgress] is set the video is being trimmed. [problem] replaces the trim bar
 * when the video can't be used.
 */
@Composable
internal fun StatusVideoReviewContent(
    frames: VideoFramesState,
    durationMs: Long,
    range: TrimRange,
    maxDurationMs: Long,
    onRangeChange: (TrimRange) -> Unit,
    caption: TextFieldState,
    trimProgress: Float?,
    isPosting: Boolean,
    problem: String?,
    onPost: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    player: @Composable () -> Unit = {},
) {
    val busy = isPosting || trimProgress != null
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        val cover = frames.frames.minByOrNull { kotlin.math.abs(it.timeMs - range.startMs) }
        if (cover != null) {
            Image(
                bitmap = cover.image,
                contentDescription = "Video to post",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().testTag("creator_video_preview")
            )
        }
        player()
        CreatorIconButton(close, "Discard video", onClick = onBack, enabled = !busy, modifier = Modifier.padding(16.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            if (problem != null) {
                AppText(
                    text = problem,
                    style = TextStyle(color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            } else {
                VideoTrimRangeSelector(
                    frames = frames,
                    range = range,
                    onRangeChange = { if (!busy) onRangeChange(it) },
                    maxDurationMs = maxDurationMs,
                    modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 12.dp).testTag("creator_trim_bar")
                )
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppText(
                        text = if (durationMs > 0) {
                            "${formatClock(range.startMs)} – ${formatClock(range.endMs)} · ${(range.durationMs + 500) / 1000}s"
                        } else {
                            "Loading video…"
                        },
                        style = TextStyle(color = Color.White, fontSize = 13.sp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("creator_trim_label")
                    )
                }
                if (trimProgress != null) {
                    LinearProgressIndicator(
                        progress = { trimProgress },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    )
                }
            }
            CaptionBar(
                caption = caption,
                isBusy = busy,
                onSend = onPost,
                sendEnabled = problem == null && durationMs > 0,
            )
        }
    }
}

private data class VideoReviewPreviewState(
    val frames: VideoFramesState,
    val range: TrimRange,
    val trimProgress: Float? = null,
    val problem: String? = null,
)

private class StatusVideoReviewContentPreviewProvider : PreviewParameterProvider<VideoReviewPreviewState> {
    override val values = sequenceOf(
        // A 20 s camera video, all kept.
        VideoReviewPreviewState(CreatorPreview.frames(loaded = 10, durationMs = 20_000), TrimRange(0, 20_000)),
        // A long gallery video: the first 30 s are selected, frames still loading.
        VideoReviewPreviewState(CreatorPreview.frames(loaded = 5, durationMs = 95_000), TrimRange(0, 30_000)),
        // Trimming the middle part.
        VideoReviewPreviewState(CreatorPreview.frames(loaded = 10, durationMs = 95_000), TrimRange(40_000, 62_000), trimProgress = 0.45f),
        // Unreadable video.
        VideoReviewPreviewState(CreatorPreview.frames(loaded = 0, durationMs = 0), TrimRange(0, 0), problem = "Can't read this video"),
    )
}

@Preview
@Composable
private fun StatusVideoReviewContentPreview(@PreviewParameter(StatusVideoReviewContentPreviewProvider::class) state: VideoReviewPreviewState) {
    AppPreview {
        StatusVideoReviewContent(
            frames = state.frames,
            durationMs = state.frames.durationMs,
            range = state.range,
            maxDurationMs = 30_000,
            onRangeChange = {},
            caption = rememberTextFieldState(),
            trimProgress = state.trimProgress,
            isPosting = false,
            problem = state.problem,
            onPost = {},
            onBack = {},
            modifier = Modifier.size(width = 300.dp, height = 560.dp)
        )
    }
}
