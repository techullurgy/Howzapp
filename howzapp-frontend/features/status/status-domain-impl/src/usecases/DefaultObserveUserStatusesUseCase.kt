package com.techullurgy.howzapp.feature.status.domain.impl.usecases

import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusFeedUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveUserStatusesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveUserStatusesUseCase(
    @Provided private val observeStatusFeedUseCase: ObserveStatusFeedUseCase,
) : ObserveUserStatusesUseCase {
    override fun invoke(userId: String): Flow<UserStatuses?> =
        observeStatusFeedUseCase()
            .map { feed -> feed.firstOrNull { it.userId == userId } }
            .distinctUntilChanged()
}
