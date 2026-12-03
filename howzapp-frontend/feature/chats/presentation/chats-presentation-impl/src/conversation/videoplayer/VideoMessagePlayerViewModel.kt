package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import MediaPlayerWrapper
import MediaRequest
import PlaybackStatus
import PlayerCommand
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveMediaDownloadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObtainVideoMessageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * Plays the video of one message.
 *
 * - **Source:** chosen once, when the screen opens (see [resolveVideoSource]): the downloaded
 *   file, else the url. A download that finishes or is cancelled while watching changes nothing
 *   here; the download state itself is shown by the screen from the same database record the
 *   message bubble uses (`rememberMediaDownload`), so both always agree.
 * - **Fallback:** when the downloaded file cannot be played, it is played from the url instead (once).
 * - **Player:** owned by this ViewModel, not by a composition, so the screen can change size or
 *   host (e.g. minimized) without restarting the video. Released in [onCleared].
 */
@KoinViewModel
internal class VideoMessagePlayerViewModel(
    @Provided private val obtainVideoMessageUseCase: ObtainVideoMessageUseCase,
    @Provided private val observeMediaDownloadUseCase: ObserveMediaDownloadUseCase,
    @InjectedParam private val conversationId: String,
    @InjectedParam private val messageId: String,
    private val playerFactory: () -> MediaPlayerWrapper = ::createVideoPlayer,
) : ViewModel() {

    private val _state = MutableStateFlow<VideoPlayerUiState>(VideoPlayerUiState.Loading)
    val state: StateFlow<VideoPlayerUiState> = _state.asStateFlow()

    /** The player, or null while loading and where video cannot be played. */
    var player: MediaPlayerWrapper? = null
        private set

    private var media: Media? = null
    private var request: MediaRequest? = null
    private var fellBackToUrl = false

    init {
        viewModelScope.launch { open() }
    }

    private suspend fun open() {
        val video = obtainVideoMessageUseCase(conversationId, messageId)
        if (video == null) {
            _state.value = VideoPlayerUiState.NotFound
            return
        }
        media = video.media
        val status = observeMediaDownloadUseCase(video.media.id.id).first()
        request = resolveVideoSource(video.media, status)
        player = runCatching(playerFactory).getOrNull()

        _state.value = VideoPlayerUiState.Ready(
            media = video.media,
            caption = video.caption,
            durationSeconds = video.durationSeconds,
            playsFromDevice = request?.isOnDevice == true,
            playbackSupported = player != null
        )
        load()
        player?.let { watchErrors(it) }
    }

    private fun load() {
        val media = media ?: return
        val request = request ?: return
        player?.dispatch(PlayerCommand.Load(trackId = media.id.id, request = request, autoPlay = true))
    }

    private fun watchErrors(player: MediaPlayerWrapper) {
        viewModelScope.launch {
            snapshotFlow { player.playbackState.value.error }
                .filterNotNull()
                .collect { onPlayerError() }
        }
    }

    private fun onPlayerError() {
        val media = media ?: return
        if (request?.isOnDevice == true && !fellBackToUrl) {
            fellBackToUrl = true
            request = MediaRequest.Video(media.url)
            (_state.value as? VideoPlayerUiState.Ready)?.let { _state.value = it.copy(playsFromDevice = false) }
            load()
        }
    }

    fun togglePlay() {
        val player = player ?: return
        val playback = player.playbackState.value
        when {
            playback.isPlaying -> player.dispatch(PlayerCommand.Pause)
            playback.status == PlaybackStatus.ENDED -> {
                player.dispatch(PlayerCommand.SeekTo(0))
                player.dispatch(PlayerCommand.Play)
            }
            else -> player.dispatch(PlayerCommand.Play)
        }
    }

    fun seekTo(positionMs: Long) {
        player?.dispatch(PlayerCommand.SeekTo(positionMs.coerceAtLeast(0)))
    }

    fun toggleMute() {
        val player = player ?: return
        player.dispatch(PlayerCommand.SetMuted(!player.playbackState.value.isMuted))
    }

    /** Loads the current source again after an error. */
    fun retry() = load()

    override fun onCleared() = release()

    internal fun release() {
        player?.dispatch(PlayerCommand.Release)
        player = null
    }
}

@Immutable
internal sealed interface VideoPlayerUiState {
    data object Loading : VideoPlayerUiState

    /** The message is unknown, was deleted, or is not a video. */
    data object NotFound : VideoPlayerUiState

    data class Ready(
        val media: Media,
        val caption: String?,
        val durationSeconds: Int,
        /** True when played from the downloaded file, false when streamed. */
        val playsFromDevice: Boolean,
        /** False where video playback does not exist (desktop). */
        val playbackSupported: Boolean,
    ) : VideoPlayerUiState
}
