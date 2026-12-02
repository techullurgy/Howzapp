package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationOutboxMessagesUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.MessageUiItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope

@Scope(ConversationScope::class)
@KoinViewModel
internal class ChatInputViewModel(
    @Provided observeConversationOutboxMessagesUseCase: ObserveConversationOutboxMessagesUseCase,
    private val mediator: ConversationMediator,
    @InjectedParam private val conversationId: String,
) : ViewModel() {

    private val draftText = MutableStateFlow("")

    val state: StateFlow<ChatInputUiState> = combine(
        draftText,
        mediator.replyToMessage,
        observeConversationOutboxMessagesUseCase(conversationId)
    ) { draft, replyTo, outboxMessages ->
        ChatInputUiState(
            draftText = draft,
            replyTo = replyTo,
            pendingMessages = outboxMessages
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatInputUiState()
    )

    fun onDraftChanged(text: String) {
        draftText.value = text
    }

    fun onClearReply() {
        mediator.clearReplyTarget()
    }

    fun onJumpToReply() {
        mediator.replyToMessage.value?.let { reply ->
            mediator.requestScrollToMessage(reply.id)
        }
    }
}

@Immutable
internal data class ChatInputUiState(
    val draftText: String = "",
    val replyTo: MessageUiItem? = null,
    val pendingMessages: List<OutboxMessage> = emptyList(),
)
