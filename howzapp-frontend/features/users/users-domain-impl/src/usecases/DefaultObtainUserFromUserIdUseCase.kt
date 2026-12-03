package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/** The stored user; the signed-in user is the OWNER row. */
@Factory
internal class DefaultObtainUserFromUserIdUseCase(
    @Provided private val usersRepository: UsersRepository,
) : ObtainUserFromUserIdUseCase {
    override suspend operator fun invoke(userId: UserId): User? = usersRepository.findUser(userId)
}
