package com.techullurgy.howzapp.feature.users.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.users.db.entities.UserEntity
import kotlin.time.Instant

@Dao
interface UserDao {
    @Upsert
    suspend fun upsertUser(user: UserEntity)

    @Query("SELECT * FROM UserEntity WHERE userId = :userId")
    suspend fun findUser(userId: String): UserEntity?

    /** The signed-in user, if their row is stored. */
    @Query("SELECT * FROM UserEntity WHERE userExistType = 'OWNER' LIMIT 1")
    suspend fun findOwner(): UserEntity?

    @Query("SELECT lastSeenTime FROM UserEntity WHERE userId = :userId")
    suspend fun findLastSeen(userId: String): Instant?

    /** Only users already stored are updated. */
    @Query("UPDATE UserEntity SET lastSeenTime = :lastSeen WHERE userId = :userId")
    suspend fun updateLastSeen(userId: String, lastSeen: Instant)
}