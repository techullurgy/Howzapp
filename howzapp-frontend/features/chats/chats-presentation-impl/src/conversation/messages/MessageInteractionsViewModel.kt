package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReactionEmojis
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ToggleMessageReactionUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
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
    @Provided private val toggleMessageReactionUseCase: ToggleMessageReactionUseCase,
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
            // While selecting, a double tap is just a tap; otherwise it toggles the user's like.
            is MessageEvent.DoubleTapped -> if (selectedMessageIds.value.isNotEmpty()) {
                mediator.toggleMessageSelection(event.message)
            } else if (event.message.canBeReactedTo()) {
                viewModelScope.launch {
                    toggleMessageReactionUseCase(event.message.conversationId, event.message.id, MessageReactionEmojis.LIKE)
                }
            }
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

    /** Only stored, not deleted messages: an unsent one (`outbox_…`) has no server copy to react to yet. */
    private fun MessageUiItem.canBeReactedTo(): Boolean = !deleted && !id.startsWith("outbox_")
}
