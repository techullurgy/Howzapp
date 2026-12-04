package com.techullurgy.howzapp.feature.status.domain.api.models

import kotlin.time.Duration
import kotlin.time.Instant

data class StatusItem(
    val id: String,
    val userId: String,
    val content: StatusContent,
    val createdAt: Instant,
    val expiresAt: Instant,
    /** Always true for the signed-in user's own statuses. */
    val seenByMe: Boolean,
) {
    val displayDuration: Duration get() = content.displayDuration

    fun isActiveAt(now: Instant): Boolean = now < expiresAt
}
