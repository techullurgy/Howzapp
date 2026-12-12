package com.techullurgy.howzapp.feature.chats.data

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase

/** A [ResolveUsersUseCase] for tests that don't look at users: knows nobody, records what was asked. */
class NoUserLookup : ResolveUsersUseCase {
    val requested = mutableListOf<List<UserId>>()

    override suspend fun invoke(userIds: List<UserId>): List<User> {
        requested += userIds
        return emptyList()
    }
}
