package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationAudioCoordinator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.MessageItemViewModel
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope

internal sealed interface VoiceMessageEvent {
    /** Play from [localPath] (the downloaded file), or pause if this item is playing. */
    data class TogglePlayback(val localPath: String) : VoiceMessageEvent
    data class Play(val localPath: String) : VoiceMessageEvent
    data object Pause : VoiceMessageEvent
    data class SeekTo(val positionMs: Long) : VoiceMessageEvent
}

/** A voice note's ViewModel: plays, pauses and seeks it through the conversation's audio player. Voice-note-only behaviour (playback speed, a "heard" marker, …) is added here. */
@Scope(ConversationScope::class)
@KoinViewModel
internal class VoiceMessageViewModel(
    @Provided audioCoordinator: ConversationAudioCoordinator,
    @InjectedParam messageId: String,
) : PlayableAudioItemViewModel(audioCoordinator, messageId),
    MessageItemViewModel<AudioPlaybackUiState, VoiceMessageEvent> {

    override fun onEvent(event: VoiceMessageEvent) {
        when (event) {
            is VoiceMessageEvent.TogglePlayback -> togglePlayback(event.localPath)
            is VoiceMessageEvent.Play -> play(event.localPath)
            VoiceMessageEvent.Pause -> pause()
            is VoiceMessageEvent.SeekTo -> seekTo(event.positionMs)
        }
    }
}
