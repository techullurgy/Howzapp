package com.techullurgy.howzapp.feature.chats.db.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.techullurgy.howzapp.feature.chats.db.models.MediaDownloadModeStored

/** The single settings row ([id] is always [ID]); no row means the default mode. */
@Entity
data class MediaDownloadSettingsEntity(
    @PrimaryKey val id: Int = ID,
    val mode: MediaDownloadModeStored,
) {
    companion object {
        const val ID = 0
    }
}
