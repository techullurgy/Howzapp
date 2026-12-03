package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import kotlin.time.Instant
import com.techullurgy.howzapp.feature.status.presentation.impl.common.formatElapsed

/**
 * @param feed one entry per user, most recently updated first (the order of the feed use case).
 * @param users the users found for the feed's ids; a missing one is shown by its id.
 * @param ownerId the signed-in user's id; null when it is not stored (an `OWNER` user is still recognised).
 */
internal fun buildStatusEntryList(
    feed: List<UserStatuses>,
    users: Map<String, User>,
    ownerId: String?,
    ownerAvatarUrl: String?,
    pending: StatusOutboxEntry?,
    now: Instant,
): StatusEntryListUiState {
    val (own, others) = feed.partition { statuses ->
        statuses.userId == ownerId || users[statuses.userId]?.userExistType == UserExistType.OWNER
    }

    val entries = others.map { statuses ->
        val user = users[statuses.userId]
        StatusEntryUi(
            userId = statuses.userId,
            name = user?.displayName ?: statuses.userId,
            avatarUrl = user?.profileUrl,
            timeText = formatElapsed(statuses.latestAt, now),
            segmentsSeen = statuses.items.map { it.seenByMe }
        )
    }

    return StatusEntryListUiState(
        isLoading = false,
        mine = MyStatusUi(
            avatarUrl = ownerAvatarUrl,
            entry = own.firstOrNull()?.let { statuses ->
                StatusEntryUi(
                    userId = statuses.userId,
                    name = "My status",
                    avatarUrl = ownerAvatarUrl,
                    timeText = formatElapsed(statuses.latestAt, now),
                    // Own statuses are always "seen"; the ring still shows them as active.
                    segmentsSeen = statuses.items.map { false }
                )
            },
            pending = pending?.toUi()
        ),
        recent = entries.filter { it.hasUnseen },
        viewed = entries.filterNot { it.hasUnseen }
    )
}

private fun StatusOutboxEntry.toUi() = PendingStatusUi(
    outboxId = id,
    kind = when (content) {
        is StatusContent.Text -> "text"
        is StatusContent.Image -> "photo"
        is StatusContent.Video -> "video"
        is StatusContent.Audio -> "audio"
    },
    progressPercent = uploadProgress?.let { (it * 100).toInt().coerceIn(0, 100) },
    failed = status == StatusOutboxStatus.FAILED
)
