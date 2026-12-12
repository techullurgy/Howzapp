package com.techullurgy.howzapp.server.status.data.r2dbc

import com.techullurgy.howzapp.server.status.domain.model.Media
import com.techullurgy.howzapp.server.status.domain.model.StatusContent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** How status content is kept in `statuses.content` (this module's own format, not the API's). */
@Serializable
internal sealed interface StoredStatusContent {
    @Serializable @SerialName("text")
    data class Text(val text: String, val backgroundColor: Long) : StoredStatusContent

    @Serializable @SerialName("image")
    data class Image(val media: StoredMedia, val caption: String? = null) : StoredStatusContent

    @Serializable @SerialName("video")
    data class Video(val media: StoredMedia, val durationSeconds: Int, val caption: String? = null) : StoredStatusContent

    @Serializable @SerialName("audio")
    data class Audio(val media: StoredMedia, val durationSeconds: Int) : StoredStatusContent
}

@Serializable
internal data class StoredMedia(
    val id: String,
    val url: String,
    val thumbnailUrl: String? = null,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int? = null,
    val height: Int? = null,
)

private val json = Json { ignoreUnknownKeys = true }

internal fun StatusContent.kind(): String = when (this) {
    is StatusContent.Text -> "text"
    is StatusContent.Image -> "image"
    is StatusContent.Video -> "video"
    is StatusContent.Audio -> "audio"
}

internal fun StatusContent.encode(): String = json.encodeToString(StoredStatusContent.serializer(), toStored())

internal fun decodeStatusContent(text: String): StatusContent = json.decodeFromString(StoredStatusContent.serializer(), text).toDomain()

private fun StatusContent.toStored(): StoredStatusContent = when (this) {
    is StatusContent.Text -> StoredStatusContent.Text(text, backgroundColor)
    is StatusContent.Image -> StoredStatusContent.Image(media.toStored(), caption)
    is StatusContent.Video -> StoredStatusContent.Video(media.toStored(), durationSeconds, caption)
    is StatusContent.Audio -> StoredStatusContent.Audio(media.toStored(), durationSeconds)
}

private fun StoredStatusContent.toDomain(): StatusContent = when (this) {
    is StoredStatusContent.Text -> StatusContent.Text(text, backgroundColor)
    is StoredStatusContent.Image -> StatusContent.Image(media.toDomain(), caption)
    is StoredStatusContent.Video -> StatusContent.Video(media.toDomain(), durationSeconds, caption)
    is StoredStatusContent.Audio -> StatusContent.Audio(media.toDomain(), durationSeconds)
}

private fun Media.toStored() = StoredMedia(id, url, thumbnailUrl, mimeType, sizeBytes, width, height)

private fun StoredMedia.toDomain() = Media(id, url, thumbnailUrl, mimeType, sizeBytes, width, height)
