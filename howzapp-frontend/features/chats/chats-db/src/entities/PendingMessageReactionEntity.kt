package com.techullurgy.howzapp.feature.chats.db.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * A reaction change made on this device that the server has not confirmed yet. Every change is
 * its own row and they are sent in [createdAt] order, so the server ends with the latest one.
 * [emoji] null means the reaction was removed.
 */
@Entity(indices = [Index(value = ["isDone", "createdAt"])])
data class PendingMessageReactionEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val messageId: String,
    val emoji: String?,
    val createdAt: Long,
    val isDone: Boolean = false,
)
