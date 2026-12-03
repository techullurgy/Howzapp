package com.techullurgy.howzapp.feature.users.domain.api.repositories

import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.flow.Flow

/**
 * The users table (the single writer of user rows) and the users API. Reads are local; the sync methods fetch from
 * the server and store the result. Stored users keep their last seen time and an `OWNER` row stays `OWNER`.
 */
interface UsersRepository {
    /** The id of the signed-in user, from the session; null while signed out. */
    fun observeSignedInUserId(): Flow<String?>

    fun observeUser(userId: UserId): Flow<User?>
    fun observeUsers(userIds: List<UserId>): Flow<List<User>>
    fun observeOwner(): Flow<User?>
    fun observeContacts(): Flow<List<User>>

    suspend fun findUser(userId: UserId): User?
    suspend fun findOwner(): User?

    /** The stored users among [userIds]; the others are fetched from the server and stored as `OTHER` first. */
    suspend fun resolveUsers(userIds: List<UserId>): List<User>

    /** Fetches the signed-in user's profile and stores it as the `OWNER` row. */
    suspend fun syncOwner(): Result<Unit>

    /** Fetches the contact list: listed users become `CONTACT`, contacts no longer listed become `OTHER`. */
    suspend fun syncContacts(): Result<Unit>

    /** Stores a pushed profile change of a user who is already stored (others are ignored). */
    suspend fun applyUserUpdate(user: User)

    /** Writes the signed-in user's confirmed profile into the `OWNER` row. */
    suspend fun updateOwner(profile: OwnerProfile)
}
