package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import kotlinx.coroutines.flow.distinctUntilChanged
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.observeUserMap
import com.techullurgy.howzapp.feature.chats.domain.api.models.memberIds
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.GetFirstUnreadOffsetUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.MarkMessagesAsReadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationOutboxMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveForPagedMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveUnreadMessagesCountUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ResolveMessageOffsetUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.instantFormatToString
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.toLocalDateTime
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingMessageUiItem
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope

/**
 * The message list's data: paged messages with separators, the unsent messages, where the list is
 * anchored (first unread, or a message jumped to via the mediator) and read reporting. Message
 * events are handled by [MessageInteractionsViewModel] and the items' own ViewModels.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Scope(ConversationScope::class)
@KoinViewModel
internal class ChatContentViewModel(
    @Provided private val obtainUserFromUserIdUseCase: ObtainUserFromUserIdUseCase,
    @Provided observeUsersUseCase: ObserveUsersUseCase,
    @Provided observeConversationUseCase: ObserveConversationUseCase,
    @Provided observeUnreadMessagesCountUseCase: ObserveUnreadMessagesCountUseCase,
    @Provided observeForPagedMessagesUseCase: ObserveForPagedMessagesUseCase,
    @Provided private val getFirstUnreadOffsetUseCase: GetFirstUnreadOffsetUseCase,
    @Provided private val resolveMessageOffsetUseCase: ResolveMessageOffsetUseCase,
    @Provided observeConversationOutboxMessagesUseCase: ObserveConversationOutboxMessagesUseCase,
    @Provided private val markMessagesAsReadUseCase: MarkMessagesAsReadUseCase,
    private val mediator: ConversationMediator,
    @InjectedParam private val conversationId: String,
) : ViewModel() {

    private val anchorOffsetFlow = MutableStateFlow<Int?>(null)

    /** Unsent messages, newest first, shown below the sent ones. */
    val pendingMessages: StateFlow<List<PendingMessageUiItem>> =
        observeConversationOutboxMessagesUseCase(conversationId)
            .map { it.toPendingMessageUiItems() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var lastSeenSeqNo = Long.MIN_VALUE

    /** Cached first, so combining it with the other flows below never collects one page stream twice. */
    private val pagedMessages = anchorOffsetFlow.filterNotNull().flatMapLatest { initialOffset ->
        observeForPagedMessagesUseCase(
            conversationId = conversationId,
            initialOffset = initialOffset
        )
    }.cachedIn(viewModelScope)

    /** The conversation's people, observed so a sender's name fetched later shows up at once. */
    private val members = observeConversationUseCase(conversationId)
        .map { it?.memberIds.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { observeUsersUseCase.observeUserMap(it) }

    val messages = combine(
        observeUnreadMessagesCountUseCase(conversationId),
        pagedMessages,
        members,
    ) { unreadCount, pagedMessages, members ->
        pagedMessages
            .map<ConversationMessage, ListItem> {
                // You and former members are not among the members: read them from the store.
                val user = members[it.senderId] ?: obtainUserFromUserIdUseCase(it.senderId)
                ListItem.MessageListItem(
                    message = it.toMessageUiItem(user)
                )
            }.insertSeparators { before, after ->
                // DESC order + reverseLayout = true:
                // `before` is newer (visually below), `after` is older (visually above).
                val isTopOfHistory = before != null && after == null
                val isMiddle = before != null && after != null

                val extractMessageReadStatusOrNull: (OwnerMetadata) -> OwnerMetadata.MessageReadStatus? =
                    { (it as? OwnerMetadata.Person.Other)?.readStatus }

                when {
                    isTopOfHistory -> {
                        val oldest = before as ListItem.MessageListItem
                        val dateSep = ListItem.Separator.DateSeparator(
                            instantFormatToString(oldest.message.timestamp)
                        )
                        if (extractMessageReadStatusOrNull(oldest.message.owner) == OwnerMetadata.MessageReadStatus.UNREAD) {
                            ListItem.Separator.Combined(
                                separators = listOf(
                                    dateSep,
                                    ListItem.Separator.UnreadMessagesSeparator(unreadCount)
                                )
                            )
                        } else {
                            dateSep
                        }
                    }
                    isMiddle -> {
                        val newer = before as ListItem.MessageListItem
                        val older = after as ListItem.MessageListItem

                        val newerReadStatus = extractMessageReadStatusOrNull(newer.message.owner)
                        val olderReadStatus = extractMessageReadStatusOrNull(older.message.owner)

                        val shouldShowUnreadSeparator =
                            newerReadStatus == OwnerMetadata.MessageReadStatus.UNREAD &&
                                (olderReadStatus == null || olderReadStatus == OwnerMetadata.MessageReadStatus.READ)

                        val newerDate = newer.message.timestamp.toLocalDateTime().date
                        val olderDate = older.message.timestamp.toLocalDateTime().date

                        val shouldShowDateSeparator = newerDate != olderDate

                        when {
                            shouldShowDateSeparator && shouldShowUnreadSeparator -> {
                                ListItem.Separator.Combined(
                                    separators = listOf(
                                        ListItem.Separator.DateSeparator(
                                            instantFormatToString(newer.message.timestamp)
                                        ),
                                        ListItem.Separator.UnreadMessagesSeparator(unreadCount)
                                    )
                                )
                            }
                            shouldShowDateSeparator -> {
                                ListItem.Separator.DateSeparator(
                                    instantFormatToString(newer.message.timestamp)
                                )
                            }
                            shouldShowUnreadSeparator -> {
                                ListItem.Separator.UnreadMessagesSeparator(unreadCount)
                            }
                            else -> null
                        }
                    }
                    else -> null
                }
            }
    }.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            anchorOffsetFlow.value = getFirstUnreadOffsetUseCase(conversationId) ?: 0
        }

        mediator.scrollToMessageEvents
            .onEach { messageId -> jumpToMessage(messageId) }
            .launchIn(viewModelScope)
    }

    fun jumpToMessage(messageId: String) {
        viewModelScope.launch {
            resolveMessageOffsetUseCase(conversationId, messageId)?.let { offset ->
                anchorOffsetFlow.value = offset
            }
        }
    }

    /** The newest incoming message on screen; everything up to it counts as read. */
    fun onIncomingMessagesSeen(upToSeqNo: Long) {
        if (upToSeqNo <= lastSeenSeqNo) return
        lastSeenSeqNo = upToSeqNo
        viewModelScope.launch { markMessagesAsReadUseCase(conversationId, upToSeqNo) }
    }
}
