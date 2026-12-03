package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObtainOwnerUserUseCase(
    @Provided private val usersRepository: UsersRepository,
) : ObtainOwnerUserUseCase {
    override suspend operator fun invoke(): User? = usersRepository.findOwner()
}
