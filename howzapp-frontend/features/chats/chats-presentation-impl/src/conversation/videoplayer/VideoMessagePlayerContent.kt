package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import PlaybackState
import PlayerError
import PlaybackStatus
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadBinding
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.ProgressRing
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.formatFileSize
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview

/**
 * The player screen, stateless. Fills the size it is given. [surface] draws the video (a slot so
 * previews and tests need no player). The download control shows [download], the same state the
 * message bubble shows.
 */
@Composable
internal fun VideoMessagePlayerContent(
    state: VideoPlayerUiState,
    playback: PlaybackState,
    download: MediaDownloadBinding,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleMute: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    surface: @Composable (Modifier) -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (state) {
            VideoPlayerUiState.Loading -> Unit
            VideoPlayerUiState.NotFound -> {
                Message("This video is no longer available")
                VideoPlayerTopBar(false, MediaDownloadStatus.Unsupported, {}, onClose, Modifier.align(Alignment.TopStart))
            }
            is VideoPlayerUiState.Ready -> {
                if (state.playbackSupported) {
                    surface(Modifier.fillMaxSize())
                    val loading = playback.error == null &&
                        (playback.isBuffering || playback.status == PlaybackStatus.IDLE || playback.status == PlaybackStatus.BUFFERING)
                    if (loading) Box(Modifier.align(Alignment.Center).size(48.dp)) { ProgressRing(null) }
                } else {
                    Message("Video playback is not supported here")
                }

                VideoPlayerTopBar(
                    playsFromDevice = state.playsFromDevice,
                    downloadStatus = download.status,
                    onDownloadAction = download.onAction,
                    onClose = onClose,
                    sizeLabel = formatFileSize(state.media.sizeBytes),
                    modifier = Modifier.align(Alignment.TopStart)
                )

                if (state.playbackSupported) {
                    VideoPlayerControls(
                        playback = playback,
                        fallbackDurationMs = state.durationSeconds * 1000L,
                        onTogglePlay = onTogglePlay,
                        onSeek = onSeek,
                        onToggleMute = onToggleMute,
                        onRetry = onRetry,
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Message(text: String) {
    AppText(
        text = text,
        style = TextStyle(color = Color.White, textAlign = TextAlign.Center),
        modifier = Modifier.align(Alignment.Center).padding(32.dp)
    )
}

private data class PlayerContentPreviewState(
    val state: VideoPlayerUiState,
    val playback: PlaybackState = PlaybackState(),
    val download: MediaDownloadStatus = MediaDownloadStatus.NotDownloaded,
)

private class PlayerContentPreviewProvider : PreviewParameterProvider<PlayerContentPreviewState> {
    private val ready = VideoPlayerUiState.Ready(
        media = ChatPreview.media("video_1", "video/mp4", 12_000_000),
        caption = "Look at this", durationSeconds = 74, playsFromDevice = false, playbackSupported = true
    )
    private val playing = PlaybackState(status = PlaybackStatus.READY, isPlaying = true, currentPositionMs = 20_000, durationMs = 74_000)

    override val values = sequenceOf(
        PlayerContentPreviewState(VideoPlayerUiState.Loading),
        PlayerContentPreviewState(VideoPlayerUiState.NotFound),
        PlayerContentPreviewState(ready, PlaybackState(status = PlaybackStatus.IDLE)), // opening
        PlayerContentPreviewState(ready, playing), // streaming, not downloaded
        PlayerContentPreviewState(ready, playing, MediaDownloadStatus.Downloading(0.04f)), // streaming while downloading
        PlayerContentPreviewState(ready.copy(playsFromDevice = true), playing, MediaDownloadStatus.Downloaded("/media/v.mp4")),
        PlayerContentPreviewState(ready, PlaybackState(error = PlayerError.Network("Network error"), durationMs = 74_000)),
        PlayerContentPreviewState(ready.copy(playbackSupported = false)),
    )
}

@Preview
@Composable
private fun VideoMessagePlayerContentPreview(@PreviewParameter(PlayerContentPreviewProvider::class) preview: PlayerContentPreviewState) {
    AppPreview {
        VideoMessagePlayerContent(
            state = preview.state,
            playback = preview.playback,
            download = MediaDownloadBinding(preview.download) {},
            onTogglePlay = {}, onSeek = {}, onToggleMute = {}, onRetry = {}, onClose = {},
            modifier = Modifier.size(width = 360.dp, height = 640.dp)
        )
    }
}
