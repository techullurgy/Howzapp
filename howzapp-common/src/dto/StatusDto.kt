package com.techullurgy.howzapp.common.dto

import kotlinx.serialization.Serializable

/**
 * A status (24-hour story) as the server sends it. Timestamps are epoch milliseconds.
 * [expiresAt] is always [createdAt] + 24 hours.
 */
@Serializable
data class StatusDto(
    val statusId: String,
    val userId: String,
    val content: StatusContentDto,
    val createdAt: Long,
    val expiresAt: Long,
)

@Serializable
sealed interface StatusContentDto {
    /** [backgroundColor] is an ARGB value. */
    @Serializable
    data class TextStatusDto(
        val text: String,
        val backgroundColor: Long,
    ) : StatusContentDto

    @Serializable
    data class ImageStatusDto(
        val media: MediaDto,
        val caption: String?,
    ) : StatusContentDto

    @Serializable
    data class VideoStatusDto(
        val media: MediaDto,
        val durationSeconds: Int,
        val caption: String?,
    ) : StatusContentDto

    /** A voice recording (no caption). */
    @Serializable
    data class AudioStatusDto(
        val media: MediaDto,
        val durationSeconds: Int,
    ) : StatusContentDto
}

/** Someone who watched a status of the requester. [viewedAt] is epoch milliseconds. */
@Serializable
data class StatusViewerDto(
    val userId: String,
    val viewedAt: Long,
)
