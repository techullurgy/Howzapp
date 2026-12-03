package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusFeedUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided
import kotlin.time.Clock

/**
 * Groups the stored statuses by user, drops the expired ones and sorts the users by their most
 * recent status. The feed re-emits when the next status expires, so a status disappears at its
 * 24 hours even though the stored row is deleted a little later by the expiry observer.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
internal class DefaultObserveStatusFeedUseCase(
    @Provided private val statusRepository: StatusRepository,
    private val clock: Clock = Clock.System,
) : ObserveStatusFeedUseCase {

    override fun invoke(): Flow<List<UserStatuses>> =
        statusRepository.observeStatuses()
            .flatMapLatest { stored -> activeFeedOver(stored) }
            .distinctUntilChanged()

    private fun activeFeedOver(stored: List<StatusItem>): Flow<List<UserStatuses>> = flow {
        while (true) {
            val now = clock.now()
            val active = stored.filter { it.isActiveAt(now) }
            emit(active.toFeed())

            val nextExpiry = active.minOfOrNull { it.expiresAt } ?: return@flow
            delay(nextExpiry - now)
        }
    }
}

internal fun List<StatusItem>.toFeed(): List<UserStatuses> =
    groupBy { it.userId }
        .map { (userId, items) ->
            UserStatuses(
                userId = userId,
                items = items.sortedWith(compareBy({ it.createdAt }, { it.id }))
            )
        }
        .sortedWith(compareByDescending<UserStatuses> { it.latestAt }.thenBy { it.userId })
