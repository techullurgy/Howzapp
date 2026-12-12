package com.techullurgy.howzapp.feature.profile.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.techullurgy.howzapp.feature.profile.db.entities.PrivacySettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrivacySettingsDao {
    @Upsert
    suspend fun upsert(settings: PrivacySettingsEntity)

    /** The stored settings; null until loaded from the server. */
    @Query("SELECT * FROM PrivacySettingsEntity WHERE id = 0")
    fun observe(): Flow<PrivacySettingsEntity?>
}
