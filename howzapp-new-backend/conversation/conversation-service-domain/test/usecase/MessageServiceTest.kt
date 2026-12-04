package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.model.PollOptionEdit
import com.techullurgy.howzapp.server.conversation.domain.NotAPoll
import com.techullurgy.howzapp.server.conversation.domain.InvalidPollEdit
import com.techullurgy.howzapp.server.conversation.domain.PollClosed
import com.techullurgy.howzapp.server.conversation.domain.DeleteWindowPassed
import com.techullurgy.howzapp.server.conversation.domain.EditWindowPassed
import com.techullurgy.howzapp.server.conversation.domain.ConversationNotFound
import com.techullurgy.howzapp.server.conversation.domain.InvalidMessage
import com.techullurgy.howzapp.server.conversation.domain.InvalidPollVote
import com.techullurgy.howzapp.server.conversation.domain.InvalidReply
import com.techullurgy.howzapp.server.conversation.domain.MessageDeleted
import com.techullurgy.howzapp.server.conversation.domain.MessageNotFound
import com.techullurgy.howzapp.server.conversation.domain.NotEditable
import com.techullurgy.howzapp.server.conversation.domain.SenderOnly
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.ANN
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.BOB
import com.techullurgy.howzapp.server.conversation.domain.fakes.ChatFixture.Companion.CID
import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.DeliveryStatus
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.PollOption
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MessageServiceTest {
    private val f = ChatFixture()
    private var chat = ConversationId("unset")

    private suspend fun direct(): ConversationId = f.conversations.createDirect(ANN, BOB.userId).conversation.id.also { chat = it }

    private suspend fun text(sender: com.techullurgy.howzapp.server.platform.domain.Actor, batch: String, text: String = "hi") =
        f.messages.send(sender, chat, batch, MessageContent.Text(text), null).message

    @Test
    fun `sending numbers messages, triggers a sync for all and is idempotent per batch`() = runTest {
        direct()
        val first = f.messages.send(ANN, chat, "b1", MessageContent.Text("hi"), null)
        val second = text(BOB, "b1", "yo") // same batch id, other sender: a new message

        assertEquals(1, first.message.seqNo)
        assertEquals(2, second.seqNo)
        assertEquals(DeliveryStatus.SENT, first.status)
        assertEquals(null, first.isRead)
        assertEquals(setOf(ANN.userId, BOB.userId), f.notifier.take().map { it.recipient }.toSet())

        val resent = f.messages.send(ANN, chat, "b1", MessageContent.Text("hi again"), null)
        assertEquals(first.message.id, resent.message.id)
        assertEquals(MessageContent.Text("hi"), resent.message.content)
        assertEquals(emptyList(), f.notifier.sent, "a resend changes nothing")
        assertEquals(2, f.store.messages.size)
    }

    @Test
    fun `what clients may send`() = runTest {
        direct()
        assertThrows<InvalidMessage> { f.messages.send(ANN, chat, "b", MessageContent.Text("  "), null) }
        assertThrows<InvalidMessage> { f.messages.send(ANN, chat, "", MessageContent.Text("x"), null) }
        assertThrows<InvalidMessage> { f.messages.send(ANN, chat, "b", MessageContent.System(SystemEvent.UserJoined(ANN.userId)), null) }
        assertThrows<InvalidMessage> { f.messages.send(ANN, chat, "b", MessageContent.Poll("Q", listOf(PollOption("a", "A")), false), null) }
        assertThrows<InvalidReply> { f.messages.send(ANN, chat, "b", MessageContent.Text("x"), MessageId("nope")) }
        assertThrows<ConversationNotFound> { f.messages.send(CID, chat, "b", MessageContent.Text("x"), null) }

        val poll = f.messages.send(
            ANN, chat, "p",
            MessageContent.Poll("Q", listOf(PollOption("a", "A", listOf(BOB.userId)), PollOption("b", "B")), false), null,
        ).message.content as MessageContent.Poll
        assertTrue(poll.options.all { it.voters.isEmpty() }, "votes can't be sent with the poll")

        val other = MessageContent.Other("image", """{"medias":[]}""")
        assertEquals(other, f.messages.send(ANN, chat, "i", other, null).message.content)
        val reply = f.messages.send(BOB, chat, "r", MessageContent.Text("re"), MessageId("id3")) // the poll
        assertEquals(MessageId("id3"), reply.message.replyTo)
    }

    @Test
    fun `only the sender edits text and deletes, and deletion hides content and reactions`() = runTest {
        direct()
        val msg = text(ANN, "b1")
        f.messages.react(BOB, chat, msg.id, "👍")
        f.notifier.take()

        assertThrows<SenderOnly> { f.messages.edit(BOB, chat, msg.id, "changed") }
        f.messages.edit(ANN, chat, msg.id, "changed")
        assertEquals(MessageContent.Text("changed"), f.store.messages.single().content)
        assertTrue(f.store.messages.single().edited)
        assertEquals(setOf(ChatEvent.MessageUpdated(chat, msg.id)), f.notifier.take().map { it.event }.toSet())

        assertThrows<SenderOnly> { f.messages.delete(BOB, chat, msg.id) }
        f.messages.delete(ANN, chat, msg.id)
        f.messages.delete(ANN, chat, msg.id) // again: nothing
        assertTrue(f.store.messages.single().deleted)
        assertEquals(2, f.notifier.take().size)
        assertThrows<MessageDeleted> { f.messages.edit(ANN, chat, msg.id, "x") }
        assertThrows<MessageDeleted> { f.messages.react(BOB, chat, msg.id, "😀") }
        assertTrue(f.sync.history(BOB, chat, Long.MAX_VALUE, 10).single().reactions.isEmpty())

        val image = f.messages.send(ANN, chat, "img", MessageContent.Other("image", "{}"), null).message
        assertThrows<NotEditable> { f.messages.edit(ANN, chat, image.id, "x") }
        assertThrows<MessageNotFound> { f.messages.edit(ANN, chat, MessageId("nope"), "x") }
    }

    @Test
    fun `one reaction per user and removing a missing one is silent`() = runTest {
        direct()
        val msg = text(ANN, "b1")
        f.messages.react(BOB, chat, msg.id, "👍")
        f.clock.advance()
        f.messages.react(BOB, chat, msg.id, "❤️")
        f.messages.react(ANN, chat, msg.id, "😀")
        assertEquals(listOf("❤️", "😀"), f.sync.history(ANN, chat, Long.MAX_VALUE, 10).single().reactions.map { it.emoji })

        f.notifier.take()
        f.messages.react(BOB, chat, msg.id, null)
        f.messages.react(BOB, chat, msg.id, " ")
        assertEquals(1, f.notifier.take().map { it.event }.distinct().size)
        assertEquals(listOf("😀"), f.sync.history(ANN, chat, Long.MAX_VALUE, 10).single().reactions.map { it.emoji })
    }

    @Test
    fun `stars are personal`() = runTest {
        direct()
        val msg = text(ANN, "b1")
        f.notifier.take()
        f.messages.star(BOB, chat, msg.id, starred = true)
        f.messages.star(BOB, chat, msg.id, starred = true)

        assertEquals(listOf(ChatNotification(BOB.userId, ChatEvent.MessageUpdated(chat, msg.id))), f.notifier.take())
        assertTrue(f.sync.history(BOB, chat, Long.MAX_VALUE, 10).single().starred)
        assertFalse(f.sync.history(ANN, chat, Long.MAX_VALUE, 10).single().starred)
    }

    @Test
    fun `poll votes replace the voter's choices`() = runTest {
        direct()
        val poll = f.messages.send(ANN, chat, "p", MessageContent.Poll("Q", listOf(PollOption("a", "A"), PollOption("b", "B")), false), null).message
        fun options() = (f.store.messages.single().content as MessageContent.Poll).options.associate { it.id to it.voters }

        f.messages.votePoll(BOB, chat, poll.id, listOf("a"))
        f.messages.votePoll(ANN, chat, poll.id, listOf("a"))
        f.messages.votePoll(BOB, chat, poll.id, listOf("b"))
        assertEquals(mapOf("a" to listOf(ANN.userId), "b" to listOf(BOB.userId)), options())
        f.messages.votePoll(BOB, chat, poll.id, emptyList())
        assertEquals(mapOf("a" to listOf(ANN.userId), "b" to emptyList()), options())

        assertThrows<InvalidPollVote> { f.messages.votePoll(BOB, chat, poll.id, listOf("a", "b")) }
        assertThrows<InvalidPollVote> { f.messages.votePoll(BOB, chat, poll.id, listOf("z")) }
    }

    @Test
    fun `edits stop after 15 minutes and deleting for everyone after 2 days`() = runTest {
        direct()
        val msg = text(ANN, "b1")
        f.clock.advance(java.time.Duration.ofMinutes(15))
        f.messages.edit(ANN, chat, msg.id, "just in time")
        f.clock.advance(java.time.Duration.ofSeconds(1))
        assertThrows<EditWindowPassed> { f.messages.edit(ANN, chat, msg.id, "too late") }

        f.clock.advance(java.time.Duration.ofDays(2))
        assertThrows<DeleteWindowPassed> { f.messages.delete(ANN, chat, msg.id) }
        f.messages.deleteForMe(ANN, chat, msg.id)
    }

    @Test
    fun `delete for me hides a message from you only and tells only your devices`() = runTest {
        direct()
        val msg = text(ANN, "b1")
        f.messages.react(BOB, chat, msg.id, "👍")
        f.notifier.take()

        f.messages.deleteForMe(BOB, chat, msg.id)
        f.messages.deleteForMe(BOB, chat, msg.id)

        assertEquals(listOf(ChatNotification(BOB.userId, ChatEvent.MessageUpdated(chat, msg.id))), f.notifier.take())
        val bobs = f.sync.history(BOB, chat, Long.MAX_VALUE, 10).single()
        assertTrue(bobs.hiddenForMe)
        assertEquals(emptyList(), bobs.reactions)
        assertFalse(f.sync.history(ANN, chat, Long.MAX_VALUE, 10).single().hiddenForMe)
        assertThrows<ConversationNotFound> { f.messages.deleteForMe(CID, chat, msg.id) }
    }

    @Test
    fun `only the sender closes a poll, which then takes no votes`() = runTest {
        direct()
        val poll = f.messages.send(ANN, chat, "p", MessageContent.Poll("Q", listOf(PollOption("a", "A"), PollOption("b", "B")), false), null).message
        f.messages.votePoll(BOB, chat, poll.id, listOf("a"))

        assertThrows<SenderOnly> { f.messages.closePoll(BOB, chat, poll.id) }
        f.messages.closePoll(ANN, chat, poll.id)
        f.messages.closePoll(ANN, chat, poll.id)

        val closed = f.store.messages.single().content as MessageContent.Poll
        assertTrue(closed.closed)
        assertEquals(listOf(BOB.userId), closed.options.first().voters)
        assertThrows<PollClosed> { f.messages.votePoll(BOB, chat, poll.id, listOf("b")) }
        assertThrows<PollClosed> { f.messages.editPoll(ANN, chat, poll.id, "Q2", listOf(PollOptionEdit("a", "A"), PollOptionEdit(null, "C"))) }
        val text = text(ANN, "t")
        assertThrows<NotAPoll> { f.messages.closePoll(ANN, chat, text.id) }
    }

    @Test
    fun `editing a poll keeps the votes of kept options and numbers new ones`() = runTest {
        direct()
        val poll = f.messages.send(ANN, chat, "p", MessageContent.Poll("Q", listOf(PollOption("option_1", "A"), PollOption("option_2", "B")), true), null).message
        f.messages.votePoll(BOB, chat, poll.id, listOf("option_1", "option_2"))

        f.messages.editPoll(ANN, chat, poll.id, " Lunch? ", listOf(PollOptionEdit("option_1", "Pizza"), PollOptionEdit(null, "Tacos"), PollOptionEdit(null, "Sushi")))

        val stored = f.store.messages.single()
        val edited = stored.content as MessageContent.Poll
        assertEquals("Lunch?", edited.question)
        assertEquals(listOf("option_1" to "Pizza", "option_3" to "Tacos", "option_4" to "Sushi"), edited.options.map { it.id to it.title })
        assertEquals(listOf(BOB.userId), edited.options.first().voters)
        assertTrue(stored.edited)

        assertThrows<SenderOnly> { f.messages.editPoll(BOB, chat, poll.id, "Q", listOf(PollOptionEdit(null, "A"), PollOptionEdit(null, "B"))) }
        assertThrows<InvalidPollEdit> { f.messages.editPoll(ANN, chat, poll.id, "Q", listOf(PollOptionEdit(null, "A"))) }
        assertThrows<InvalidPollEdit> { f.messages.editPoll(ANN, chat, poll.id, "Q", listOf(PollOptionEdit(null, "A"), PollOptionEdit(null, "A"))) }
        assertThrows<InvalidPollEdit> { f.messages.editPoll(ANN, chat, poll.id, "Q", listOf(PollOptionEdit("nope", "A"), PollOptionEdit(null, "B"))) }
        f.clock.advance(java.time.Duration.ofMinutes(16))
        assertThrows<EditWindowPassed> { f.messages.editPoll(ANN, chat, poll.id, "Q", listOf(PollOptionEdit(null, "A"), PollOptionEdit(null, "B"))) }
    }
}
