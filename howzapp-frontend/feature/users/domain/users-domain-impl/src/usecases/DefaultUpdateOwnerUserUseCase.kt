package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.UpdateOwnerUserUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultUpdateOwnerUserUseCase(
    @Provided private val usersRepository: UsersRepository,
) : UpdateOwnerUserUseCase {
    override suspend operator fun invoke(profile: OwnerProfile) = usersRepository.updateOwner(profile)
}
