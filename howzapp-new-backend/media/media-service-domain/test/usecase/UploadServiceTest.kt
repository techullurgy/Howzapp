package com.techullurgy.howzapp.server.media.domain.usecase

import com.techullurgy.howzapp.server.media.domain.InvalidUploadSize
import com.techullurgy.howzapp.server.media.domain.NotUploaded
import com.techullurgy.howzapp.server.media.domain.TooManyUploads
import com.techullurgy.howzapp.server.media.domain.UploadNotFound
import com.techullurgy.howzapp.server.media.domain.UploadSizeMismatch
import com.techullurgy.howzapp.server.media.domain.fakes.ANN
import com.techullurgy.howzapp.server.media.domain.fakes.BOB
import com.techullurgy.howzapp.server.media.domain.fakes.FakeStorage
import com.techullurgy.howzapp.server.media.domain.fakes.InMemoryUploads
import com.techullurgy.howzapp.server.media.domain.fakes.MutableClock
import com.techullurgy.howzapp.server.media.domain.fakes.SequentialIds
import com.techullurgy.howzapp.server.media.domain.model.UploadId
import com.techullurgy.howzapp.server.media.domain.model.UploadPolicy
import com.techullurgy.howzapp.server.platform.domain.Actor
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UploadServiceTest {
    private val clock = MutableClock()
    private val uploads = InMemoryUploads()
    private val storage = FakeStorage()
    private val policy = UploadPolicy(maxBytes = 1_000, urlValidFor = Duration.ofMinutes(15), commitGrace = Duration.ofHours(1), maxOpenPerUser = 3)
    private val service = UploadService(uploads, storage, policy, clock, SequentialIds())
    private val janitor = UploadJanitor(uploads, storage, policy, clock)
    private val ann = Actor(ANN)
    private val bob = Actor(BOB)

    @Test
    fun `a ticket presigns an exact-size upload under an unguessable key`() = runTest {
        val ticket = service.start(ann, 500)

        assertEquals("https://s3.test/uploads/00000000000000000000000000000001?size=500&validFor=900", ticket.uploadUrl)
        assertEquals("https://cdn.test/uploads/00000000000000000000000000000001", ticket.publicUrl)
        assertEquals(clock.now() + Duration.ofMinutes(15), ticket.expiresAt)
        val upload = assertNotNull(uploads.byId[UploadId("00000000000000000000000000000001")])
        assertEquals(ANN to 500L, upload.owner to upload.sizeBytes)
    }

    @Test
    fun `sizes outside 1 to max are refused`() = runTest {
        assertFailsWith<InvalidUploadSize> { service.start(ann, null) }
        assertFailsWith<InvalidUploadSize> { service.start(ann, 0) }
        assertFailsWith<InvalidUploadSize> { service.start(ann, 1_001) }
        service.start(ann, 1_000)
    }

    @Test
    fun `open uploads are limited per user until committed or expired`() = runTest {
        val first = service.start(ann, 1)
        service.start(ann, 1)
        service.start(ann, 1)
        assertFailsWith<TooManyUploads> { service.start(ann, 1) }
        service.start(bob, 1)

        storage.put(first.publicUrl, 1)
        service.commit(ann, first.publicUrl)
        service.start(ann, 1)
        assertFailsWith<TooManyUploads> { service.start(ann, 1) }

        clock.advance(Duration.ofMinutes(15))
        service.start(ann, 1)
    }

    @Test
    fun `commit needs the uploaded file and is idempotent`() = runTest {
        val ticket = service.start(ann, 10)

        assertFailsWith<NotUploaded> { service.commit(ann, ticket.publicUrl) }
        storage.put(ticket.publicUrl, 10)
        service.commit(ann, ticket.publicUrl)
        service.commit(ann, ticket.publicUrl)

        assertTrue(uploads.byId.values.single().committed)
    }

    @Test
    fun `someone else's upload and foreign urls look like missing ones`() = runTest {
        val ticket = service.start(ann, 10)
        storage.put(ticket.publicUrl, 10)

        assertFailsWith<UploadNotFound> { service.commit(bob, ticket.publicUrl) }
        assertFailsWith<UploadNotFound> { service.commit(ann, "https://elsewhere.test/uploads/00000000000000000000000000000001") }
        assertFailsWith<UploadNotFound> { service.commit(ann, "https://cdn.test/uploads/../secrets") }
        assertFailsWith<UploadNotFound> { service.commit(ann, "https://cdn.test/uploads/00000000000000000000000000000099") }
        assertFalse(uploads.byId.values.single().committed)
    }

    @Test
    fun `a file of the wrong size is deleted and refused`() = runTest {
        val ticket = service.start(ann, 10)
        storage.put(ticket.publicUrl, 11)

        assertFailsWith<UploadSizeMismatch> { service.commit(ann, ticket.publicUrl) }

        assertTrue(storage.objects.isEmpty())
        assertFailsWith<NotUploaded> { service.commit(ann, ticket.publicUrl) }
    }

    @Test
    fun `an upload finished in time can still be committed during the grace time`() = runTest {
        val ticket = service.start(ann, 10)
        storage.put(ticket.publicUrl, 10)
        clock.advance(Duration.ofMinutes(50))

        service.commit(ann, ticket.publicUrl)
    }

    @Test
    fun `the janitor removes uncommitted uploads after the grace time and keeps committed ones`() = runTest {
        val abandoned = service.start(ann, 10)
        storage.put(abandoned.publicUrl, 10)
        val neverSent = service.start(ann, 10)
        val kept = service.start(bob, 10)
        storage.put(kept.publicUrl, 10)
        service.commit(bob, kept.publicUrl)

        clock.advance(Duration.ofMinutes(15 + 59))
        assertEquals(0, janitor.sweep())
        clock.advance(Duration.ofMinutes(2))
        assertEquals(2, janitor.sweep())

        assertEquals(listOf(storage.keyOf(abandoned.publicUrl), storage.keyOf(neverSent.publicUrl)), storage.deleted)
        assertEquals(setOf(storage.keyOf(kept.publicUrl)), storage.objects.keys)
        assertFailsWith<UploadNotFound> { service.commit(ann, abandoned.publicUrl) }
        assertEquals(0, janitor.sweep())
    }

    @Test
    fun `a commit that wins the race against the janitor keeps its file`() = runTest {
        val ticket = service.start(ann, 10)
        storage.put(ticket.publicUrl, 10)
        clock.advance(Duration.ofHours(2))
        val id = UploadId("00000000000000000000000000000001")
        val stale = uploads.uncommittedExpiredBefore(clock.now(), 10)

        service.commit(ann, ticket.publicUrl)
        assertFalse(uploads.deleteUncommitted(stale.single().id))

        assertNotNull(storage.sizeOf(id.objectKey))
        assertNull(UploadId.fromObjectKey("uploads/x"))
    }
}
