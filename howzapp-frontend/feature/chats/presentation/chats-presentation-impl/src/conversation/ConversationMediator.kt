package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _replyToMessage = MutableStateFlow<MessageUiItem?>(null)
    val replyToMessage: StateFlow<MessageUiItem?> = _replyToMessage.asStateFlow()

    private val _selectedMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedMessageIds: StateFlow<Set<String>> = _selectedMessageIds.asStateFlow()

    // Selected messages whose content is known (selected from the list), for actions like reply.
    private val _selectedMessages = MutableStateFlow<Map<String, MessageUiItem>>(emptyMap())
    val selectedMessages: StateFlow<Map<String, MessageUiItem>> = _selectedMessages.asStateFlow()

    private val _scrollToMessageEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val scrollToMessageEvents: SharedFlow<String> = _scrollToMessageEvents.asSharedFlow()

    private val _navigationRequests = MutableSharedFlow<ConversationNavigationRequest>(extraBufferCapacity = 16)
    val navigationRequests: SharedFlow<ConversationNavigationRequest> = _navigationRequests.asSharedFlow()

    fun selectReplyTarget(message: MessageUiItem) {
        _replyToMessage.value = message
    }

    fun clearReplyTarget() {
        _replyToMessage.value = null
    }

    fun toggleMessageSelection(messageId: String) {
        _selectedMessageIds.update { current ->
            if (messageId in current) current - messageId else current + messageId
        }
        _selectedMessages.update { it - messageId }
    }

    fun toggleMessageSelection(message: MessageUiItem) {
        val selected = message.id !in _selectedMessageIds.value
        _selectedMessageIds.update { if (selected) it + message.id else it - message.id }
        _selectedMessages.update { if (selected) it + (message.id to message) else it - message.id }
    }

    fun clearSelection() {
        _selectedMessageIds.value = emptySet()
        _selectedMessages.value = emptyMap()
    }

    fun requestScrollToMessage(messageId: String) {
        _scrollToMessageEvents.tryEmit(messageId)
    }

    fun requestNavigation(request: ConversationNavigationRequest) {
        _navigationRequests.tryEmit(request)
    }
}
