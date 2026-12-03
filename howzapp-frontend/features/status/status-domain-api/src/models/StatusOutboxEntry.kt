package com.techullurgy.howzapp.feature.status.domain.api.models

import kotlin.time.Instant

enum class StatusOutboxStatus {
    /** Waiting to be uploaded and posted, or being posted right now. */
    PENDING,

    /** Gave up after retrying; blocks new statuses until retried or discarded. */
    FAILED
}

/**
 * A status that is being created. While it is [StatusOutboxStatus.PENDING] and has a
 * [localMediaIdentifier], its media url still points at the local file.
 */
data class StatusOutboxEntry(
    val id: String,
    val content: StatusContent,
    val localMediaIdentifier: String?,
    val status: StatusOutboxStatus,
    /** 0..1 while the file uploads, otherwise null. */
    val uploadProgress: Float?,
    val createdAt: Instant,
    val updateTime: Instant,
)
