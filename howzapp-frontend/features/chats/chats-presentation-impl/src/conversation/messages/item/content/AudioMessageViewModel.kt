package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationAudioCoordinator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.MessageItemViewModel
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope

internal sealed interface AudioMessageEvent {
    /** Play from [localPath] (the downloaded file), or pause if this item is playing. */
    data class TogglePlayback(val localPath: String) : AudioMessageEvent
    data class Play(val localPath: String) : AudioMessageEvent
    data object Pause : AudioMessageEvent
    data class SeekTo(val positionMs: Long) : AudioMessageEvent
}

/** An audio file's ViewModel (music, recordings sent as files): plays, pauses and seeks it through the conversation's audio player, like a voice note. */
@Scope(ConversationScope::class)
@KoinViewModel
internal class AudioMessageViewModel(
    @Provided audioCoordinator: ConversationAudioCoordinator,
    @InjectedParam messageId: String,
) : PlayableAudioItemViewModel(audioCoordinator, messageId),
    MessageItemViewModel<AudioPlaybackUiState, AudioMessageEvent> {

    override fun onEvent(event: AudioMessageEvent) {
        when (event) {
            is AudioMessageEvent.TogglePlayback -> togglePlayback(event.localPath)
            is AudioMessageEvent.Play -> play(event.localPath)
            AudioMessageEvent.Pause -> pause()
            is AudioMessageEvent.SeekTo -> seekTo(event.positionMs)
        }
    }
}
