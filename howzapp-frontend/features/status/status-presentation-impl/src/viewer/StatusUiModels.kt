package com.techullurgy.howzapp.feature.status.presentation.impl.viewer

import androidx.compose.runtime.Immutable
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent

/** The user whose statuses are shown. [displayName] is "You" for the signed-in user. */
@Immutable
internal data class StatusUserUi(
    val userId: String,
    val displayName: String,
    val avatarUrl: String?,
    val isOwn: Boolean,
)

/** One status as shown: its [content], how long it stays ([durationMs]) and when it was posted. */
@Immutable
internal data class StatusItemUi(
    val id: String,
    val content: StatusContent,
    val durationMs: Long,
    val postedText: String,
)

/** Somebody who watched an own status, with how long ago ([elapsedText]). */
@Immutable
internal data class StatusViewerUi(
    val userId: String,
    val name: String,
    val avatarUrl: String?,
    val elapsedText: String,
)
