package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.ANN
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.BOB
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.CID
import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.model.DeliveryStatus
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.PendingAck
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SyncAndReceiptsTest {
    private val f = ChatFixture()

    @Test
    fun `sync pages forward, history pages backward`() = runTest {
        val chat = f.conversations.createDirect(ANN, BOB.userId).conversation.id
        repeat(5) { f.messages.send(ANN, chat, "b$it", MessageContent.Text("m$it"), null) }

        assertEquals(listOf(chat), f.sync.handshake(BOB))
        assertEquals(listOf(1L, 2L), f.sync.sync(BOB, chat, 0, 2).messages.map { it.message.seqNo })
        assertEquals(listOf(5L), f.sync.sync(BOB, chat, 4, 2).messages.map { it.message.seqNo })
        assertEquals(listOf(5L, 4L), f.sync.history(BOB, chat, Long.MAX_VALUE, 2).map { it.message.seqNo })
        assertEquals(listOf(2L, 1L), f.sync.history(BOB, chat, 3, 10).map { it.message.seqNo })
        assertEquals(5, f.sync.sync(BOB, chat, 0, 0).messages.size + 4, "load size is at least 1")
    }

    @Test
    fun `receipts drive the sender's status and the pending acks`() = runTest {
        val group = f.conversations.createGroup(ANN, "G", listOf(BOB.userId, CID.userId), null).conversation.id
        val msg = f.messages.send(ANN, group, "b", MessageContent.Text("hi"), null).message
        f.notifier.take()

        val bobPage = f.sync.sync(BOB, group, msg.seqNo - 1, 10)
        assertEquals(false, bobPage.messages.single().isRead)
        assertEquals(PendingAck(group, msg.id, deliveryNeeded = true, readNeeded = true), bobPage.pendingAcks.last())

        f.receipts.ack(BOB, group, msg.id, AckType.DELIVERED)
        assertEquals(emptyList(), f.notifier.take(), "cid has not got it yet")
        f.receipts.ack(CID, group, msg.id, AckType.DELIVERED)
        assertEquals(listOf(ChatNotification(ANN.userId, ChatEvent.MessageUpdated(group, msg.id))), f.notifier.take())
        assertEquals(DeliveryStatus.DELIVERED, f.sync.history(ANN, group, Long.MAX_VALUE, 1).single().status)

        f.receipts.ack(BOB, group, msg.id, AckType.READ)
        f.receipts.ack(CID, group, msg.id, AckType.READ)
        f.receipts.ack(CID, group, msg.id, AckType.READ)
        assertEquals(1, f.notifier.take().size)
        assertEquals(DeliveryStatus.READ, f.sync.history(ANN, group, Long.MAX_VALUE, 1).single().status)
        assertEquals(true, f.sync.history(BOB, group, Long.MAX_VALUE, 1).single().isRead)
        assertEquals(emptyList(), f.sync.sync(BOB, group, msg.seqNo, 10).pendingAcks.filter { it.messageId == msg.id })

        f.receipts.ack(ANN, group, msg.id, AckType.READ) // own message: ignored
        assertEquals(emptyList(), f.notifier.take())
    }

    @Test
    fun `on connect, messages served but never acknowledged are asked for`() = runTest {
        val chat = f.conversations.createDirect(ANN, BOB.userId).conversation.id
        val served = f.messages.send(ANN, chat, "b1", MessageContent.Text("1"), null).message
        f.sync.sync(BOB, chat, 0, 10)
        f.messages.send(ANN, chat, "b2", MessageContent.Text("2"), null) // never served
        f.notifier.take()

        f.receipts.requestMissingReceipts(BOB.userId)
        assertEquals(
            listOf(ChatNotification(BOB.userId, ChatEvent.DeliveryReceiptRequired(chat, served.id, served.timestamp))),
            f.notifier.take(),
        )
        f.receipts.ack(BOB, chat, served.id, AckType.DELIVERED)
        f.notifier.take()
        f.receipts.requestMissingReceipts(BOB.userId)
        assertEquals(emptyList(), f.notifier.take())
    }
}
