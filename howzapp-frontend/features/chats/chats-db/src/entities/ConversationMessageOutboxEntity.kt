package com.techullurgy.howzapp.feature.chats.db.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.techullurgy.howzapp.feature.chats.db.models.MessageContentStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageOutboxStatusStored
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * An unsent message. [batchId] identifies the message to the server (NewMessageRequest.localBatchId)
 * and groups its uploads (MessageUploadsEntity.batchId).
 */
@Entity(
    indices = [
        Index(value = ["batchId"], unique = true),
        Index(value = ["conversationId", "timestamp"]),
        Index(value = ["status"]),
    ]
)
data class ConversationMessageOutboxEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val batchId: String,
    val timestamp: Instant,
    val payload: MessageContentStored,
    val status: MessageOutboxStatusStored,
    val updateTime: Instant = Clock.System.now(),
    val replyTo: String? = null,
)
