package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import DefaultMediaPlayerWrapper
import MediaPlayerWrapper
import PlayerConfig
import VideoScalingMode
import mediaPlatformContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import androidx.compose.runtime.CompositionLocalProvider
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview

/**
 * Creates the player of a video status. Players are created inside the video's composition and
 * released when it leaves, so there is never one without a video on screen. Replaced in tests.
 */
internal val LocalStatusPlayerFactory = staticCompositionLocalOf<() -> MediaPlayerWrapper> {
    {
        DefaultMediaPlayerWrapper(
            context = mediaPlatformContext(),
            config = PlayerConfig(videoScalingMode = VideoScalingMode.FIT)
        )
    }
}

/**
 * What a status shows.
 *
 * @param isRunning whether the status is playing; a video or voice status follows it.
 * @param onBufferingChanged reports a video or recording that is loading or stalled, so the progress waits.
 */
@Composable
internal fun StatusContentView(
    content: StatusContent,
    isRunning: Boolean,
    onBufferingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (content) {
        is StatusContent.Text -> StatusTextContent(content.text, content.backgroundColor, modifier)
        is StatusContent.Image -> StatusImageContent(content.media.url, content.caption, modifier)
        is StatusContent.Video -> StatusVideoContent(
            url = content.media.url,
            caption = content.caption,
            isRunning = isRunning,
            onBufferingChanged = onBufferingChanged,
            modifier = modifier
        )
        is StatusContent.Audio -> StatusAudioContent(
            url = content.media.url,
            durationSeconds = content.durationSeconds,
            isRunning = isRunning,
            onBufferingChanged = onBufferingChanged,
            modifier = modifier
        )
    }
}

private class StatusContentPreviewProvider : PreviewParameterProvider<StatusContent> {
    override val values = sequenceOf(
        StatusPreview.text,
        StatusPreview.longTextContent,
        StatusPreview.image,
        StatusPreview.imageWithCaption,
        StatusPreview.video,
        StatusPreview.videoWithCaption,
        StatusPreview.audio,
    )
}

@Preview
@Composable
private fun StatusContentViewPreview(@PreviewParameter(StatusContentPreviewProvider::class) content: StatusContent) {
    AppPreview {
        CompositionLocalProvider(LocalStatusPlayerFactory provides { error("No video player in previews") }) {
            StatusContentView(content, isRunning = true, onBufferingChanged = {}, modifier = Modifier.size(width = 240.dp, height = 400.dp))
        }
    }
}
