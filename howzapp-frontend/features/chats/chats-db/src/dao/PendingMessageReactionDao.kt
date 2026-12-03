package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageReactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingMessageReactionDao {
    @Upsert
    suspend fun upsert(reaction: PendingMessageReactionEntity)

    /** Unsent reaction changes, oldest first: they must reach the server in the order they were made. */
    @Query("SELECT * FROM PendingMessageReactionEntity WHERE isDone = 0 ORDER BY createdAt ASC")
    fun observeIncomplete(): Flow<List<PendingMessageReactionEntity>>

    @Query("UPDATE PendingMessageReactionEntity SET isDone = 1 WHERE id = :id")
    suspend fun markDone(id: String)
}
