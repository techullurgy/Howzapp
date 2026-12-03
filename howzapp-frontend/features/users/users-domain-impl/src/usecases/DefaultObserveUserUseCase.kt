package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveUserUseCase(
    @Provided private val usersRepository: UsersRepository,
) : ObserveUserUseCase {
    override operator fun invoke(userId: UserId): Flow<User?> = usersRepository.observeUser(userId)
}
