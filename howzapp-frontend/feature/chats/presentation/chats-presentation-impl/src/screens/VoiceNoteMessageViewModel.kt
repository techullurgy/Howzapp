package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Scope

@Scope(ConversationScope::class)
@KoinViewModel
internal class VoiceNoteMessageViewModel(
    private val audioCoordinator: ConversationAudioCoordinator,
    @InjectedParam private val messageId: String,
    @InjectedParam private val audioUrl: String,
) : ViewModel() {

    val state: StateFlow<VoiceNoteUiState> = combine(
        audioCoordinator.activeAudioMessageId,
        audioCoordinator.isAudioPlaying,
        audioCoordinator.audioPlaybackState
    ) { activeId, isAudioPlaying, playback ->
        val isThisTrack = activeId == messageId
        VoiceNoteUiState(
            isPlaying = isThisTrack && (playback.activeTrackId == messageId && playback.isPlaying || isAudioPlaying && playback.activeTrackId == null),
            elapsedMs = if (isThisTrack && playback.activeTrackId == messageId) playback.currentPositionMs else 0L,
            durationMs = if (isThisTrack && playback.activeTrackId == messageId) playback.durationMs else 0L,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VoiceNoteUiState()
    )

    fun togglePlayback() {
        audioCoordinator.togglePlayback(messageId, audioUrl)
    }

    fun seekTo(positionMs: Long) {
        audioCoordinator.seekTo(messageId, positionMs)
    }
}

@Immutable
internal data class VoiceNoteUiState(
    val isPlaying: Boolean = false,
    val elapsedMs: Long = 0L,
    val durationMs: Long = 0L,
)
