package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import kotlin.time.Instant
import kotlin.time.Clock
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteMessagesForMeUseCase
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableStateFlow
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.toMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.ref
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.StarMessagesUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationNavigationRequest
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.memberIds
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.observeUserMap
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserPresenceUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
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
    @Provided observeUsersUseCase: ObserveUsersUseCase,
    @Provided observeConversationUseCase: ObserveConversationUseCase,
    @Provided private val observeUserPresenceUseCase: ObserveUserPresenceUseCase,
    @Provided private val starMessagesUseCase: StarMessagesUseCase,
    @Provided private val deleteMessagesUseCase: DeleteMessagesUseCase,
    @Provided private val deleteMessagesForMeUseCase: DeleteMessagesForMeUseCase,
    private val mediator: ConversationMediator,
    @InjectedParam private val conversationId: String,
    /** The time selection rules are checked against (edit and delete windows). */
    private val now: () -> Instant = { Clock.System.now() },
) : ViewModel() {

    /** The conversation with its people, re-built whenever one of them is stored or changes. */
    private val conversationFlow = observeConversationUseCase(conversationId)
        .flatMapLatest { conversation ->
            if (conversation == null) return@flatMapLatest flowOf(null)
            observeUsersUseCase.observeUserMap(conversation.memberIds).map { users ->
                fun user(id: String) = users[UserId(id)] ?: unknownUser(id)
                when (conversation) {
                    is Conversation.Direct -> ConversationUiItem.Direct(
                        conversationId = conversationId,
                        to = user(conversation.to)
                    )
                    is Conversation.Group -> ConversationUiItem.Group(
                        conversationId = conversationId,
                        title = conversation.title,
                        avatarUrl = conversation.avatarUrl,
                        createdAt = conversation.createdAt,
                        participants = conversation.participants.map {
                            ParticipantInfoUiItem(
                                user = user(it.userId),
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

    private data class Progress(val confirmDelete: Boolean = false, val working: Boolean = false)

    private val progress = MutableStateFlow(Progress())

    val state: StateFlow<ChatTopBarUiState> = combine(
        conversationWithPresenceFlow,
        mediator.selectedMessageIds,
        mediator.selectedMessages,
        progress,
    ) { conversation, selectedIds, selectedMessages, progress ->
        val actions = selectionActions(selectedMessages.values, selectedIds.size, now())
        ChatTopBarUiState(
            conversation = conversation,
            selectedCount = selectedIds.size,
            isSelectionMode = selectedIds.isNotEmpty(),
            canReplyToSelection = actions.canReply,
            actions = actions,
            isConfirmingDelete = progress.confirmDelete && actions.canDelete,
            isWorking = progress.working,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatTopBarUiState()
    )

    /** The header of a group was tapped: the screen opens the group's info. */
    fun openGroupInfo() {
        if (state.value.conversation is ConversationUiItem.Group) {
            mediator.requestNavigation(ConversationNavigationRequest.OpenGroupInfo)
        }
    }

    fun clearSelection() {
        mediator.clearSelection()
    }

    /** The top bar's menu: starred messages of this chat. */
    fun openStarredMessages() = mediator.requestNavigation(ConversationNavigationRequest.OpenStarredMessages)

    /**
     * Edits the one selected message and leaves selection mode: your text in the composer, your poll in the poll
     * editor.
     */
    fun editSelection() {
        val actions = state.value.actions
        if (!actions.canEdit) return
        val message = mediator.selectedMessages.value.values.single()
        if (actions.editsPoll) {
            mediator.requestNavigation(ConversationNavigationRequest.OpenEditPoll(message.id))
        } else {
            mediator.selectEditTarget(message)
        }
        mediator.clearSelection()
    }

    /** Stars the selected messages, or unstars them when all of them are starred, then leaves selection mode. */
    fun toggleStarOnSelection() {
        val actions = state.value.actions
        if (!actions.canStar) return
        val messages = mediator.selectedMessages.value.values.map { it.ref }
        mediator.clearSelection()
        send { starMessagesUseCase(messages, starred = !actions.unstars) }
    }

    fun requestDeleteSelection() {
        if (state.value.actions.canDelete) progress.update { it.copy(confirmDelete = true) }
    }

    fun dismissDelete() = progress.update { if (it.working) it else it.copy(confirmDelete = false) }

    /** Deletes the selected messages for yourself (asked first): gone at once, sent when connected. */
    fun deleteSelectionForMe() {
        if (!state.value.actions.canDeleteForMe) return
        val messages = mediator.selectedMessages.value.values.map { it.ref }
        mediator.clearSelection()
        progress.update { Progress() }
        viewModelScope.launch { deleteMessagesForMeUseCase(messages) }
    }

    /** Deletes the selected messages for everyone (asked first) and leaves selection mode. */
    fun confirmDeleteSelection() {
        if (!state.value.actions.canDeleteForEveryone) return
        val messages = mediator.selectedMessages.value.values.map { it.ref }
        send {
            deleteMessagesUseCase(messages).also { mediator.clearSelection() }
        }
    }

    private fun send(action: suspend () -> MessageActionResult) {
        if (progress.value.working) return
        progress.update { it.copy(working = true) }
        mediator.reportActionError(null)
        viewModelScope.launch {
            val result = action()
            progress.update { Progress() }
            mediator.reportActionError((result as? MessageActionResult.Failed)?.error?.toMessage())
        }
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
    val actions: SelectionActions = SelectionActions(),
    /** Asking "Delete for everyone?" for the selection. */
    val isConfirmingDelete: Boolean = false,
    /** A star or delete is being sent. */
    val isWorking: Boolean = false,
)
