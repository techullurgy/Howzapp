package com.techullurgy.howzapp.feature.status.domain.api.models

/** A local file attached to a status; [identifier] is its PlatformFile identifier. */
data class LocalStatusMedia(
    val identifier: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int? = null,
    val height: Int? = null,
)

/** What the user composed, before it is queued for posting. */
sealed interface StatusDraft {
    data class Text(
        val text: String,
        val backgroundColor: Long,
    ) : StatusDraft

    data class Image(
        val image: LocalStatusMedia,
        val caption: String? = null,
    ) : StatusDraft

    data class Video(
        val video: LocalStatusMedia,
        val durationSeconds: Int,
        val caption: String? = null,
    ) : StatusDraft

    data class Audio(
        val audio: LocalStatusMedia,
        val durationSeconds: Int,
    ) : StatusDraft
}

sealed interface CreateStatusResult {
    /** The status is queued for posting; [outboxId] identifies it until it is posted. */
    data class Queued(val outboxId: String) : CreateStatusResult

    /** Statuses are posted one at a time: the previous one is still posting or failed. */
    data object AlreadyInProgress : CreateStatusResult
}
