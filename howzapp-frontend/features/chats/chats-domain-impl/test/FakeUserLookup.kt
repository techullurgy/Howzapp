package com.techullurgy.howzapp.feature.chats.domain.impl

import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase

/**
 * A [ResolveUsersUseCase] that can store everyone except [unreachable] (as if the server, or the network, failed for
 * them) and records every request.
 */
class FakeUserLookup(private val unreachable: Set<String> = emptySet()) : ResolveUsersUseCase {
    val requested = mutableListOf<List<UserId>>()

    override suspend fun invoke(userIds: List<UserId>): List<User> {
        requested += userIds
        return userIds.filterNot { it.id in unreachable }.map { user(it) }
    }

    private fun user(id: UserId) = User(
        userId = id,
        profileUrl = null,
        userExistType = UserExistType.OTHER,
        contact = "+1555${id.id}",
        name = id.id,
        onlineStatus = UserOnlineStatus.None,
    )
}
