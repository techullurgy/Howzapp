package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.techullurgy.howzapp.feature.status.presentation.impl.Now
import com.techullurgy.howzapp.feature.status.presentation.impl.item
import com.techullurgy.howzapp.feature.status.presentation.impl.textContent
import com.techullurgy.howzapp.feature.status.presentation.impl.user
import com.techullurgy.howzapp.feature.status.presentation.impl.userStatuses

class StatusEntryListMappersTest {

    private val alice = user("alice")
    private val bob = user("bob")
    private val me = user("me", name = "Me", type = UserExistType.OWNER)
    private val users = listOf(alice, bob, me).associateBy { it.userId.id }

    private fun build(
        feed: List<com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses>,
        ownerId: String? = "me",
        pending: StatusOutboxEntry? = null,
    ) = buildStatusEntryList(feed, users, ownerId, ownerAvatarUrl = "https://cdn/me.png", pending = pending, now = Now)

    private fun outbox(status: StatusOutboxStatus, progress: Float?, content: StatusContent = textContent()) =
        StatusOutboxEntry("o1", content, null, status, progress, Now, Now)

    @Test
    fun `when the feed is empty then the list is loaded with nothing in it`() {
        val state = build(emptyList())

        assertFalse(state.isLoading)
        assertNull(state.mine.entry)
        assertTrue(state.recent.isEmpty() && state.viewed.isEmpty())
    }

    @Test
    fun `contacts with an unseen status are recent and fully seen ones are viewed`() {
        val state = build(
            listOf(
                userStatuses("alice", item("a1", "alice", seen = false)),
                userStatuses("bob", item("b1", "bob", seen = true)),
            )
        )

        assertEquals(listOf("alice"), state.recent.map { it.userId })
        assertEquals(listOf("bob"), state.viewed.map { it.userId })
    }

    @Test
    fun `a contact with some seen and some unseen statuses is recent and keeps the ring segments`() {
        val state = build(
            listOf(userStatuses("alice", item("a1", "alice", hoursAgo = 3, seen = true), item("a2", "alice", hoursAgo = 1, seen = false)))
        )

        assertEquals(listOf(true, false), state.recent.single().segmentsSeen)
    }

    @Test
    fun `the feed order is kept inside each section`() {
        val state = build(
            listOf(
                userStatuses("bob", item("b1", "bob")),
                userStatuses("alice", item("a1", "alice")),
            )
        )

        assertEquals(listOf("bob", "alice"), state.recent.map { it.userId })
    }

    @Test
    fun `the entry shows the name the avatar and the age of the newest status`() {
        val entry = build(
            listOf(userStatuses("alice", item("a1", "alice", hoursAgo = 5), item("a2", "alice", hoursAgo = 2)))
        ).recent.single()

        assertEquals("Alice", entry.name)
        assertEquals("2h ago", entry.timeText)
    }

    @Test
    fun `an unknown user is shown by id`() {
        val state = build(listOf(userStatuses("ghost", item("g1", "ghost"))))

        assertEquals("ghost", state.recent.single().name)
    }

    @Test
    fun `the own statuses go to the own row and not to a section and always show as active`() {
        val state = build(
            listOf(
                userStatuses("me", item("m1", "me", hoursAgo = 1, seen = true), item("m2", "me", hoursAgo = 0, seen = true)),
                userStatuses("alice", item("a1", "alice")),
            )
        )

        assertEquals(listOf("alice"), state.recent.map { it.userId })
        assertEquals(listOf(false, false), state.mine.entry?.segmentsSeen)
        assertEquals("just now", state.mine.entry?.timeText)
        assertEquals("https://cdn/me.png", state.mine.avatarUrl)
    }

    @Test
    fun `the owner is recognised by its user type when the owner id is not known`() {
        val state = build(listOf(userStatuses("me", item("m1", "me", seen = true))), ownerId = null)

        assertEquals("me", state.mine.entry?.userId)
        assertTrue(state.recent.isEmpty() && state.viewed.isEmpty())
    }

    @Test
    fun `when a status is uploading then the pending row carries kind and percent`() {
        val image = StatusContent.Image(
            com.techullurgy.howzapp.feature.status.domain.api.models.StatusMedia("file://x", null, "image/jpeg", 1, null, null), null
        )

        val pending = build(emptyList(), pending = outbox(StatusOutboxStatus.PENDING, 0.4f, image)).mine.pending!!

        assertEquals("photo", pending.kind)
        assertEquals(40, pending.progressPercent)
        assertFalse(pending.failed)
    }

    @Test
    fun `when a text status waits then there is no percent and when it failed it is marked failed`() {
        val waiting = build(emptyList(), pending = outbox(StatusOutboxStatus.PENDING, null)).mine.pending!!
        val failed = build(emptyList(), pending = outbox(StatusOutboxStatus.FAILED, null)).mine.pending!!

        assertEquals("text", waiting.kind)
        assertNull(waiting.progressPercent)
        assertTrue(failed.failed)
        assertEquals("o1", failed.outboxId)
    }

    @Test
    fun `no pending status gives no pending row`() {
        assertNull(build(emptyList()).mine.pending)
    }
}
