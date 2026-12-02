package com.techullurgy.howzapp.feature.status.domain.api.models

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class StatusMedia(
    val url: String,
    val thumbnailUrl: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int?,
    val height: Int?,
)

sealed interface StatusContent {
    /** [backgroundColor] is an ARGB value. */
    data class Text(
        val text: String,
        val backgroundColor: Long,
    ) : StatusContent

    data class Image(
        val media: StatusMedia,
        val caption: String?,
    ) : StatusContent

    data class Video(
        val media: StatusMedia,
        val durationSeconds: Int,
        val caption: String?,
    ) : StatusContent

    /**
     * How long this content stays on screen: images [StatusRules.ImageDuration], videos their
     * own length (at most [StatusRules.MaxVideoDuration]), text by its length.
     */
    val displayDuration: Duration
        get() = when (this) {
            is Image -> StatusRules.ImageDuration
            is Video -> durationSeconds.seconds
                .coerceIn(1.seconds, StatusRules.MaxVideoDuration)
            is Text -> (StatusRules.TextBaseDuration + StatusRules.TextPerCharacter * text.length)
                .coerceIn(StatusRules.TextMinDuration, StatusRules.TextMaxDuration)
        }
}
