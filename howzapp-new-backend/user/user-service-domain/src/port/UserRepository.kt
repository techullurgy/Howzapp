package com.techullurgy.howzapp.server.user.domain.port

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.model.User

interface UserRepository {
    suspend fun findById(userId: UserId): User?

    /** The users among [userIds] that exist (any order). */
    suspend fun findByIds(userIds: Collection<UserId>): List<User>

    suspend fun findByPhone(phone: String): User?

    /** Stores [user] unless one with its id or phone exists; returns whether it was stored (idempotent creation). */
    suspend fun insertIfAbsent(user: User): Boolean

    /** Saves the profile and privacy fields of an existing user. */
    suspend fun update(user: User)
}
