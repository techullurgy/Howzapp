package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageActionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingMessageActionDao {
    /** Replaces an unsent change of the same kind to the same message. */
    @Upsert
    suspend fun upsert(action: PendingMessageActionEntity)

    /** Unsent changes, oldest first. */
    @Query("SELECT * FROM PendingMessageActionEntity ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<PendingMessageActionEntity>>

    /** Removes a sent change, unless a newer one replaced it meanwhile (that one still has to be sent). */
    @Query("DELETE FROM PendingMessageActionEntity WHERE `key` = :key AND createdAt = :createdAt")
    suspend fun deleteIfUnchanged(key: String, createdAt: Long)
}
