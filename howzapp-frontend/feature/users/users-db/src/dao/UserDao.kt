package com.techullurgy.howzapp.feature.users.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.users.db.entities.UserEntity
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface UserDao {
    @Upsert
    suspend fun upsertUser(user: UserEntity)

    @Upsert
    suspend fun upsertUsers(users: List<UserEntity>)

    @Query("SELECT * FROM UserEntity WHERE userId = :userId")
    suspend fun findUser(userId: String): UserEntity?

    @Query("SELECT * FROM UserEntity WHERE userId IN (:userIds)")
    suspend fun findUsers(userIds: List<String>): List<UserEntity>

    /** The signed-in user, if their row is stored. */
    @Query("SELECT * FROM UserEntity WHERE userExistType = 'OWNER' LIMIT 1")
    suspend fun findOwner(): UserEntity?

    @Query("SELECT * FROM UserEntity WHERE userId = :userId")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM UserEntity WHERE userId IN (:userIds)")
    fun observeUsers(userIds: List<String>): Flow<List<UserEntity>>

    @Query("SELECT * FROM UserEntity WHERE userExistType = 'OWNER' LIMIT 1")
    fun observeOwner(): Flow<UserEntity?>

    /** Contacts by name (users without a name by phone number). */
    @Query("SELECT * FROM UserEntity WHERE userExistType = 'CONTACT' ORDER BY COALESCE(displayName, contact) COLLATE NOCASE")
    fun observeContacts(): Flow<List<UserEntity>>

    /** Contacts no longer in [contactIds] become ordinary users (their rows stay: chats may still show them). */
    @Query("UPDATE UserEntity SET userExistType = 'OTHER' WHERE userExistType = 'CONTACT' AND userId NOT IN (:contactIds)")
    suspend fun demoteContactsNotIn(contactIds: List<String>)

    /** Only one signed-in user: any other `OWNER` row (left from an earlier session) becomes an ordinary user. */
    @Query("UPDATE UserEntity SET userExistType = 'OTHER' WHERE userExistType = 'OWNER' AND userId != :ownerId")
    suspend fun demoteOwnersOtherThan(ownerId: String)

    /** Changes the signed-in user's profile; nothing happens until the `OWNER` row is stored. */
    @Query("UPDATE UserEntity SET displayName = :displayName, about = :about, avatarUrl = :avatarUrl WHERE userExistType = 'OWNER'")
    suspend fun updateOwnerProfile(displayName: String?, about: String?, avatarUrl: String?)

    @Query("SELECT lastSeenTime FROM UserEntity WHERE userId = :userId")
    suspend fun findLastSeen(userId: String): Instant?

    /** Only users already stored are updated. */
    @Query("UPDATE UserEntity SET lastSeenTime = :lastSeen WHERE userId = :userId")
    suspend fun updateLastSeen(userId: String, lastSeen: Instant)
}
