package com.techullurgy.howzapp.feature.status.presentation.impl.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusFeedUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * Which users the viewer pages through, and which page it opens on.
 *
 * The order is taken once, when the viewer opens: users sorted by their most recent status.
 * Statuses posted or expiring while the viewer is open do not reorder the pages under the
 * viewer's finger; each page keeps its own statuses up to date (see [UserStatusViewModel]).
 *
 * @param startUserId whose statuses to open first; blank starts with the first user.
 */
@KoinViewModel
internal class StatusFeedViewModel(
    @Provided observeStatusFeedUseCase: ObserveStatusFeedUseCase,
    @InjectedParam private val startUserId: String,
) : ViewModel() {

    val state: StateFlow<StatusFeedUiState> = flow {
        val userIds = observeStatusFeedUseCase().first().map { it.userId }
        emit(
            if (userIds.isEmpty()) {
                StatusFeedUiState.Empty
            } else {
                StatusFeedUiState.Ready(
                    userIds = userIds,
                    startPage = userIds.indexOf(startUserId).coerceAtLeast(0)
                )
            }
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, StatusFeedUiState.Loading)
}

@Immutable
internal sealed interface StatusFeedUiState {
    data object Loading : StatusFeedUiState
    data object Empty : StatusFeedUiState
    data class Ready(val userIds: List<String>, val startPage: Int) : StatusFeedUiState
}
