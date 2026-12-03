package com.techullurgy.howzapp.feature.chats.db.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.techullurgy.howzapp.feature.chats.db.models.MessageContentStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageDeliveryStatusStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionsStored
import kotlin.time.Instant

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversation"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["conversation", "createdAt"]),
        Index(value = ["conversation", "seqNo"], unique = true)
    ]
)
data class ConversationMessageEntity(
    @PrimaryKey
    val id: String,
    val conversation: String,
    val seqNo: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val senderId: String,
    val content: MessageContentStored,
    val status: MessageDeliveryStatusStored?,
    val reactions: MessageReactionsStored,
    val replyTo: String?,
    val forwarded: Boolean,
    val edited: Boolean,
    val starred: Boolean,
    val deleted: Boolean,
    val isRead: Boolean?
)
