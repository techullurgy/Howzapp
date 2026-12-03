package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UserPresenceRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserPresenceUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveUserPresenceUseCase(
    @Provided private val userPresenceRepository: UserPresenceRepository,
) : ObserveUserPresenceUseCase {
    override operator fun invoke(userId: UserId): Flow<UserOnlineStatus> =
        userPresenceRepository.observePresence(userId)
}
