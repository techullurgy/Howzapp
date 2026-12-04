package com.techullurgy.howzapp.server.media.domain.port

import com.techullurgy.howzapp.server.media.domain.model.Upload
import com.techullurgy.howzapp.server.media.domain.model.UploadId
import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

interface UploadRepository {
    suspend fun insert(upload: Upload)

    suspend fun findById(id: UploadId): Upload?

    /** Commits a pending upload; false when it is already committed or gone (clean-up got it first). */
    suspend fun markCommitted(id: UploadId, at: Instant): Boolean

    /** Uploads of [owner] not committed and still valid at [now]. */
    suspend fun countOpen(owner: UserId, now: Instant): Int

    /** Uncommitted uploads that expired before [cutoff], oldest first. */
    suspend fun uncommittedExpiredBefore(cutoff: Instant, limit: Int): List<Upload>

    /** Deletes an upload if it is still uncommitted; false when it was committed (or gone) meanwhile. */
    suspend fun deleteUncommitted(id: UploadId): Boolean
}
