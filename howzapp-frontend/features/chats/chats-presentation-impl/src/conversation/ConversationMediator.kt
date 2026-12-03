package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Scope
import org.koin.core.annotation.Scoped
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem

internal class ConversationScope

/** A request from inside the conversation to leave it for another screen; the screen performs it. */
internal sealed interface ConversationNavigationRequest {
    data class OpenVideo(val messageId: String) : ConversationNavigationRequest
}

@Scope(ConversationScope::class)
@Scoped
internal class ConversationMediator {

    val replyToMessage: StateFlow<MessageUiItem?>
        field = MutableStateFlow<MessageUiItem?>(null)

    val selectedMessageIds: StateFlow<Set<String>>
        field = MutableStateFlow<Set<String>>(emptySet())

    // Selected messages whose content is known (selected from the list), for actions like reply.
    val selectedMessages: StateFlow<Map<String, MessageUiItem>>
        field = MutableStateFlow<Map<String, MessageUiItem>>(emptyMap())

    val scrollToMessageEvents: SharedFlow<String>
        field = MutableSharedFlow<String>(extraBufferCapacity = 16)

    val navigationRequests: SharedFlow<ConversationNavigationRequest>
        field = MutableSharedFlow<ConversationNavigationRequest>(extraBufferCapacity = 16)

    fun selectReplyTarget(message: MessageUiItem) {
        replyToMessage.value = message
    }

    fun clearReplyTarget() {
        replyToMessage.value = null
    }

    fun toggleMessageSelection(messageId: String) {
        selectedMessageIds.update { current ->
            if (messageId in current) current - messageId else current + messageId
        }
        selectedMessages.update { it - messageId }
    }

    fun toggleMessageSelection(message: MessageUiItem) {
        val selected = message.id !in selectedMessageIds.value
        selectedMessageIds.update { if (selected) it + message.id else it - message.id }
        selectedMessages.update { if (selected) it + (message.id to message) else it - message.id }
    }

    fun clearSelection() {
        selectedMessageIds.value = emptySet()
        selectedMessages.value = emptyMap()
    }

    fun requestScrollToMessage(messageId: String) {
        scrollToMessageEvents.tryEmit(messageId)
    }

    fun requestNavigation(request: ConversationNavigationRequest) {
        navigationRequests.tryEmit(request)
    }
}
