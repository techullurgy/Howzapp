package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import PlaybackState
import PlaybackStatus
import PlayerError
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadBinding
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer.VideoMessagePlayerContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer.VideoPlayerUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

internal data class VideoPlayerScreenState(
    val state: VideoPlayerUiState,
    val playback: PlaybackState = PlaybackState(),
    val download: MediaDownloadStatus = MediaDownloadStatus.NotDownloaded,
)

/** Every state of the full-screen video message player. */
internal class VideoMessagePlayerScreenStates : ScreenPreviewParameterProvider<VideoPlayerScreenState>() {
    private val ready = VideoPlayerUiState.Ready(
        media = ChatPreview.media("video_1", "video/mp4", 12_000_000),
        caption = "Look at this", durationSeconds = 74, playsFromDevice = false, playbackSupported = true
    )
    private val playing = PlaybackState(status = PlaybackStatus.READY, isPlaying = true, currentPositionMs = 20_000, durationMs = 74_000)

    override val cases = listOf(
        "Loading" shows VideoPlayerScreenState(VideoPlayerUiState.Loading),
        "Video not found" shows VideoPlayerScreenState(VideoPlayerUiState.NotFound),
        "Opening" shows VideoPlayerScreenState(ready, PlaybackState(status = PlaybackStatus.IDLE)),
        "Buffering" shows VideoPlayerScreenState(ready, PlaybackState(status = PlaybackStatus.BUFFERING, isBuffering = true, durationMs = 74_000)),
        "Streaming" shows VideoPlayerScreenState(ready, playing),
        "Paused" shows VideoPlayerScreenState(ready, playing.copy(isPlaying = false)),
        "Muted" shows VideoPlayerScreenState(ready, playing.copy(isMuted = true)),
        "Streaming while downloading" shows VideoPlayerScreenState(ready, playing, MediaDownloadStatus.Downloading(0.4f)),
        "Download failed" shows VideoPlayerScreenState(ready, playing, MediaDownloadStatus.Failed("HTTP 404")),
        "Playing from the device" shows VideoPlayerScreenState(
            ready.copy(playsFromDevice = true), playing, MediaDownloadStatus.Downloaded("/media/v.mp4")
        ),
        "Ended" shows VideoPlayerScreenState(ready, playing.copy(status = PlaybackStatus.ENDED, isPlaying = false, currentPositionMs = 74_000)),
        "No caption" shows VideoPlayerScreenState(ready.copy(caption = null), playing),
        "Network error" shows VideoPlayerScreenState(ready, PlaybackState(error = PlayerError.Network("Network error"), durationMs = 74_000)),
        "Playback not supported (desktop)" shows VideoPlayerScreenState(ready.copy(playbackSupported = false)),
    )
}

@Preview
@Composable
private fun VideoMessagePlayerScreenPreview(
    @PreviewParameter(VideoMessagePlayerScreenStates::class) case: ScreenPreviewCase<VideoPlayerScreenState>,
) = VideoMessagePlayerScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun VideoMessagePlayerScreenPreviewBody(case: ScreenPreviewCase<VideoPlayerScreenState>) {
    ScreenPreview(case) { screen ->
        VideoMessagePlayerContent(
            state = screen.state,
            playback = screen.playback,
            download = MediaDownloadBinding(screen.download) {},
            onTogglePlay = {}, onSeek = {}, onToggleMute = {}, onRetry = {}, onClose = {},
        )
    }
}
