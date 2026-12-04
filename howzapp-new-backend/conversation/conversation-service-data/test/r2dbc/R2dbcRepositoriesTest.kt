package com.techullurgy.howzapp.server.conversation.data.r2dbc

import com.techullurgy.howzapp.server.conversation.domain.model.Conversation
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationType
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.Participant
import com.techullurgy.howzapp.server.conversation.domain.model.PendingAck
import com.techullurgy.howzapp.server.conversation.domain.model.PollOption
import com.techullurgy.howzapp.server.conversation.domain.model.Reaction
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.testing.r2dbc.TestDatabase
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.r2dbc.core.DatabaseClient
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
    private val chatId = ConversationId("c1")

    private fun withDb(block: suspend (DatabaseClient) -> Unit) = runTest { block(TestDatabase.create("db/migration/V1__conversation_schema.sql", "db/migration/V2__message_hidden.sql")) }

    private fun direct(id: ConversationId = chatId, a: UserId = ann, b: UserId = bob) = Conversation(
        id, ConversationType.DIRECT, null, null, a, now, 0, listOf(Participant(a, false, now), Participant(b, false, now.plusSeconds(1))),
    )

    private fun message(seq: Long, sender: UserId = ann, content: MessageContent = MessageContent.Text("m$seq"), batch: String? = "b$seq") =
        Message(MessageId("m$seq"), chatId, seq, sender, content, now.plusSeconds(seq), localBatchId = batch)

    private suspend fun seeded(db: DatabaseClient): Pair<R2dbcConversationRepository, R2dbcMessageRepository> {
        val conversations = R2dbcConversationRepository(db)
        conversations.create(direct(), Conversation.directKey(ann, bob))
        return conversations to R2dbcMessageRepository(db)
    }

    @Test
    fun `conversations, direct keys, participants and seqNos`() = withDb { db ->
        val conversations = R2dbcConversationRepository(db)
        val key = Conversation.directKey(ann, bob)
        assertTrue(conversations.create(direct(), key))
        assertFalse(conversations.create(direct(ConversationId("c2")), key), "one direct chat per pair")
        assertNull(conversations.findById(ConversationId("c2")))
        assertEquals(direct(), conversations.findDirect(key))

        val group = Conversation(ConversationId("g1"), ConversationType.GROUP, "Trip", null, ann, now.plusSeconds(5), 0, listOf(Participant(ann, true, now)))
        conversations.create(group, null)
        assertTrue(conversations.addParticipant(group.id, Participant(cid, false, now.plusSeconds(6))))
        assertFalse(conversations.addParticipant(group.id, Participant(cid, false, now.plusSeconds(7))))
        assertTrue(conversations.setAdmin(group.id, cid, true))
        assertFalse(conversations.setAdmin(group.id, cid, true))
        conversations.updateGroup(group.id, "Holiday", "https://cdn/i.png")
        assertEquals(1, conversations.nextSeqNo(group.id))
        assertEquals(2, conversations.nextSeqNo(group.id))

        val stored = checkNotNull(conversations.findById(group.id))
        assertEquals("Holiday", stored.title)
        assertEquals(2, stored.lastSeqNo)
        assertEquals(setOf(ann, cid), stored.adminIds)
        assertEquals(listOf(chatId, group.id), conversations.conversationsOf(ann).map { it.id })
        assertEquals(listOf(group.id), conversations.conversationsOf(cid).map { it.id })

        assertTrue(conversations.removeParticipant(group.id, cid))
        assertFalse(conversations.removeParticipant(group.id, cid))
        assertEquals(emptyList(), conversations.conversationsOf(cid))
    }

    @Test
    fun `messages keep every kind of content and page both ways`() = withDb { db ->
        val (_, messages) = seeded(db)
        val contents = listOf(
            MessageContent.Text("hello"),
            MessageContent.Poll("Q?", listOf(PollOption("a", "A", listOf(bob)), PollOption("b", "B")), multipleAnswers = true),
            MessageContent.System(SystemEvent.GroupNameChanged("old", "new")),
            MessageContent.Other("image", """{"medias":[{"id":"x"}],"caption":null}"""),
        )
        contents.forEachIndexed { i, content -> assertTrue(messages.insert(message(i + 1L, content = content))) }
        assertFalse(messages.insert(message(9, batch = "b1").copy(id = MessageId("dup"))), "same sender and batch")
        assertTrue(messages.insert(message(5, sender = bob, batch = "b1")), "another sender may use the same batch id")

        assertEquals(contents, messages.after(chatId, 0, 4).map { it.content })
        assertEquals(listOf(5L, 4L), messages.before(chatId, Long.MAX_VALUE, 2).map { it.seqNo })
        assertEquals(listOf(2L, 1L), messages.before(chatId, 3, 10).map { it.seqNo })
        assertEquals(MessageId("m1"), messages.findByBatch(chatId, ann, "b1")?.id)
        assertEquals(message(1, content = contents[0]), messages.findById(chatId, MessageId("m1"), forUpdate = true))
        assertNull(messages.findById(ConversationId("other"), MessageId("m1")))

        messages.update(message(1).copy(content = MessageContent.Text("edited"), edited = true, deleted = true))
        val updated = checkNotNull(messages.findById(chatId, MessageId("m1")))
        assertEquals(MessageContent.Text("edited"), updated.content)
        assertTrue(updated.edited && updated.deleted)
    }

    @Test
    fun `reactions are one per user and stars are personal`() = withDb { db ->
        val (_, messages) = seeded(db)
        messages.insert(message(1))
        val id = MessageId("m1")
        messages.setReaction(id, Reaction(bob, "👍", now))
        messages.setReaction(id, Reaction(bob, "❤️", now.plusSeconds(1)))
        messages.setReaction(id, Reaction(ann, "😀", now.plusSeconds(2)))
        assertEquals(listOf("❤️", "😀"), messages.reactionsOf(listOf(id))[id]?.map { it.emoji })
        assertTrue(messages.removeReaction(id, ann))
        assertFalse(messages.removeReaction(id, ann))
        messages.clearReactions(id)
        assertEquals(emptyMap(), messages.reactionsOf(listOf(id)))

        assertTrue(messages.setStar(id, bob, true))
        assertFalse(messages.setStar(id, bob, true))
        assertEquals(setOf(id), messages.starredAmong(bob, listOf(id)))
        assertEquals(emptySet(), messages.starredAmong(ann, listOf(id)))
        assertTrue(messages.setStar(id, bob, false))
    }

    @Test
    fun `messages hidden for one user stay visible to others, and a closed poll stays closed`() = withDb { db ->
        val (_, messages) = seeded(db)
        messages.insert(message(1))
        val id = MessageId("m1")
        assertTrue(messages.hide(id, bob))
        assertFalse(messages.hide(id, bob))
        assertEquals(setOf(id), messages.hiddenAmong(bob, listOf(id)))
        assertEquals(emptySet(), messages.hiddenAmong(ann, listOf(id)))

        val poll = message(2).copy(content = MessageContent.Poll("Q?", listOf(PollOption("a", "A"), PollOption("b", "B")), false, closed = true))
        messages.insert(poll)
        assertEquals(poll.content, messages.findById(poll.conversationId, poll.id)?.content)
    }

    @Test
    fun `receipts keep the first time of each step and feed pending acks and unread counts`() = withDb { db ->
        val (_, messages) = seeded(db)
        listOf(message(1), message(2), message(3), message(4, sender = bob)).forEach { messages.insert(it) }
        messages.update(message(3).copy(deleted = true))
        val receipts = R2dbcReceiptRepository(db)
        val (m1, m2) = MessageId("m1") to MessageId("m2")

        receipts.markFetched(bob, listOf(m1, m2), now)
        receipts.markFetched(bob, listOf(m1), now.plusSeconds(9))
        assertEquals(listOf(m1, m2), receipts.fetchedButUnacked(bob, 10).map { it.id })

        receipts.markDelivered(m1, bob, now.plusSeconds(1))
        receipts.markRead(m2, bob, now.plusSeconds(2))
        receipts.markRead(m2, bob, now.plusSeconds(3))
        val all = receipts.receiptsOf(listOf(m1, m2))
        assertEquals(now, all.getValue(m1).single().fetchedAt)
        assertEquals(now.plusSeconds(1), all.getValue(m1).single().deliveredAt)
        assertNull(all.getValue(m1).single().readAt)
        assertEquals(now.plusSeconds(2), all.getValue(m2).single().readAt)
        assertEquals(now.plusSeconds(2), all.getValue(m2).single().deliveredAt, "reading counts as delivered")

        assertEquals(emptyList(), receipts.fetchedButUnacked(bob, 10))
        assertEquals(listOf(PendingAck(chatId, m1, deliveryNeeded = false, readNeeded = true)), receipts.pendingFor(bob, chatId, 10))
        assertEquals(mapOf(chatId to 1), receipts.unreadCounts(bob, listOf(chatId)))
        assertEquals(mapOf(chatId to 1), receipts.unreadCounts(ann, listOf(chatId)), "bob's message")
        assertEquals(emptyMap(), receipts.unreadCounts(ann, emptyList()))
    }

    @Test
    fun `known users are added once`() = withDb { db ->
        val users = R2dbcKnownUserRepository(db)
        users.add(ann, now)
        users.add(ann, now.plusSeconds(1))
        assertEquals(setOf(ann), users.existing(listOf(ann, bob)))
        assertEquals(emptySet(), users.existing(emptyList()))
    }
}
