package com.techullurgy.howzapp.feature.users.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId

/** The users with [userIds], fetching the ones not stored yet (stored as OTHER); unknown ids are left out. */
interface ResolveUsersUseCase {
    suspend operator fun invoke(userIds: List<UserId>): List<User>
}
