package com.techullurgy.howzapp.feature.chats.data.mappers

import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageOutboxEntity
import com.techullurgy.howzapp.feature.chats.db.entities.MessageUploadsEntity
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageAcksEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageAcksStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageOutboxStatusStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageUploadStatusStored
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import kotlin.time.Instant

// --- Outbox ---

internal fun ConversationMessageOutboxEntity.toMessageOutboxEntry(): MessageOutboxEntry = MessageOutboxEntry(
    id = id,
    conversationId = conversationId,
    batchId = batchId,
    timestamp = timestamp,
    payload = payload.toMessageContent(),
    status = status.toMessageOutboxStatus(),
    updateTime = updateTime,
    replyTo = replyTo
)

internal fun MessageOutboxEntry.toOutboxEntity(updateTime: Instant): ConversationMessageOutboxEntity =
    ConversationMessageOutboxEntity(
        id = id,
        conversationId = conversationId,
        batchId = batchId,
        timestamp = timestamp,
        payload = payload.toMessageContentStored(),
        status = status.toMessageOutboxStatusStored(),
        updateTime = updateTime,
        replyTo = replyTo
    )

/** COMPLETED entries are sent messages; they never reach the domain as outbox entries. */
internal fun MessageOutboxStatusStored.toMessageOutboxStatus(): MessageOutboxStatus = when (this) {
    MessageOutboxStatusStored.PENDING -> MessageOutboxStatus.PENDING
    MessageOutboxStatusStored.READY -> MessageOutboxStatus.READY
    MessageOutboxStatusStored.FAILED -> MessageOutboxStatus.FAILED
    MessageOutboxStatusStored.CANCELLED -> MessageOutboxStatus.CANCELLED
    MessageOutboxStatusStored.COMPLETED -> error("A COMPLETED outbox entry is not an unsent message")
}

internal fun MessageOutboxStatus.toMessageOutboxStatusStored(): MessageOutboxStatusStored = when (this) {
    MessageOutboxStatus.PENDING -> MessageOutboxStatusStored.PENDING
    MessageOutboxStatus.READY -> MessageOutboxStatusStored.READY
    MessageOutboxStatus.FAILED -> MessageOutboxStatusStored.FAILED
    MessageOutboxStatus.CANCELLED -> MessageOutboxStatusStored.CANCELLED
}

// --- Uploads ---

/** A new upload: not started yet, so it has no status. */
internal fun MessageUpload.toNewUploadEntity(conversationId: String): MessageUploadsEntity = MessageUploadsEntity(
    uploadId = uploadId,
    conversationId = conversationId,
    batchId = batchId,
    identifier = identifier,
    status = null
)

internal fun MessageUploadsEntity.toMessageUpload(): MessageUpload = MessageUpload(
    batchId = batchId,
    uploadId = uploadId,
    identifier = identifier,
    status = status?.toMessageUploadStatus()
)

internal fun MessageUploadStatusStored.toMessageUploadStatus(): MessageUploadStatus = when (this) {
    MessageUploadStatusStored.Initiated -> MessageUploadStatus.Initiated
    is MessageUploadStatusStored.Uploading -> MessageUploadStatus.Uploading(progress)
    is MessageUploadStatusStored.Success -> MessageUploadStatus.Completed(publicUrl)
    MessageUploadStatusStored.Cancelled -> MessageUploadStatus.Cancelled
    MessageUploadStatusStored.Failed -> MessageUploadStatus.Failed
}

internal fun MessageUploadStatus.toMessageUploadStatusStored(): MessageUploadStatusStored = when (this) {
    MessageUploadStatus.Initiated -> MessageUploadStatusStored.Initiated
    is MessageUploadStatus.Uploading -> MessageUploadStatusStored.Uploading(progress)
    is MessageUploadStatus.Completed -> MessageUploadStatusStored.Success(publicUrl)
    MessageUploadStatus.Cancelled -> MessageUploadStatusStored.Cancelled
    MessageUploadStatus.Failed -> MessageUploadStatusStored.Failed
}

// --- Acks ---

internal fun PendingMessageAcksEntity.toPendingMessageAcks(): PendingMessageAcks = PendingMessageAcks(
    id = id,
    conversationId = conversationId,
    messageId = messageId,
    ack = type.toMessageAcks()
)

internal fun PendingMessageAcks.toPendingMessageAcksEntity(): PendingMessageAcksEntity = PendingMessageAcksEntity(
    id = id,
    conversationId = conversationId,
    messageId = messageId,
    type = ack.toMessageAcksStored(),
    isDone = false
)

internal fun MessageAcksStored.toMessageAcks(): MessageAcks = when (this) {
    MessageAcksStored.DeliveryReceipt -> MessageAcks.DeliveryReceipt
    MessageAcksStored.ReadReceipt -> MessageAcks.ReadReceipt
}

internal fun MessageAcks.toMessageAcksStored(): MessageAcksStored = when (this) {
    MessageAcks.DeliveryReceipt -> MessageAcksStored.DeliveryReceipt
    MessageAcks.ReadReceipt -> MessageAcksStored.ReadReceipt
}
