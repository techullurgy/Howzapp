package com.techullurgy.howzapp.feature.status.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.status.db.entities.StatusEntity
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface StatusDao {

    /** Re-saving a status keeps what this device knows about it (it is replaced as a whole). */
    @Upsert
    suspend fun upsertAll(statuses: List<StatusEntity>)

    @Query("SELECT * FROM StatusEntity WHERE statusId = :statusId")
    suspend fun find(statusId: String): StatusEntity?

    /** Every stored status, oldest first. Expired rows are filtered by the domain. */
    @Query("SELECT * FROM StatusEntity ORDER BY createdAt ASC, statusId ASC")
    fun observeAll(): Flow<List<StatusEntity>>

    @Query("SELECT MAX(createdAt) FROM StatusEntity")
    suspend fun findLatestCreatedAt(): Instant?

    @Query("SELECT statusId FROM StatusEntity WHERE statusId IN (:ids)")
    suspend fun findExistingIds(ids: List<String>): List<String>

    @Query("UPDATE StatusEntity SET seenByMe = 1 WHERE statusId = :statusId")
    suspend fun markSeen(statusId: String)

    /** The soonest expiry of any stored status, null when there are none. */
    @Query("SELECT MIN(expiresAt) FROM StatusEntity")
    fun observeEarliestExpiry(): Flow<Instant?>

    /** Viewers of an expired status go with it (foreign-key cascade). */
    @Query("DELETE FROM StatusEntity WHERE expiresAt <= :now")
    suspend fun deleteExpired(now: Instant): Int
}
