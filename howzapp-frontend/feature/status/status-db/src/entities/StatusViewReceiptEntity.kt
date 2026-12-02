package com.techullurgy.howzapp.feature.status.db.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlin.time.Instant

/**
 * "I watched this status" waiting to reach the server. One per status: a status is reported
 * once however often it is watched. Kept after expiry of the status until sent.
 */
@Entity(indices = [Index(value = ["isSent"])])
data class StatusViewReceiptEntity(
    @PrimaryKey val statusId: String,
    val ownerId: String,
    val viewedAt: Instant,
    val isSent: Boolean = false,
)
