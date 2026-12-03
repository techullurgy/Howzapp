package com.techullurgy.howzapp.feature.status.domain.api.models

import kotlin.time.Instant

/** "The signed-in user watched [statusId]", to be reported to the server. */
data class StatusViewReceipt(
    val statusId: String,
    val ownerId: String,
    val viewedAt: Instant,
)
