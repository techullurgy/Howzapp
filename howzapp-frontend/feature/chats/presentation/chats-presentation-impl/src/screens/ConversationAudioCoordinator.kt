package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import MediaPlayerWrapper
import MediaRequest
import PlaybackState
import PlaybackStatus
import PlayerCommand
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Scope
import org.koin.core.annotation.Scoped

@OptIn(ExperimentalCoroutinesApi::class)
@Scope(ConversationScope::class)
@Scoped
internal class ConversationAudioCoordinator(
    initialPlayerFactory: (() -> MediaPlayerWrapper)? = null,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) {
    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private var playerFactory: (() -> MediaPlayerWrapper)? = initialPlayerFactory
    private val mediaPlayerFlow = MutableStateFlow<MediaPlayerWrapper?>(null)

    private val _activeAudioMessageId = MutableStateFlow<String?>(null)
    val activeAudioMessageId: StateFlow<String?> = _activeAudioMessageId.asStateFlow()

    private val _isAudioPlaying = MutableStateFlow(false)
    val isAudioPlaying: StateFlow<Boolean> = _isAudioPlaying.asStateFlow()

    val audioPlaybackState: Flow<PlaybackState> = mediaPlayerFlow.flatMapLatest { player ->
        if (player == null) {
            flowOf(PlaybackState())
        } else {
            snapshotFlow { player.playbackState.value }
        }
    }

    init {
        audioPlaybackState
            .onEach { playback ->
                if (playback.status == PlaybackStatus.ENDED && mediaPlayerFlow.value != null) {
                    stopPlayback()
                }
            }
            .launchIn(scope)
    }

    fun attachPlayerFactory(factory: () -> MediaPlayerWrapper) {
        playerFactory = factory
    }

    fun togglePlayback(messageId: String, audioUrl: String) {
        if (_activeAudioMessageId.value == messageId) {
            val player = mediaPlayerFlow.value
            val currentlyPlaying = player?.playbackState?.value?.isPlaying ?: _isAudioPlaying.value
            if (currentlyPlaying) {
                player?.dispatch(PlayerCommand.Pause)
                _isAudioPlaying.value = false
            } else {
                player?.dispatch(PlayerCommand.Play)
                _isAudioPlaying.value = true
            }
        } else {
            _activeAudioMessageId.value = messageId
            val player = mediaPlayerFlow.value ?: playerFactory?.invoke()?.also {
                mediaPlayerFlow.value = it
            }
            _isAudioPlaying.value = true
            player?.dispatch(
                PlayerCommand.Load(
                    trackId = messageId,
                    request = MediaRequest.Audio(audioUrl),
                    autoPlay = true
                )
            )
        }
    }

    fun seekTo(messageId: String, positionMs: Long) {
        if (_activeAudioMessageId.value == messageId) {
            mediaPlayerFlow.value?.dispatch(PlayerCommand.SeekTo(positionMs))
        }
    }

    fun stopPlayback() {
        mediaPlayerFlow.value?.dispatch(PlayerCommand.Release)
        mediaPlayerFlow.value = null
        _activeAudioMessageId.value = null
        _isAudioPlaying.value = false
    }

    fun release() {
        stopPlayback()
        playerFactory = null
        scope.cancel()
    }
}
