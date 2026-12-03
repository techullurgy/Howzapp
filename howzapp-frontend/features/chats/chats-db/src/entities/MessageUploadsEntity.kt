package com.techullurgy.howzapp.feature.chats.db.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.techullurgy.howzapp.feature.chats.db.models.MessageUploadStatusStored

/**
 * One file of an outbox message.
 * @property identifier the local file (PlatformFile identifier) to upload.
 * @property status null until the upload has started.
 */
@Entity(
    indices = [
        Index(value = ["batchId"]),
        Index(value = ["conversationId"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = ConversationMessageOutboxEntity::class,
            parentColumns = ["batchId"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
    ]
)
data class MessageUploadsEntity(
    @PrimaryKey val uploadId: String,
    val conversationId: String,
    val batchId: String,
    val identifier: String,
    val status: MessageUploadStatusStored?,
)
