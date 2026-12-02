package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import com.techullurgy.howzapp.feature.chats.presentation.impl.models.MessageUiItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Scope
import org.koin.core.annotation.Scoped

internal class ConversationScope

@Scope(ConversationScope::class)
@Scoped
internal class ConversationMediator {

    private val _replyToMessage = MutableStateFlow<MessageUiItem?>(null)
    val replyToMessage: StateFlow<MessageUiItem?> = _replyToMessage.asStateFlow()

    private val _selectedMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedMessageIds: StateFlow<Set<String>> = _selectedMessageIds.asStateFlow()

    private val _scrollToMessageEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val scrollToMessageEvents: SharedFlow<String> = _scrollToMessageEvents.asSharedFlow()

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
    }

    fun clearSelection() {
        _selectedMessageIds.value = emptySet()
    }

    fun requestScrollToMessage(messageId: String) {
        _scrollToMessageEvents.tryEmit(messageId)
    }
}
