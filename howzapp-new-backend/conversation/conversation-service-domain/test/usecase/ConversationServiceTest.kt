package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.AdminsOnly
import com.techullurgy.howzapp.server.conversation.domain.CannotChatWithSelf
import com.techullurgy.howzapp.server.conversation.domain.ConversationNotFound
import com.techullurgy.howzapp.server.conversation.domain.InvalidGroup
import com.techullurgy.howzapp.server.conversation.domain.NotAGroup
import com.techullurgy.howzapp.server.conversation.domain.ParticipantNotFound
import com.techullurgy.howzapp.server.conversation.domain.UnknownUsers
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.ANN
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.BOB
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.CID
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.DAN
import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationType
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import com.techullurgy.howzapp.server.platform.domain.UserId
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConversationServiceTest {
    private val f = ChatFixture()

    private fun systemEvents(id: com.techullurgy.howzapp.server.conversation.domain.model.ConversationId) =
        f.store.messages.filter { it.conversationId == id }.map { (it.content as MessageContent.System).event }

    @Test
    fun `a pair has one direct chat, whoever starts it`() = runTest {
        val first = f.conversations.createDirect(ANN, BOB.userId)
        val again = f.conversations.createDirect(BOB, ANN.userId)

        assertEquals(first.conversation.id, again.conversation.id)
        assertEquals(ConversationType.DIRECT, first.conversation.type)
        assertEquals(BOB.userId, first.peerId)
        assertEquals(ANN.userId, again.peerId)
        assertEquals(1, f.store.conversations.size)
    }

    @Test
    fun `direct chats need another, known user`() = runTest {
        assertThrows<CannotChatWithSelf> { f.conversations.createDirect(ANN, ANN.userId) }
        assertThrows<UnknownUsers> { f.conversations.createDirect(ANN, UserId("ghost")) }
    }

    @Test
    fun `a group starts with join messages and a sync for everyone`() = runTest {
        val group = f.conversations.createGroup(ANN, "  Trip ", listOf(BOB.userId, CID.userId, BOB.userId), "https://cdn/i.png")

        assertEquals("Trip", group.conversation.title)
        assertEquals(setOf(ANN.userId), group.conversation.adminIds)
        assertEquals(setOf(ANN.userId, BOB.userId, CID.userId), group.conversation.memberIds)
        assertEquals(3, group.conversation.lastSeqNo)
        assertEquals(listOf(ANN, BOB, CID).map { SystemEvent.UserJoined(it.userId) }, systemEvents(group.conversation.id))
        assertEquals(setOf(ANN, BOB, CID).map { it.userId }.toSet(), f.notifier.take().filter { it.event == ChatEvent.SyncTrigger }.map { it.recipient }.toSet())

        assertThrows<InvalidGroup> { f.conversations.createGroup(ANN, " ", listOf(BOB.userId), null) }
        assertThrows<InvalidGroup> { f.conversations.createGroup(ANN, "x", listOf(BOB.userId), "ftp://x") }
        assertThrows<UnknownUsers> { f.conversations.createGroup(ANN, "x", listOf(UserId("ghost")), null) }
    }

    @Test
    fun `admins rename, add and promote but others may not`() = runTest {
        val id = f.conversations.createGroup(ANN, "Trip", listOf(BOB.userId), null).conversation.id
        f.notifier.take()

        assertThrows<AdminsOnly> { f.conversations.updateGroup(BOB, id, "Mine", null) }
        val renamed = f.conversations.updateGroup(ANN, id, "Holiday", null)
        assertEquals("Holiday", renamed.conversation.title)
        f.conversations.updateGroup(ANN, id, "Holiday", null) // unchanged: no message

        f.conversations.addParticipant(ANN, id, CID.userId)
        f.conversations.addParticipant(ANN, id, CID.userId) // already in
        f.conversations.setAdmin(ANN, id, BOB.userId, admin = true)
        f.conversations.setAdmin(BOB, id, BOB.userId, admin = true) // no change
        assertThrows<ParticipantNotFound> { f.conversations.setAdmin(ANN, id, DAN.userId, admin = true) }

        assertEquals(
            listOf(
                SystemEvent.GroupNameChanged("Trip", "Holiday"),
                SystemEvent.UserJoined(CID.userId),
                SystemEvent.AdminPromoted(BOB.userId),
            ),
            systemEvents(id).drop(2),
        )
        assertTrue(f.notifier.sent.any { it.recipient == CID.userId && it.event == ChatEvent.SyncTrigger })
    }

    @Test
    fun `members leave, admins remove, and the last admin leaving hands over`() = runTest {
        val id = f.conversations.createGroup(ANN, "Trip", listOf(BOB.userId, CID.userId), null).conversation.id

        assertThrows<AdminsOnly> { f.conversations.removeParticipant(BOB, id, CID.userId) }
        f.conversations.removeParticipant(ANN, id, CID.userId)
        assertThrows<ParticipantNotFound> { f.conversations.removeParticipant(ANN, id, CID.userId) }
        assertThrows<ConversationNotFound> { f.conversations.get(CID, id) }

        f.notifier.take()
        f.conversations.removeParticipant(ANN, id, ANN.userId)
        val group = f.store.conversations.getValue(id)
        assertEquals(setOf(BOB.userId), group.adminIds)
        assertEquals(setOf(BOB.userId), group.memberIds)
        assertEquals(listOf(SystemEvent.UserLeft(ANN.userId), SystemEvent.AdminPromoted(BOB.userId)), systemEvents(id).takeLast(2))
        assertEquals(setOf(ANN.userId, BOB.userId), f.notifier.take().map { it.recipient }.toSet(), "the leaver hears about it too")
    }

    @Test
    fun `direct chats have no group operations and outsiders see nothing`() = runTest {
        val id = f.conversations.createDirect(ANN, BOB.userId).conversation.id
        assertThrows<NotAGroup> { f.conversations.removeParticipant(ANN, id, BOB.userId) }
        assertThrows<NotAGroup> { f.conversations.updateGroup(ANN, id, "x", null) }
        assertThrows<ConversationNotFound> { f.conversations.get(CID, id) }
        assertEquals(emptyList(), f.conversations.list(CID))
        assertNull(f.conversations.list(ANN).single().conversation.title)
    }

    @Test
    fun `the list carries unread counts per viewer`() = runTest {
        val id = f.conversations.createDirect(ANN, BOB.userId).conversation.id
        f.messages.send(ANN, id, "b1", MessageContent.Text("hi"), null)
        f.messages.send(ANN, id, "b2", MessageContent.Text("there"), null)

        assertEquals(2, f.conversations.list(BOB).single().unreadCount)
        assertEquals(0, f.conversations.list(ANN).single().unreadCount)
    }
}
