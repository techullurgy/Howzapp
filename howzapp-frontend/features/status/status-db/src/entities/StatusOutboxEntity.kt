package com.techullurgy.howzapp.feature.status.db.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.techullurgy.howzapp.feature.status.db.models.StatusContentStored
import com.techullurgy.howzapp.feature.status.db.models.StatusOutboxStatusStored
import kotlin.time.Instant

/**
 * A status being created. Only one entry exists at a time; it is deleted once posted. [id] identifies the status to
 * the server (NewStatusRequest.localBatchId).
 *
 * @property localMediaIdentifier the local file (PlatformFile identifier) of an image or video
 * status until it is uploaded; its media url is replaced by the public url afterwards.
 * @property uploadProgress 0..1 while the file uploads, null otherwise.
 */
@Entity(indices = [Index(value = ["status"])])
data class StatusOutboxEntity(
    @PrimaryKey val id: String,
    val content: StatusContentStored,
    val localMediaIdentifier: String?,
    val status: StatusOutboxStatusStored,
    val uploadProgress: Float?,
    val createdAt: Instant,
    val updateTime: Instant,
)
