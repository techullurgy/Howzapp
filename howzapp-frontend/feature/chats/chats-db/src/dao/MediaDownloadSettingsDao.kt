package com.techullurgy.howzapp.feature.chats.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.chats.db.entities.MediaDownloadSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDownloadSettingsDao {

    @Upsert
    suspend fun upsert(settings: MediaDownloadSettingsEntity)

    @Query("SELECT * FROM MediaDownloadSettingsEntity WHERE id = 0")
    suspend fun find(): MediaDownloadSettingsEntity?

    @Query("SELECT * FROM MediaDownloadSettingsEntity WHERE id = 0")
    fun observe(): Flow<MediaDownloadSettingsEntity?>
}
