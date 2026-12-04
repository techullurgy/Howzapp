package com.techullurgy.howzapp.server.status.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Duration
import java.time.Instant

@JvmInline
value class StatusId(val value: String) {
    init {
        require(value.isNotBlank() && value.length <= MAX_LENGTH) { "Malformed status id" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 64
    }
}

/** A file in the media service's storage, as the client describes it. */
data class Media(
    val id: String,
    val url: String,
    val thumbnailUrl: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int?,
    val height: Int?,
)

sealed interface StatusContent {
    /** [backgroundColor] is ARGB. */
    data class Text(val text: String, val backgroundColor: Long) : StatusContent

    data class Image(val media: Media, val caption: String?) : StatusContent

    data class Video(val media: Media, val durationSeconds: Int, val caption: String?) : StatusContent

    /** A voice recording. */
    data class Audio(val media: Media, val durationSeconds: Int) : StatusContent
}

/** A 24-hour status of [owner]; [localBatchId] (the device's id for it) de-duplicates retried creations. */
data class Status(
    val id: StatusId,
    val owner: UserId,
    val content: StatusContent,
    val createdAt: Instant,
    val expiresAt: Instant,
    val localBatchId: String,
) {
    fun isActive(now: Instant): Boolean = expiresAt.isAfter(now)

    companion object {
        val LIFETIME: Duration = Duration.ofHours(24)
        const val MAX_TEXT = 700
        const val MAX_CAPTION = 700
        const val MAX_SECONDS = 30
        const val MAX_BATCH_ID = 64
        const val MAX_URL = 2048
        const val MAX_MEDIA_FIELD = 256
    }
}

/** [viewer] watched a status at [viewedAt]; only the first view counts. */
data class StatusView(val statusId: StatusId, val viewer: UserId, val viewedAt: Instant)

/** A push to one user's devices. */
data class StatusNotification(val recipient: UserId, val event: StatusEvent)

sealed interface StatusEvent {
    /** Statuses the recipient can see changed; fetch the feed. */
    data object SyncTrigger : StatusEvent

    /** Someone watched the recipient's status. */
    data class Viewed(val statusId: StatusId, val viewer: UserId, val viewedAt: Instant) : StatusEvent
}
