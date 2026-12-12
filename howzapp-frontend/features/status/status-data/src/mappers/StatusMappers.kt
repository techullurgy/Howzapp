package com.techullurgy.howzapp.feature.status.data.mappers

import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.dto.StatusViewerDto
import com.techullurgy.howzapp.feature.status.db.entities.StatusEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusOutboxEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusViewReceiptEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusViewerEntity
import com.techullurgy.howzapp.feature.status.db.models.StatusContentStored
import com.techullurgy.howzapp.feature.status.db.models.StatusMediaStored
import com.techullurgy.howzapp.feature.status.db.models.StatusOutboxStatusStored
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import kotlin.time.Instant

// --- Content: stored <-> domain ---

internal fun StatusMedia.toStored() = StatusMediaStored(url, thumbnailUrl, mimeType, sizeBytes, width, height)

internal fun StatusMediaStored.toDomain() = StatusMedia(url, thumbnailUrl, mimeType, sizeBytes, width, height)

internal fun StatusContent.toStored(): StatusContentStored = when (this) {
    is StatusContent.Text -> StatusContentStored.TextStored(text, backgroundColor)
    is StatusContent.Image -> StatusContentStored.ImageStored(media.toStored(), caption)
    is StatusContent.Video -> StatusContentStored.VideoStored(media.toStored(), durationSeconds, caption)
    is StatusContent.Audio -> StatusContentStored.AudioStored(media.toStored(), durationSeconds)
}

internal fun StatusContentStored.toDomain(): StatusContent = when (this) {
    is StatusContentStored.TextStored -> StatusContent.Text(text, backgroundColor)
    is StatusContentStored.ImageStored -> StatusContent.Image(media.toDomain(), caption)
    is StatusContentStored.VideoStored -> StatusContent.Video(media.toDomain(), durationSeconds, caption)
    is StatusContentStored.AudioStored -> StatusContent.Audio(media.toDomain(), durationSeconds)
}

// --- Content: DTO <-> domain ---

internal fun StatusMedia.toDto(id: String) = MediaDto(id, url, thumbnailUrl, mimeType, sizeBytes, width, height)

internal fun MediaDto.toStatusMedia() = StatusMedia(url, thumbnailUrl, mimeType, sizeBytes, width, height)

/** [mediaId] is the id the server stores the media under; the client uses the status's own id. */
internal fun StatusContent.toDto(mediaId: String): StatusContentDto = when (this) {
    is StatusContent.Text -> StatusContentDto.TextStatusDto(text, backgroundColor)
    is StatusContent.Image -> StatusContentDto.ImageStatusDto(media.toDto(mediaId), caption)
    is StatusContent.Video -> StatusContentDto.VideoStatusDto(media.toDto(mediaId), durationSeconds, caption)
    is StatusContent.Audio -> StatusContentDto.AudioStatusDto(media.toDto(mediaId), durationSeconds)
}

internal fun StatusContentDto.toDomain(): StatusContent = when (this) {
    is StatusContentDto.TextStatusDto -> StatusContent.Text(text, backgroundColor)
    is StatusContentDto.ImageStatusDto -> StatusContent.Image(media.toStatusMedia(), caption)
    is StatusContentDto.VideoStatusDto -> StatusContent.Video(media.toStatusMedia(), durationSeconds, caption)
    is StatusContentDto.AudioStatusDto -> StatusContent.Audio(media.toStatusMedia(), durationSeconds)
}

// --- Statuses ---

internal fun StatusDto.toStatusItem(seenByMe: Boolean = false) = StatusItem(
    id = statusId,
    userId = userId,
    content = content.toDomain(),
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    expiresAt = Instant.fromEpochMilliseconds(expiresAt),
    seenByMe = seenByMe
)

internal fun StatusEntity.toStatusItem() = StatusItem(
    id = statusId,
    userId = userId,
    content = content.toDomain(),
    createdAt = createdAt,
    expiresAt = expiresAt,
    seenByMe = seenByMe
)

internal fun StatusItem.toEntity() = StatusEntity(
    statusId = id,
    userId = userId,
    content = content.toStored(),
    createdAt = createdAt,
    expiresAt = expiresAt,
    seenByMe = seenByMe
)

// --- Viewers ---

internal fun StatusViewerEntity.toDomain() = StatusViewer(viewerId, viewedAt)

internal fun StatusViewer.toEntity(statusId: String) = StatusViewerEntity(statusId, userId, viewedAt)

internal fun StatusViewerDto.toDomain() = StatusViewer(userId, Instant.fromEpochMilliseconds(viewedAt))

// --- Receipts ---

internal fun StatusViewReceiptEntity.toDomain() = StatusViewReceipt(statusId, ownerId, viewedAt)

internal fun StatusViewReceipt.toEntity() = StatusViewReceiptEntity(statusId, ownerId, viewedAt)

// --- Outbox ---

internal fun StatusOutboxStatusStored.toDomain() = when (this) {
    StatusOutboxStatusStored.PENDING -> StatusOutboxStatus.PENDING
    StatusOutboxStatusStored.FAILED -> StatusOutboxStatus.FAILED
}

internal fun StatusOutboxStatus.toStored() = when (this) {
    StatusOutboxStatus.PENDING -> StatusOutboxStatusStored.PENDING
    StatusOutboxStatus.FAILED -> StatusOutboxStatusStored.FAILED
}

internal fun StatusOutboxEntity.toDomain() = StatusOutboxEntry(
    id = id,
    content = content.toDomain(),
    localMediaIdentifier = localMediaIdentifier,
    status = status.toDomain(),
    uploadProgress = uploadProgress,
    createdAt = createdAt,
    updateTime = updateTime
)

internal fun StatusOutboxEntry.toEntity() = StatusOutboxEntity(
    id = id,
    content = content.toStored(),
    localMediaIdentifier = localMediaIdentifier,
    status = status.toStored(),
    uploadProgress = uploadProgress,
    createdAt = createdAt,
    updateTime = updateTime
)
