package com.techullurgy.howzapp.feature.status.db.models

import kotlinx.serialization.Serializable

@Serializable
data class StatusMediaStored(
    val url: String,
    val thumbnailUrl: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int?,
    val height: Int?,
)

@Serializable
sealed interface StatusContentStored {
    @Serializable
    data class TextStored(
        val text: String,
        val backgroundColor: Long,
    ) : StatusContentStored

    @Serializable
    data class ImageStored(
        val media: StatusMediaStored,
        val caption: String?,
    ) : StatusContentStored

    @Serializable
    data class VideoStored(
        val media: StatusMediaStored,
        val durationSeconds: Int,
        val caption: String?,
    ) : StatusContentStored

    @Serializable
    data class AudioStored(
        val media: StatusMediaStored,
        val durationSeconds: Int,
    ) : StatusContentStored
}
