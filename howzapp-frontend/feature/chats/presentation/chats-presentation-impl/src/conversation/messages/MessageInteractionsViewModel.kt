package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteFailedOutboxMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.RetryFailedOutboxMessageUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope

/**
 * Handles [MessageEvent]s, the gestures and actions every message shares. Anything that concerns
 * more than one message (selection, the reply target, jumping to a message) is kept by the
 * conversation's [ConversationMediator], so the top bar and input bar see the same state.
 */
@Scope(ConversationScope::class)
@KoinViewModel
internal class MessageInteractionsViewModel(
    @Provided private val retryFailedOutboxMessageUseCase: RetryFailedOutboxMessageUseCase,
    @Provided private val deleteFailedOutboxMessageUseCase: DeleteFailedOutboxMessageUseCase,
    private val mediator: ConversationMediator,
) : ViewModel() {

    val selectedMessageIds: StateFlow<Set<String>> = mediator.selectedMessageIds

    fun onEvent(event: MessageEvent) {
        when (event) {
            // While anything is selected a tap toggles selection; otherwise the bubble ignores it
            // (its content handles its own taps).
            is MessageEvent.Tapped -> if (selectedMessageIds.value.isNotEmpty()) {
                mediator.toggleMessageSelection(event.message)
            }
            is MessageEvent.LongPressed -> mediator.toggleMessageSelection(event.message)
            is MessageEvent.SwipedToReply -> mediator.selectReplyTarget(event.message)
            is MessageEvent.ReplyQuoteClicked -> mediator.requestScrollToMessage(event.replyToMessageId)
            is MessageEvent.RetryPendingClicked -> viewModelScope.launch {
                retryFailedOutboxMessageUseCase(event.outboxId)
            }
            is MessageEvent.DeletePendingClicked -> viewModelScope.launch {
                deleteFailedOutboxMessageUseCase(event.outboxId)
            }
        }
    }
}
