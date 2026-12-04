package com.techullurgy.howzapp.server.media.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Duration
import java.time.Instant

/** An upload's id: 32 lowercase hex characters, unguessable (it is part of the file's public url). */
@JvmInline
value class UploadId(val value: String) {
    init {
        require(PATTERN.matches(value)) { "Malformed upload id" }
    }

    override fun toString(): String = value

    /** Where the bytes live in the bucket. */
    val objectKey: String get() = KEY_PREFIX + value

    companion object {
        private val PATTERN = Regex("[0-9a-f]{32}")
        const val KEY_PREFIX = "uploads/"

        /** The id of an object key made by [objectKey]; null for anything else. */
        fun fromObjectKey(key: String): UploadId? =
            key.removePrefix(KEY_PREFIX).takeIf { key.startsWith(KEY_PREFIX) && PATTERN.matches(it) }?.let(::UploadId)
    }
}

/**
 * One file a user uploads: announced with its exact size ([sizeBytes], enforced by the presigned url), uploaded by the
 * client straight to object storage until [expiresAt], then committed. Uncommitted ones are removed after a grace time.
 */
data class Upload(
    val id: UploadId,
    val owner: UserId,
    val sizeBytes: Long,
    val createdAt: Instant,
    val expiresAt: Instant,
    val committedAt: Instant? = null,
) {
    val committed: Boolean get() = committedAt != null
}

/** Where to send the bytes ([uploadUrl], a presigned `PUT`) and where the file will be ([publicUrl]). */
data class UploadTicket(val uploadUrl: String, val publicUrl: String, val expiresAt: Instant)

/**
 * The upload rules.
 *
 * @property maxBytes largest file accepted.
 * @property urlValidFor how long a presigned upload url works.
 * @property commitGrace how long after the url expired an uploaded file may still be committed, before clean-up.
 * @property maxOpenPerUser uploads a user may have started and not committed while their urls are valid.
 */
data class UploadPolicy(
    val maxBytes: Long = 200L * 1024 * 1024,
    val urlValidFor: Duration = Duration.ofMinutes(15),
    val commitGrace: Duration = Duration.ofHours(1),
    val maxOpenPerUser: Int = 100,
) {
    init {
        require(maxBytes > 0 && maxOpenPerUser > 0) { "Upload limits must be positive" }
        require(!urlValidFor.isNegative && !urlValidFor.isZero) { "Upload urls must be valid for some time" }
    }
}
