package com.techullurgy.howzapp.server.media.domain.fakes

import com.techullurgy.howzapp.server.media.domain.model.Upload
import com.techullurgy.howzapp.server.media.domain.model.UploadId
import com.techullurgy.howzapp.server.media.domain.port.ObjectStorage
import com.techullurgy.howzapp.server.media.domain.port.UploadRepository
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Duration
import java.time.Instant

class MutableClock(var instant: Instant = Instant.parse("2026-01-01T00:00:00Z")) : Clock {
    override fun now(): Instant = instant
    fun advance(by: Duration) {
        instant += by
    }
}

/** UUID-shaped ids 00000000-0000-0000-0000-000000000001, …002, … */
class SequentialIds : IdGenerator {
    private var next = 0
    override fun newId(): String = "00000000-0000-0000-0000-%012x".format(++next)
}

class InMemoryUploads : UploadRepository {
    val byId = linkedMapOf<UploadId, Upload>()

    override suspend fun insert(upload: Upload) {
        byId[upload.id] = upload
    }

    override suspend fun findById(id: UploadId) = byId[id]

    override suspend fun markCommitted(id: UploadId, at: Instant): Boolean {
        val upload = byId[id]?.takeIf { !it.committed } ?: return false
        byId[id] = upload.copy(committedAt = at)
        return true
    }

    override suspend fun countOpen(owner: UserId, now: Instant) =
        byId.values.count { it.owner == owner && !it.committed && it.expiresAt.isAfter(now) }

    override suspend fun uncommittedExpiredBefore(cutoff: Instant, limit: Int) =
        byId.values.filter { !it.committed && it.expiresAt.isBefore(cutoff) }.sortedBy { it.expiresAt }.take(limit)

    override suspend fun deleteUncommitted(id: UploadId): Boolean =
        byId[id]?.takeIf { !it.committed }?.let { byId.remove(id) } != null
}

/** Objects by key; urls are `https://cdn.test/<key>` and `https://s3.test/<key>?size=…`. */
class FakeStorage : ObjectStorage {
    val objects = linkedMapOf<String, Long>()
    val deleted = mutableListOf<String>()

    override fun presignUpload(key: String, sizeBytes: Long, validFor: Duration) =
        "https://s3.test/$key?size=$sizeBytes&validFor=${validFor.seconds}"

    override fun publicUrl(key: String) = "$PUBLIC/$key"

    override fun keyOf(publicUrl: String) = publicUrl.removePrefix("$PUBLIC/").takeIf { publicUrl.startsWith("$PUBLIC/") }

    override suspend fun sizeOf(key: String) = objects[key]

    override suspend fun delete(key: String) {
        objects.remove(key)
        deleted += key
    }

    /** The client's `PUT`. */
    fun put(publicUrl: String, size: Long) {
        objects[checkNotNull(keyOf(publicUrl))] = size
    }

    companion object {
        const val PUBLIC = "https://cdn.test"
    }
}

val ANN = UserId("ann")
val BOB = UserId("bob")
