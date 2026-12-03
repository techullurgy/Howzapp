package com.techullurgy.howzapp.feature.profile.db.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * The signed-in user's privacy settings: a single row ([id] is always [SINGLE_ROW_ID]). Audiences are stored by name
 * (`EVERYONE`, `CONTACTS`, `NOBODY`). Wiped with the rest of the database on sign-out.
 */
@Entity
data class PrivacySettingsEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    val lastSeen: String,
    val profilePhoto: String,
    val about: String,
) {
    companion object {
        const val SINGLE_ROW_ID = 0
    }
}
