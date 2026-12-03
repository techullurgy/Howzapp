package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveUsersUseCase(
    @Provided private val usersRepository: UsersRepository,
) : ObserveUsersUseCase {
    override operator fun invoke(userIds: List<UserId>): Flow<List<User>> =
        if (userIds.isEmpty()) flowOf(emptyList()) else usersRepository.observeUsers(userIds.distinct())
}
