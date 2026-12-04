package com.techullurgy.howzapp.server.conversation.data.r2dbc

import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.model.DeliveryStatus
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import com.techullurgy.howzapp.server.conversation.domain.usecase.AckType
import com.techullurgy.howzapp.server.conversation.domain.usecase.ConversationService
import com.techullurgy.howzapp.server.conversation.domain.usecase.MessageLog
import com.techullurgy.howzapp.server.conversation.domain.usecase.MessageService
import com.techullurgy.howzapp.server.conversation.domain.usecase.MessageViewer
import com.techullurgy.howzapp.server.conversation.domain.usecase.ReceiptService
import com.techullurgy.howzapp.server.conversation.domain.usecase.SyncService
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.testing.r2dbc.TestDatabase
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

/** The use cases over the real adapters (no transactions here; the app test covers those). */
class UseCasesOverR2dbcTest {
    private val ann = Actor(UserId("ann"))
    private val bob = Actor(UserId("bob"))
    private val cid = Actor(UserId("cid"))

    @Test
    fun `a group conversation from creation to read receipts`() = runTest {
        val db = TestDatabase.create("db/migration/V1__conversation_schema.sql", "db/migration/V2__message_hidden.sql")
        val conversations = R2dbcConversationRepository(db)
        val messages = R2dbcMessageRepository(db)
        val receipts = R2dbcReceiptRepository(db)
        val users = R2dbcKnownUserRepository(db).apply { listOf(ann, bob, cid).forEach { add(it.userId, Instant.EPOCH) } }
        val sent = mutableListOf<ChatNotification>()
        var next = 0
        val ids = IdGenerator { "id${++next}" }
        val clock = Clock { Instant.parse("2026-01-01T00:00:00Z").plusSeconds(next.toLong()) }
        val log = MessageLog(conversations, messages, ids, clock)
        val viewer = MessageViewer(messages, receipts)
        val chat = ConversationService(conversations, receipts, users, log, { sent += it }, ids, clock)
        val send = MessageService(conversations, messages, log, viewer, { sent += it }, clock)
        val acks = ReceiptService(conversations, messages, receipts, { sent += it }, clock)
        val sync = SyncService(conversations, messages, receipts, viewer, clock)

        val group = chat.createGroup(ann, "Trip", listOf(bob.userId, cid.userId), null).conversation.id
        val hi = send.send(ann, group, "b1", MessageContent.Text("hi"), null).message
        assertEquals(hi.id, send.send(ann, group, "b1", MessageContent.Text("hi"), null).message.id)
        chat.removeParticipant(ann, group, cid.userId)

        val page = sync.sync(bob, group, 0, 50)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), page.messages.map { it.message.seqNo })
        assertEquals(MessageContent.System(SystemEvent.UserLeft(cid.userId)), page.messages.last().message.content)
        assertEquals(5, chat.list(bob).single().unreadCount, "three joins, the message, the leave")
        assertEquals(5, page.pendingAcks.size)

        acks.ack(bob, group, hi.id, AckType.READ)
        assertEquals(DeliveryStatus.READ, sync.history(ann, group, Long.MAX_VALUE, 5).first { it.message.id == hi.id }.status, "cid left: bob is the only recipient")
        assertEquals(4, chat.list(bob).single().unreadCount)
    }
}
