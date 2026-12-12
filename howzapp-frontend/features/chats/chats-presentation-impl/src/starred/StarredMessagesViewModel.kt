package com.techullurgy.howzapp.feature.chats.presentation.impl.starred

import com.techullurgy.howzapp.feature.chats.presentation.impl.common.ConversationJumps
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveStarredMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.StarMessagesUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.observeUserMap
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.instantFormatToString
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.previewText
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.toMessage
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/** A chat's starred messages (live from the database: unstarring removes a row once the server agreed). */
@OptIn(ExperimentalCoroutinesApi::class)
@KoinViewModel
internal class StarredMessagesViewModel(
    @Provided observeStarredMessagesUseCase: ObserveStarredMessagesUseCase,
    @Provided observeUsersUseCase: ObserveUsersUseCase,
    @Provided observeOwnerUserUseCase: ObserveOwnerUserUseCase,
    @Provided private val starMessagesUseCase: StarMessagesUseCase,
    private val jumps: ConversationJumps,
    @InjectedParam private val conversationId: String,
) : ViewModel() {

    private data class Progress(val unstarring: String? = null, val error: MessageActionError? = null)

    private val progress = MutableStateFlow(Progress())

    private val items = observeStarredMessagesUseCase(conversationId).flatMapLatest { messages ->
        combine(
            observeOwnerUserUseCase(),
            observeUsersUseCase.observeUserMap(messages.map { it.senderId }),
        ) { owner, users ->
            messages.map { message ->
                val sender = users[message.senderId]
                StarredMessageUi(
                    messageId = message.id.id,
                    seqNo = message.seqNo,
                    senderName = if (message.senderId == owner?.userId) "You" else sender?.displayName ?: message.senderId.id,
                    senderAvatarUrl = sender?.profileUrl,
                    preview = message.content.previewText { id -> users[UserId(id)]?.displayName ?: id },
                    dayLabel = instantFormatToString(message.timestamp),
                )
            }
        }
    }

    val state: StateFlow<StarredMessagesUiState> = combine(items, progress) { items, progress ->
        StarredMessagesUiState(
            isLoading = false,
            items = items,
            unstarring = progress.unstarring,
            error = progress.error?.toMessage(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StarredMessagesUiState())

    /** Tapping a starred message: the chat shows it once this screen is closed. */
    fun onOpen(item: StarredMessageUi) = jumps.request(conversationId, item.messageId)

    fun onUnstar(item: StarredMessageUi) {
        if (progress.value.unstarring != null) return
        progress.update { Progress(unstarring = item.messageId) }
        viewModelScope.launch {
            val result = starMessagesUseCase(listOf(MessageRef(conversationId, item.messageId, item.seqNo)), starred = false)
            progress.update { Progress(error = (result as? MessageActionResult.Failed)?.error) }
        }
    }
}
