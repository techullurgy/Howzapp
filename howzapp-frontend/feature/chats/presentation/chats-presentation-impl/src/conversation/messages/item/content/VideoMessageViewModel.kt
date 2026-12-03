package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationNavigationRequest
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.MessageItemViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Scope

@Immutable
internal data class VideoMessageUiState(
    /** False for a message that is still being sent: it has no stored copy to open in the player. */
    val canOpen: Boolean,
)

internal sealed interface VideoMessageEvent {
    /** Open the video in the player (it streams or plays the downloaded file). */
    data object Open : VideoMessageEvent
}

/**
 * A video message's ViewModel. Opening asks the conversation screen (through the mediator) to
 * navigate to the player. The download chip is not handled here: downloads have their own
 * per-media ViewModel, shared with the player screen.
 */
@Scope(ConversationScope::class)
@KoinViewModel
internal class VideoMessageViewModel(
    private val mediator: ConversationMediator,
    @InjectedParam private val messageId: String,
) : ViewModel(), MessageItemViewModel<VideoMessageUiState, VideoMessageEvent> {

    private val _state = MutableStateFlow(VideoMessageUiState(canOpen = !messageId.startsWith(OUTBOX_ID_PREFIX)))
    override val state: StateFlow<VideoMessageUiState> = _state.asStateFlow()

    override fun onEvent(event: VideoMessageEvent) {
        when (event) {
            VideoMessageEvent.Open -> if (state.value.canOpen) {
                mediator.requestNavigation(ConversationNavigationRequest.OpenVideo(messageId))
            }
        }
    }

    private companion object {
        /** Ids of unsent messages (see toPendingMessageUiItems). */
        const val OUTBOX_ID_PREFIX = "outbox_"
    }
}
