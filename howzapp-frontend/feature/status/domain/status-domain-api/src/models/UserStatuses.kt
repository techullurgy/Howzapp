package com.techullurgy.howzapp.feature.status.domain.api.models

import kotlin.time.Instant

/**
 * The active statuses of one user, oldest first (the order they are watched in).
 * [items] is never empty.
 */
data class UserStatuses(
    val userId: String,
    val items: List<StatusItem>,
) {
    init {
        require(items.isNotEmpty()) { "A user without statuses is not part of the feed" }
    }

    val latestAt: Instant get() = items.maxOf { it.createdAt }

    val hasUnseen: Boolean get() = items.any { !it.seenByMe }

    /** Watching starts at the first status not seen yet, or at the first one when all were seen. */
    val startIndex: Int
        get() = items.indexOfFirst { !it.seenByMe }.takeIf { it >= 0 } ?: 0
}
