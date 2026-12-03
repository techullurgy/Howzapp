package com.techullurgy.howzapp.feature.status.domain.api.models

import kotlin.time.Instant

/** Someone who watched one of the signed-in user's statuses. */
data class StatusViewer(
    val userId: String,
    val viewedAt: Instant,
)
