package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationSummariesUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/** The conversations list: names and the signed-in user are resolved here, texts in the mappers. */
@KoinViewModel
internal class ConversationListViewModel(
    @Provided observeConversationSummariesUseCase: ObserveConversationSummariesUseCase,
    @Provided private val obtainUserFromUserIdUseCase: ObtainUserFromUserIdUseCase,
    @Provided private val obtainOwnerUserUseCase: ObtainOwnerUserUseCase,
) : ViewModel() {

    val state: StateFlow<ConversationListUiState> = observeConversationSummariesUseCase()
        .map { summaries ->
            val ownerId = obtainOwnerUserUseCase()?.userId?.id
            val users = summaries
                .flatMap { it.requiredUserIds() }
                .toSet()
                .mapNotNull { id -> obtainUserFromUserIdUseCase(UserId(id))?.let { id to it } }
                .toMap<String, User>()

            ConversationListUiState(
                isLoading = false,
                items = summaries.map { it.toListItemUi(ownerId, users) }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ConversationListUiState()
        )
}
