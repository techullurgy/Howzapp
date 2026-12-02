package com.techullurgy.howzapp.common.requests

import com.techullurgy.howzapp.common.dto.StatusContentDto
import kotlinx.serialization.Serializable

/** [localBatchId] lets the server de-duplicate a retried creation. */
@Serializable
data class NewStatusRequest(
    val localBatchId: String,
    val content: StatusContentDto,
)

/** Active statuses of the requester's contacts (and the requester's own) created after [sinceTimestamp]. */
@Serializable
data class StatusFeedRequest(
    val sinceTimestamp: Long,
)

/** The requester watched [statusId], which belongs to [ownerId]. [viewedAt] is epoch milliseconds. */
@Serializable
data class StatusViewRequest(
    val statusId: String,
    val ownerId: String,
    val viewedAt: Long,
)

@Serializable
data class StatusViewersRequest(
    val statusId: String,
)
