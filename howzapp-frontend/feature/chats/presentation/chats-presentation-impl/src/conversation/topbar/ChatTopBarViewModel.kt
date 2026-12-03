package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserPresenceUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.unknownUser
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ConversationUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ParticipantInfoUiItem

@OptIn(ExperimentalCoroutinesApi::class)
@Scope(ConversationScope::class)
@KoinViewModel
internal class ChatTopBarViewModel(
    @Provided obtainUserFromUserIdUseCase: ObtainUserFromUserIdUseCase,
    @Provided observeConversationUseCase: ObserveConversationUseCase,
    @Provided private val observeUserPresenceUseCase: ObserveUserPresenceUseCase,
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

    /** In a direct chat the peer's presence is kept live while the top bar is shown. */
    private val conversationWithPresenceFlow = conversationFlow.flatMapLatest { conversation ->
        if (conversation is ConversationUiItem.Direct) {
            observeUserPresenceUseCase(conversation.to.userId)
                .map { presence -> conversation.copy(to = conversation.to.copy(onlineStatus = presence)) }
                .onStart { emit(conversation) }
        } else {
            flowOf(conversation)
        }
    }

    val state: StateFlow<ChatTopBarUiState> = combine(
        conversationWithPresenceFlow,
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
