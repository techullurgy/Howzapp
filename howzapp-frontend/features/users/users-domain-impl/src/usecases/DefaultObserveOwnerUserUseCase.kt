package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveOwnerUserUseCase(
    @Provided private val usersRepository: UsersRepository,
) : ObserveOwnerUserUseCase {
    override operator fun invoke(): Flow<User?> = usersRepository.observeOwner()
}
