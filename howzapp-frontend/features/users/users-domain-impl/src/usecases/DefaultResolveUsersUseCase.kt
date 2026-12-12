package com.techullurgy.howzapp.feature.users.domain.impl.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultResolveUsersUseCase(
    @Provided private val usersRepository: UsersRepository,
) : ResolveUsersUseCase {
    override suspend operator fun invoke(userIds: List<UserId>): List<User> =
        if (userIds.isEmpty()) emptyList() else usersRepository.resolveUsers(userIds.distinct())
}
