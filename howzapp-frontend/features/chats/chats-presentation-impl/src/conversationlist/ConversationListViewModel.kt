package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationSummariesUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.observeUserMap
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * The conversations list: names and the signed-in user are observed here (so a name fetched later shows up at once),
 * texts are made in the mappers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@KoinViewModel
internal class ConversationListViewModel(
    @Provided observeConversationSummariesUseCase: ObserveConversationSummariesUseCase,
    @Provided observeUsersUseCase: ObserveUsersUseCase,
    @Provided observeOwnerUserUseCase: ObserveOwnerUserUseCase,
) : ViewModel() {

    private val filter = MutableStateFlow(ConversationFilter.All)

    private val allItems = observeConversationSummariesUseCase()
        .flatMapLatest { summaries ->
            val ids = summaries.flatMap { it.requiredUserIds() }.map(::UserId)
            combine(observeOwnerUserUseCase(), observeUsersUseCase.observeUserMap(ids)) { owner, users ->
                val byId = users.mapKeys { it.key.id }
                summaries.map { it.toListItemUi(owner?.userId?.id, byId) }
            }
        }

    val state: StateFlow<ConversationListUiState> = combine(allItems, filter) { items, filter ->
        ConversationListUiState(
            isLoading = false,
            items = when (filter) {
                ConversationFilter.All -> items
                ConversationFilter.Unread -> items.filter { it.unreadCount > 0 }
            },
            filter = filter,
            totalCount = items.size,
            unreadCount = items.count { it.unreadCount > 0 },
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ConversationListUiState()
        )

    /** Shows only the conversations that pass [value] (the filter chips above the list). */
    fun onFilterChange(value: ConversationFilter) {
        filter.value = value
    }
}
