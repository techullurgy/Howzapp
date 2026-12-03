package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.AudioPlayback
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationAudioCoordinator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Shared playback behaviour of the audio message types (voice notes, audio files). It holds no
 * player: it observes [ConversationAudioCoordinator.playback] (one player per conversation, so
 * starting one item stops the other) and asks the coordinator to play, pause or seek. Playback
 * continues when the item, and so this ViewModel, leaves composition.
 */
internal abstract class PlayableAudioItemViewModel(
    private val audioCoordinator: ConversationAudioCoordinator,
    private val messageId: String,
) : ViewModel() {

    val state: StateFlow<AudioPlaybackUiState> = audioCoordinator.playback
        .map { it.toUiState() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = audioCoordinator.playback.value.toUiState()
        )

    /** Plays the downloaded file at [localPath]; the player plays files on the device only. */
    protected fun play(localPath: String) = audioCoordinator.play(messageId, localPath)

    protected fun pause() = audioCoordinator.pause(messageId)

    protected fun togglePlayback(localPath: String) = audioCoordinator.togglePlayback(messageId, localPath)

    protected fun seekTo(positionMs: Long) = audioCoordinator.seekTo(messageId, positionMs)

    private fun AudioPlayback.toUiState(): AudioPlaybackUiState =
        if (activeMessageId == messageId) {
            AudioPlaybackUiState(isPlaying = isPlaying, elapsedMs = positionMs, durationMs = durationMs)
        } else {
            AudioPlaybackUiState()
        }
}

/** One audio item's part of the conversation's playback; all zero while another item is playing. */
@Immutable
internal data class AudioPlaybackUiState(
    val isPlaying: Boolean = false,
    val elapsedMs: Long = 0L,
    val durationMs: Long = 0L,
)
