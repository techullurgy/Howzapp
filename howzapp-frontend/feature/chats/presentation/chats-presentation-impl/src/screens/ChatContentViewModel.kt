package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.GetFirstUnreadOffsetUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveForPagedMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveUnreadMessagesCountUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ResolveMessageOffsetUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.OwnerMetadata
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Scope

@OptIn(ExperimentalCoroutinesApi::class)
@Scope(ConversationScope::class)
@KoinViewModel
internal class ChatContentViewModel(
    @Provided obtainUserFromUserIdUseCase: ObtainUserFromUserIdUseCase,
    @Provided observeUnreadMessagesCountUseCase: ObserveUnreadMessagesCountUseCase,
    @Provided observeForPagedMessagesUseCase: ObserveForPagedMessagesUseCase,
    @Provided private val getFirstUnreadOffsetUseCase: GetFirstUnreadOffsetUseCase,
    @Provided private val resolveMessageOffsetUseCase: ResolveMessageOffsetUseCase,
    private val mediator: ConversationMediator,
    @InjectedParam private val conversationId: String,
) : ViewModel() {

    private val anchorOffsetFlow = MutableStateFlow<Int?>(null)

    val selectedMessageIds = mediator.selectedMessageIds

    val messages = combine(
        observeUnreadMessagesCountUseCase(conversationId),
        anchorOffsetFlow.filterNotNull().flatMapLatest { initialOffset ->
            observeForPagedMessagesUseCase(
                conversationId = conversationId,
                initialOffset = initialOffset
            )
        }
    ) { unreadCount, pagedMessages ->
        pagedMessages
            .map<ConversationMessage, ListItem> {
                val user = obtainUserFromUserIdUseCase(it.senderId)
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

    fun onMessageLongPress(messageId: String) {
        mediator.toggleMessageSelection(messageId)
    }

    fun onReplyToMessage(message: MessageUiItem) {
        mediator.selectReplyTarget(message)
    }
}
