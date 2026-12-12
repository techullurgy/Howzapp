package com.techullurgy.howzapp.server.media.domain.usecase

import com.techullurgy.howzapp.server.media.domain.InvalidUploadSize
import com.techullurgy.howzapp.server.media.domain.NotUploaded
import com.techullurgy.howzapp.server.media.domain.TooManyUploads
import com.techullurgy.howzapp.server.media.domain.UploadNotFound
import com.techullurgy.howzapp.server.media.domain.UploadSizeMismatch
import com.techullurgy.howzapp.server.media.domain.model.Upload
import com.techullurgy.howzapp.server.media.domain.model.UploadId
import com.techullurgy.howzapp.server.media.domain.model.UploadPolicy
import com.techullurgy.howzapp.server.media.domain.model.UploadTicket
import com.techullurgy.howzapp.server.media.domain.port.ObjectStorage
import com.techullurgy.howzapp.server.media.domain.port.UploadRepository
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

private val log = LoggerFactory.getLogger(UploadService::class.java)

/** Starting and committing uploads. The bytes never pass through this service: clients upload straight to storage. */
@Service
class UploadService(
    private val uploads: UploadRepository,
    private val storage: ObjectStorage,
    private val policy: UploadPolicy,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    /** A presigned url for one file of exactly [sizeBytes]. */
    suspend fun start(actor: Actor, sizeBytes: Long?): UploadTicket {
        if (sizeBytes == null || sizeBytes !in 1..policy.maxBytes) throw InvalidUploadSize(policy.maxBytes)
        val now = clock.now()
        if (uploads.countOpen(actor.userId, now) >= policy.maxOpenPerUser) throw TooManyUploads()
        val upload = Upload(
            id = UploadId(ids.newId().filter { it.isLetterOrDigit() }.lowercase().take(ID_LENGTH)),
            owner = actor.userId,
            sizeBytes = sizeBytes,
            createdAt = now,
            expiresAt = now + policy.urlValidFor,
        )
        uploads.insert(upload)
        return UploadTicket(
            uploadUrl = storage.presignUpload(upload.id.objectKey, sizeBytes, policy.urlValidFor),
            publicUrl = storage.publicUrl(upload.id.objectKey),
            expiresAt = upload.expiresAt,
        )
    }

    /**
     * Confirms that the file at [publicUrl] (one of the actor's uploads) is in storage with the announced size.
     * Idempotent. A file of the wrong size is deleted (the client starts over).
     */
    suspend fun commit(actor: Actor, publicUrl: String) {
        val id = storage.keyOf(publicUrl)?.let(UploadId::fromObjectKey) ?: throw UploadNotFound()
        val upload = uploads.findById(id)?.takeIf { it.owner == actor.userId } ?: throw UploadNotFound()
        if (upload.committed) return
        val stored = storage.sizeOf(id.objectKey) ?: throw NotUploaded()
        if (stored != upload.sizeBytes) {
            log.warn("Upload {} has {} bytes, {} were announced; deleting it", id, stored, upload.sizeBytes)
            storage.delete(id.objectKey)
            throw UploadSizeMismatch()
        }
        if (!uploads.markCommitted(id, clock.now())) {
            // Committed by a concurrent call (fine), or removed by the clean-up first.
            if (uploads.findById(id)?.committed != true) throw UploadNotFound()
        }
    }

    private companion object {
        const val ID_LENGTH = 32
    }
}
