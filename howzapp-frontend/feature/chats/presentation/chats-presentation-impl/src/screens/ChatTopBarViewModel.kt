package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.ConversationUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.ParticipantInfoUiItem
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope

@Scope(ConversationScope::class)
@KoinViewModel
internal class ChatTopBarViewModel(
    @Provided obtainUserFromUserIdUseCase: ObtainUserFromUserIdUseCase,
    @Provided observeConversationUseCase: ObserveConversationUseCase,
    private val mediator: ConversationMediator,
    @InjectedParam private val conversationId: String,
) : ViewModel() {

    private val conversationFlow = observeConversationUseCase(conversationId)
        .map { conversation ->
            conversation?.let {
                when (conversation) {
                    is Conversation.Direct -> ConversationUiItem.Direct(
                        conversationId = conversationId,
                        to = obtainUserFromUserIdUseCase(UserId(conversation.to))
                            ?: unknownUser(conversation.to)
                    )
                    is Conversation.Group -> ConversationUiItem.Group(
                        conversationId = conversationId,
                        title = conversation.title,
                        avatarUrl = conversation.avatarUrl,
                        createdAt = conversation.createdAt,
                        participants = conversation.participants.map {
                            ParticipantInfoUiItem(
                                user = obtainUserFromUserIdUseCase(UserId(it.userId))
                                    ?: unknownUser(it.userId),
                                joinedAt = it.joinedAt,
                                type = it.type
                            )
                        }
                    )
                }
            }
        }

    val state: StateFlow<ChatTopBarUiState> = combine(
        conversationFlow,
        mediator.selectedMessageIds,
        mediator.selectedMessages
    ) { conversation, selectedIds, selectedMessages ->
        ChatTopBarUiState(
            conversation = conversation,
            selectedCount = selectedIds.size,
            isSelectionMode = selectedIds.isNotEmpty(),
            canReplyToSelection = selectedIds.size == 1 && selectedMessages.size == 1
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatTopBarUiState()
    )

    fun clearSelection() {
        mediator.clearSelection()
    }

    /** Replies to the one selected message and leaves selection mode. */
    fun replyToSelection() {
        val message = mediator.selectedMessages.value.values.singleOrNull() ?: return
        mediator.selectReplyTarget(message)
        mediator.clearSelection()
    }
}

@Immutable
internal data class ChatTopBarUiState(
    val conversation: ConversationUiItem? = null,
    val selectedCount: Int = 0,
    val isSelectionMode: Boolean = false,
    val canReplyToSelection: Boolean = false,
)
