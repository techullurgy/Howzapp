package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import PlaybackState
import VideoSurface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IVideoMessagePlayerScreen
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadBinding
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.rememberMediaDownload
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import org.koin.core.parameter.parametersOf

@Factory
internal class IVideoMessagePlayerScreenImpl : IVideoMessagePlayerScreen {
    @Composable
    override operator fun invoke(conversationId: String, messageId: String, onClose: () -> Unit) {
        VideoMessagePlayerScreen(conversationId, messageId, onClose)
    }
}

/**
 * Wires [VideoMessagePlayerViewModel] (source + player) and the media's download state to
 * [VideoMessagePlayerContent]. The download state comes from `rememberMediaDownload`, the same
 * database-backed source the message bubble uses, so a download started or cancelled here shows in
 * the chat and the other way round.
 */
@Composable
internal fun VideoMessagePlayerScreen(
    conversationId: String,
    messageId: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<VideoMessagePlayerViewModel>(
        key = "video_$conversationId$messageId",
        parameters = { parametersOf(conversationId, messageId) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val player = viewModel.player

    val download = (state as? VideoPlayerUiState.Ready)
        ?.let { rememberMediaDownload(conversationId, it.media) }
        ?: MediaDownloadBinding.None

    VideoMessagePlayerContent(
        state = state,
        playback = player?.playbackState?.value ?: PlaybackState(),
        download = download,
        onTogglePlay = viewModel::togglePlay,
        onSeek = viewModel::seekTo,
        onToggleMute = viewModel::toggleMute,
        onRetry = viewModel::retry,
        onClose = onClose,
        modifier = modifier,
        surface = { surfaceModifier -> player?.let { VideoSurface(wrapper = it, modifier = surfaceModifier) } }
    )
}
