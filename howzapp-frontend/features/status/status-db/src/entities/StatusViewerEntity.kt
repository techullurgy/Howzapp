package com.techullurgy.howzapp.feature.status.db.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import kotlin.time.Instant

/** Someone who watched one of the signed-in user's statuses. Removed with the status. */
@Entity(
    primaryKeys = ["statusId", "viewerId"],
    indices = [Index(value = ["statusId", "viewedAt"])],
    foreignKeys = [
        ForeignKey(
            entity = StatusEntity::class,
            parentColumns = ["statusId"],
            childColumns = ["statusId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
data class StatusViewerEntity(
    val statusId: String,
    val viewerId: String,
    val viewedAt: Instant,
)
