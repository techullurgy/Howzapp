package com.techullurgy.howzapp.server.status.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.status.domain.InvalidStatus
import com.techullurgy.howzapp.server.status.domain.OwnerOnly
import com.techullurgy.howzapp.server.status.domain.StatusNotFound
import com.techullurgy.howzapp.server.status.domain.fakes.ANN
import com.techullurgy.howzapp.server.status.domain.fakes.BOB
import com.techullurgy.howzapp.server.status.domain.fakes.CID
import com.techullurgy.howzapp.server.status.domain.fakes.DAN
import com.techullurgy.howzapp.server.status.domain.fakes.InMemoryContacts
import com.techullurgy.howzapp.server.status.domain.fakes.InMemoryStatuses
import com.techullurgy.howzapp.server.status.domain.fakes.InMemoryViews
import com.techullurgy.howzapp.server.status.domain.fakes.MutableClock
import com.techullurgy.howzapp.server.status.domain.fakes.RecordingNotifier
import com.techullurgy.howzapp.server.status.domain.fakes.SequentialIds
import com.techullurgy.howzapp.server.status.domain.model.Media
import com.techullurgy.howzapp.server.status.domain.model.StatusContent
import com.techullurgy.howzapp.server.status.domain.model.StatusEvent
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusNotification
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class StatusServiceTest {
    private val clock = MutableClock()
    private val statuses = InMemoryStatuses()
    private val views = InMemoryViews(statuses)
    private val contacts = InMemoryContacts()
    private val notifier = RecordingNotifier()
    private val service = StatusService(statuses, views, contacts, notifier, clock, SequentialIds())
    private val projection = ContactProjection(contacts, notifier)
    private val janitor = StatusJanitor(statuses, clock)

    private val ann = Actor(ANN)
    private val bob = Actor(BOB)
    private val cid = Actor(CID)
    private val text = StatusContent.Text("hello", 0xFF00FF00)
    private fun media(url: String = "https://cdn.test/uploads/x") = Media("m1", url, null, "video/mp4", 10, null, null)

    private suspend fun setUp() {
        contacts.mutual(ANN, BOB)
        contacts.add(ANN, CID) // one-sided: cid doesn't have ann
        contacts.add(DAN, ANN) // one-sided: ann doesn't have dan
    }

    @Test
    fun `a status is seen by its owner and mutual contacts only, for 24 hours`() = runTest {
        setUp()
        val status = service.create(ann, "b1", text)

        assertEquals(clock.now() + Duration.ofHours(24), status.expiresAt)
        assertEquals(setOf(StatusNotification(ANN, StatusEvent.SyncTrigger), StatusNotification(BOB, StatusEvent.SyncTrigger)), notifier.take().toSet())
        assertEquals(listOf(status), service.feed(ann, Instant.EPOCH))
        assertEquals(listOf(status), service.feed(bob, Instant.EPOCH))
        assertEquals(emptyList(), service.feed(cid, Instant.EPOCH))
        assertEquals(emptyList(), service.feed(Actor(DAN), Instant.EPOCH))

        assertEquals(emptyList(), service.feed(bob, status.createdAt), "only statuses created after since")
        clock.advance(Duration.ofHours(24))
        assertEquals(emptyList(), service.feed(bob, Instant.EPOCH))
    }

    @Test
    fun `a retried creation returns the first status and pushes nothing`() = runTest {
        setUp()
        val first = service.create(ann, "b1", text)
        notifier.take()

        assertEquals(first, service.create(ann, "b1", StatusContent.Text("other", 0)))
        assertEquals(emptyList(), notifier.take())
        assertEquals(1, statuses.byId.size)
        service.create(bob, "b1", text)
        assertEquals(2, statuses.byId.size, "batch ids are per owner")
    }

    @Test
    fun `content limits`() = runTest {
        assertFailsWith<InvalidStatus> { service.create(ann, "b", StatusContent.Text(" ", 0)) }
        assertFailsWith<InvalidStatus> { service.create(ann, "b", StatusContent.Text("x".repeat(701), 0)) }
        assertFailsWith<InvalidStatus> { service.create(ann, "b", StatusContent.Video(media(), 31, null)) }
        assertFailsWith<InvalidStatus> { service.create(ann, "b", StatusContent.Audio(media(), -1)) }
        assertFailsWith<InvalidStatus> { service.create(ann, "b", StatusContent.Image(media("file:///etc/passwd"), null)) }
        assertFailsWith<InvalidStatus> { service.create(ann, "b", StatusContent.Image(media(), "x".repeat(701))) }
        assertFailsWith<InvalidStatus> { service.create(ann, "", text) }
        assertFailsWith<InvalidStatus> { service.create(ann, "x".repeat(65), text) }

        service.create(ann, "b1", StatusContent.Text("x".repeat(700), 0))
        service.create(ann, "b2", StatusContent.Video(media(), 30, "caption"))
        service.create(ann, "b3", StatusContent.Audio(media(), 0))
    }

    @Test
    fun `the first view of a mutual contact is recorded and pushed to the owner`() = runTest {
        setUp()
        val status = service.create(ann, "b1", text)
        notifier.take()
        clock.advance(Duration.ofMinutes(5))

        service.view(bob, status.id, ANN, clock.now().minusSeconds(60))
        service.view(bob, status.id, ANN, clock.now())
        service.view(ann, status.id, ANN, clock.now())

        val viewedAt = clock.now().minusSeconds(60)
        assertEquals(listOf(StatusNotification(ANN, StatusEvent.Viewed(status.id, BOB, viewedAt))), notifier.take())
        assertEquals(listOf(BOB to viewedAt), service.viewers(ann, status.id).map { it.viewer to it.viewedAt })
    }

    @Test
    fun `views can't be faked or forced`() = runTest {
        setUp()
        val status = service.create(ann, "b1", text)

        assertFailsWith<StatusNotFound> { service.view(cid, status.id, ANN, clock.now()) }
        assertFailsWith<StatusNotFound> { service.view(bob, status.id, CID, clock.now()) }
        assertFailsWith<StatusNotFound> { service.view(bob, StatusId("nope"), ANN, clock.now()) }

        service.view(bob, status.id, ANN, clock.now().plusSeconds(3_600))
        assertFailsWith<StatusNotFound> { service.view(Actor(DAN), status.id, ANN, Instant.EPOCH) } // not mutual either
        assertEquals(listOf(clock.now()), service.viewers(ann, status.id).map { it.viewedAt }, "a future time becomes now")
        assertFailsWith<OwnerOnly> { service.viewers(bob, status.id) }
    }

    @Test
    fun `a late view from an offline device still counts after expiry, until clean-up`() = runTest {
        setUp()
        val status = service.create(ann, "b1", text)
        clock.advance(Duration.ofHours(30))

        service.view(bob, status.id, ANN, status.createdAt.plusSeconds(10))
        assertEquals(1, service.viewers(ann, status.id).size)

        clock.advance(Duration.ofHours(17))
        assertEquals(0, janitor.sweep())
        clock.advance(Duration.ofHours(2))
        assertEquals(1, janitor.sweep())
        assertTrue(statuses.views.isEmpty())
        assertFailsWith<StatusNotFound> { service.viewers(ann, status.id) }
    }

    @Test
    fun `the owner deletes a status and its audience resyncs`() = runTest {
        setUp()
        val status = service.create(ann, "b1", text)
        service.view(bob, status.id, ANN, clock.now())
        notifier.take()

        assertFailsWith<OwnerOnly> { service.delete(bob, status.id) }
        service.delete(ann, status.id)

        assertEquals(setOf(ANN, BOB), notifier.take().map { it.recipient }.toSet())
        assertEquals(emptyList(), service.feed(bob, Instant.EPOCH))
        assertFailsWith<StatusNotFound> { service.delete(ann, status.id) }
    }

    @Test
    fun `becoming or ending mutual contacts resyncs both sides, replays change nothing`() = runTest {
        projection.contactAdded(ANN, BOB)
        assertEquals(emptyList(), notifier.take(), "one-sided")

        projection.contactAdded(BOB, ANN)
        assertEquals(setOf(ANN, BOB), notifier.take().map { it.recipient }.toSet())
        projection.contactAdded(BOB, ANN)
        assertEquals(emptyList(), notifier.take())

        val status = service.create(ann, "b1", text)
        assertEquals(listOf(status), service.feed(bob, Instant.EPOCH))

        projection.contactRemoved(ANN, BOB)
        assertEquals(setOf(ANN, BOB), notifier.take().filter { it.event == StatusEvent.SyncTrigger }.map { it.recipient }.toSet())
        assertEquals(emptyList(), service.feed(bob, Instant.EPOCH))
        projection.contactRemoved(ANN, BOB)
        assertEquals(emptyList(), notifier.take())
        projection.contactAdded(ANN, ANN)
        assertEquals(emptyList(), contacts.mutualContactsOf(ANN).toList())
    }
}
