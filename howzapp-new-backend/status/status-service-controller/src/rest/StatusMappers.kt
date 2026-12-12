package com.techullurgy.howzapp.server.status.controller.rest

import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.dto.StatusViewerDto
import com.techullurgy.howzapp.server.status.domain.InvalidStatusId
import com.techullurgy.howzapp.server.status.domain.model.Media
import com.techullurgy.howzapp.server.status.domain.model.Status
import com.techullurgy.howzapp.server.status.domain.model.StatusContent
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusView

internal fun parseStatusId(value: String): StatusId = runCatching { StatusId(value) }.getOrElse { throw InvalidStatusId() }

internal fun Status.toDto() = StatusDto(
    statusId = id.value,
    userId = owner.value,
    content = content.toDto(),
    createdAt = createdAt.toEpochMilli(),
    expiresAt = expiresAt.toEpochMilli(),
)

internal fun StatusView.toDto() = StatusViewerDto(userId = viewer.value, viewedAt = viewedAt.toEpochMilli())

internal fun StatusContentDto.toDomain(): StatusContent = when (this) {
    is StatusContentDto.TextStatusDto -> StatusContent.Text(text, backgroundColor)
    is StatusContentDto.ImageStatusDto -> StatusContent.Image(media.toDomain(), caption)
    is StatusContentDto.VideoStatusDto -> StatusContent.Video(media.toDomain(), durationSeconds, caption)
    is StatusContentDto.AudioStatusDto -> StatusContent.Audio(media.toDomain(), durationSeconds)
}

private fun StatusContent.toDto(): StatusContentDto = when (this) {
    is StatusContent.Text -> StatusContentDto.TextStatusDto(text, backgroundColor)
    is StatusContent.Image -> StatusContentDto.ImageStatusDto(media.toDto(), caption)
    is StatusContent.Video -> StatusContentDto.VideoStatusDto(media.toDto(), durationSeconds, caption)
    is StatusContent.Audio -> StatusContentDto.AudioStatusDto(media.toDto(), durationSeconds)
}

private fun MediaDto.toDomain() = Media(id, url, thumbnailUrl, mimeType, sizeBytes, width, height)

private fun Media.toDto() = MediaDto(id, url, thumbnailUrl, mimeType, sizeBytes, width, height)
