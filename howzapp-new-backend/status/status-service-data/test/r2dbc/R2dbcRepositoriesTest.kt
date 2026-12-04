package com.techullurgy.howzapp.server.status.data.r2dbc

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.testing.r2dbc.TestDatabase
import com.techullurgy.howzapp.server.status.domain.model.Media
import com.techullurgy.howzapp.server.status.domain.model.Status
import com.techullurgy.howzapp.server.status.domain.model.StatusContent
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusView
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.r2dbc.core.DatabaseClient
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class R2dbcRepositoriesTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val ann = UserId("ann")
    private val bob = UserId("bob")
    private val cid = UserId("cid")
    private val media = Media("m1", "https://cdn.test/uploads/a", "https://cdn.test/uploads/t", "video/mp4", 1234, 720, 1280)

    private fun status(id: String, owner: UserId = ann, minutesAgo: Long = 0, batch: String = id, content: StatusContent = StatusContent.Text("hi $id", 0xFF112233)) =
        Status(StatusId(id), owner, content, now.minus(Duration.ofMinutes(minutesAgo)), now.minus(Duration.ofMinutes(minutesAgo)) + Status.LIFETIME, batch)

    private fun withDb(block: suspend (DatabaseClient) -> Unit) = runTest { block(TestDatabase.create("db/migration/V1__status_schema.sql")) }

    @Test
    fun `every content kind round-trips, batches are unique per owner`() = withDb { db ->
        val statuses = R2dbcStatusRepository(db)
        val all = listOf(
            status("s1"),
            status("s2", content = StatusContent.Image(media, "caption")),
            status("s3", content = StatusContent.Video(media, 30, null)),
            status("s4", content = StatusContent.Audio(media.copy(thumbnailUrl = null, width = null, height = null), 12)),
        )
        all.forEach { assertTrue(statuses.insert(it)) }

        all.forEach { assertEquals(it, statuses.findById(it.id)) }
        assertFalse(statuses.insert(status("s9", batch = "s1")))
        assertTrue(statuses.insert(status("s10", owner = bob, batch = "s1")))
        assertEquals(StatusId("s1"), statuses.findByBatch(ann, "s1")?.id)
        assertNull(statuses.findByBatch(cid, "s1"))
    }

    @Test
    fun `the feed holds active statuses of the given owners after since, oldest first`() = withDb { db ->
        val statuses = R2dbcStatusRepository(db)
        statuses.insert(status("old", minutesAgo = 25 * 60))
        statuses.insert(status("a2", minutesAgo = 10))
        statuses.insert(status("a1", minutesAgo = 20))
        statuses.insert(status("b1", owner = bob, minutesAgo = 5))
        statuses.insert(status("c1", owner = cid, minutesAgo = 5))

        assertEquals(listOf("a1", "a2", "b1"), statuses.feed(setOf(ann, bob), Instant.EPOCH, now, 10).map { it.id.value })
        assertEquals(listOf("a2", "b1"), statuses.feed(setOf(ann, bob), now.minus(Duration.ofMinutes(15)), now, 10).map { it.id.value })
        assertEquals(listOf("a1"), statuses.feed(setOf(ann, bob), Instant.EPOCH, now, 1).map { it.id.value })
        assertEquals(emptyList(), statuses.feed(emptySet(), Instant.EPOCH, now, 10))
    }

    @Test
    fun `views are counted once, need the status and go with it`() = withDb { db ->
        val statuses = R2dbcStatusRepository(db)
        val views = R2dbcViewRepository(db)
        statuses.insert(status("s1"))

        assertTrue(views.addIfAbsent(StatusView(StatusId("s1"), bob, now.plusSeconds(2))))
        assertFalse(views.addIfAbsent(StatusView(StatusId("s1"), bob, now.plusSeconds(3))))
        assertTrue(views.addIfAbsent(StatusView(StatusId("s1"), cid, now.plusSeconds(1))))
        assertFalse(views.addIfAbsent(StatusView(StatusId("gone"), bob, now)))
        assertEquals(listOf(cid, bob), views.viewersOf(StatusId("s1")).map { it.viewer })

        statuses.delete(StatusId("s1"))
        assertEquals(emptyList(), views.viewersOf(StatusId("s1")))
    }

    @Test
    fun `expired statuses are removed in batches with their views`() = withDb { db ->
        val statuses = R2dbcStatusRepository(db)
        val views = R2dbcViewRepository(db)
        statuses.insert(status("e1", minutesAgo = 50 * 60))
        statuses.insert(status("e2", minutesAgo = 49 * 60))
        statuses.insert(status("live", minutesAgo = 60))
        views.addIfAbsent(StatusView(StatusId("e1"), bob, now))

        assertEquals(1, statuses.deleteExpiredBefore(now.minus(Duration.ofDays(1)), limit = 1))
        assertEquals(1, statuses.deleteExpiredBefore(now.minus(Duration.ofDays(1)), limit = 10))
        assertEquals(0, statuses.deleteExpiredBefore(now.minus(Duration.ofDays(1)), limit = 10))
        assertNull(statuses.findById(StatusId("e1")))
        assertEquals(StatusId("live"), statuses.findById(StatusId("live"))?.id)
        assertEquals(emptyList(), views.viewersOf(StatusId("e1")))
    }

    @Test
    fun `mutual contacts need both directions`() = withDb { db ->
        val contacts = R2dbcContactGraph(db)
        contacts.add(ann, bob)
        contacts.add(ann, bob)
        contacts.add(bob, ann)
        contacts.add(ann, cid)
        contacts.add(UserId("dan"), ann)

        assertEquals(setOf(bob), contacts.mutualContactsOf(ann))
        assertEquals(setOf(ann), contacts.mutualContactsOf(bob))
        assertTrue(contacts.areMutual(ann, bob))
        assertFalse(contacts.areMutual(ann, cid))

        contacts.remove(bob, ann)
        contacts.remove(bob, ann)
        assertEquals(emptySet(), contacts.mutualContactsOf(ann))
        assertFalse(contacts.areMutual(bob, ann))
    }
}
