package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.status.domain.api.usecases.DiscardFailedStatusUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObservePendingStatusUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusFeedUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.RetryFailedStatusUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided
import kotlin.time.Clock

/** The status list: the feed grouped into own / unseen / seen, plus the status being posted. */
@KoinViewModel
internal class StatusEntryListViewModel(
    @Provided observeStatusFeedUseCase: ObserveStatusFeedUseCase,
    @Provided observePendingStatusUseCase: ObservePendingStatusUseCase,
    @Provided private val obtainUserFromUserIdUseCase: ObtainUserFromUserIdUseCase,
    @Provided private val obtainOwnerUserUseCase: ObtainOwnerUserUseCase,
    @Provided private val retryFailedStatusUseCase: RetryFailedStatusUseCase,
    @Provided private val discardFailedStatusUseCase: DiscardFailedStatusUseCase,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<StatusEntryListUiState> = combine(
        observeStatusFeedUseCase(),
        observePendingStatusUseCase()
    ) { feed, pending ->
        val owner = obtainOwnerUserUseCase()
        val users = feed
            .map { it.userId }
            .distinct()
            .mapNotNull { id -> obtainUserFromUserIdUseCase(UserId(id))?.let { id to it } }
            .toMap<String, User>()

        buildStatusEntryList(
            feed = feed,
            users = users,
            ownerId = owner?.userId?.id,
            ownerAvatarUrl = owner?.profileUrl,
            pending = pending,
            now = clock.now()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatusEntryListUiState()
    )

    fun onRetry(outboxId: String) {
        viewModelScope.launch { retryFailedStatusUseCase(outboxId) }
    }

    fun onDiscard(outboxId: String) {
        viewModelScope.launch { discardFailedStatusUseCase(outboxId) }
    }
}
