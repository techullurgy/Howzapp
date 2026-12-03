package com.techullurgy.howzapp.feature.status.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.techullurgy.howzapp.feature.status.db.entities.StatusViewReceiptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StatusViewReceiptDao {
    /** @return the row id, or -1 when a receipt for this status is already queued (or sent). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(receipt: StatusViewReceiptEntity): Long

    @Query("SELECT * FROM StatusViewReceiptEntity WHERE isSent = 0 ORDER BY viewedAt ASC, statusId ASC")
    fun observeUnsent(): Flow<List<StatusViewReceiptEntity>>

    @Query("UPDATE StatusViewReceiptEntity SET isSent = 1 WHERE statusId = :statusId")
    suspend fun markSent(statusId: String)
}
