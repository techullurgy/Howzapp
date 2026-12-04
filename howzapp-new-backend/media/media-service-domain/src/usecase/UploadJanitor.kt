package com.techullurgy.howzapp.server.media.domain.usecase

import com.techullurgy.howzapp.server.media.domain.model.UploadPolicy
import com.techullurgy.howzapp.server.media.domain.port.ObjectStorage
import com.techullurgy.howzapp.server.media.domain.port.UploadRepository
import com.techullurgy.howzapp.server.platform.domain.Clock
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

private val log = LoggerFactory.getLogger(UploadJanitor::class.java)

/**
 * Removes uploads nobody committed (cancelled or failed on the device) once their commit grace is over: the row first,
 * and only when that succeeds the object, so a commit racing the clean-up keeps its file. Safe to run on every instance.
 */
@Service
class UploadJanitor(
    private val uploads: UploadRepository,
    private val storage: ObjectStorage,
    private val policy: UploadPolicy,
    private val clock: Clock,
) {
    /** One batch; returns how many uploads were removed. */
    suspend fun sweep(batchSize: Int = BATCH): Int {
        val cutoff = clock.now() - policy.commitGrace
        var removed = 0
        for (upload in uploads.uncommittedExpiredBefore(cutoff, batchSize)) {
            if (uploads.deleteUncommitted(upload.id)) {
                storage.delete(upload.id.objectKey)
                removed++
            }
        }
        if (removed > 0) log.info("Removed {} uncommitted upload(s)", removed)
        return removed
    }

    private companion object {
        const val BATCH = 500
    }
}
