package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.AudioPlayback
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationAudioCoordinator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope

/**
 * One voice note's view of the conversation's audio. It holds no player: it only observes
 * [ConversationAudioCoordinator.playback] and asks the coordinator to play, pause or seek.
 * Lives as long as the voice note item is in composition; playback continues without it.
 */
@Scope(ConversationScope::class)
@KoinViewModel
internal class VoiceNoteMessageViewModel(
    @Provided private val audioCoordinator: ConversationAudioCoordinator,
    @InjectedParam private val messageId: String,
    /** Absolute path of the downloaded audio file. */
    @InjectedParam private val localPath: String,
) : ViewModel() {

    val state: StateFlow<VoiceNoteUiState> = audioCoordinator.playback
        .map { it.toVoiceNoteUiState() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = audioCoordinator.playback.value.toVoiceNoteUiState()
        )

    fun play() = audioCoordinator.play(messageId, localPath)

    fun pause() = audioCoordinator.pause(messageId)

    fun togglePlayback() = audioCoordinator.togglePlayback(messageId, localPath)

    fun seekTo(positionMs: Long) = audioCoordinator.seekTo(messageId, positionMs)

    private fun AudioPlayback.toVoiceNoteUiState(): VoiceNoteUiState =
        if (activeMessageId == messageId) {
            VoiceNoteUiState(isPlaying = isPlaying, elapsedMs = positionMs, durationMs = durationMs)
        } else {
            VoiceNoteUiState()
        }
}

@Immutable
internal data class VoiceNoteUiState(
    val isPlaying: Boolean = false,
    val elapsedMs: Long = 0L,
    val durationMs: Long = 0L,
)
