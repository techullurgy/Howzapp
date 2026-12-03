package com.techullurgy.howzapp.feature.status.db.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.techullurgy.howzapp.feature.status.db.models.StatusContentStored
import kotlin.time.Instant

/**
 * A status of any user, including the signed-in one. Rows live until [expiresAt] and are then
 * deleted. [seenByMe] is always true for the signed-in user's own statuses.
 */
@Entity(
    indices = [
        Index(value = ["userId", "createdAt"]),
        Index(value = ["expiresAt"]),
    ]
)
data class StatusEntity(
    @PrimaryKey val statusId: String,
    val userId: String,
    val content: StatusContentStored,
    val createdAt: Instant,
    val expiresAt: Instant,
    val seenByMe: Boolean,
)
