package com.techullurgy.howzapp.feature.status.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.status.db.entities.StatusViewerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StatusViewerDao {
    @Upsert
    suspend fun upsertAll(viewers: List<StatusViewerEntity>)

    /** Newest viewer first. */
    @Query("SELECT * FROM StatusViewerEntity WHERE statusId = :statusId ORDER BY viewedAt DESC, viewerId ASC")
    fun observeViewers(statusId: String): Flow<List<StatusViewerEntity>>
}
