package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionException
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageActionKind
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollOptionEdit
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MessageActionsRepository
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class MessageActionUseCasesTest {

    private val m1 = MessageRef("c1", "m1", 1)
    private val m2 = MessageRef("c1", "m2", 2)
    private val m3 = MessageRef("c1", "m3", 3)
    private val now = Instant.fromEpochMilliseconds(5_000)
    private val clock = object : Clock { override fun now() = now }

    /** Fails the calls for [failing] message ids with [error]. */
    private class FakeActions(private val failing: Set<String> = emptySet(), private val error: MessageActionError = MessageActionError.NotAllowed) :
        MessageActionsRepository {
        val calls = mutableListOf<String>()
        private fun answer(call: String, message: MessageRef): Result<Unit> {
            calls += "$call ${message.messageId}"
            return if (message.messageId in failing) Result.failure(MessageActionException(error)) else Result.success(Unit)
        }
        override suspend fun edit(message: MessageRef, text: String) = answer("edit[$text]", message)
        override suspend fun deleteForEveryone(message: MessageRef) = answer("delete", message)
        override suspend fun star(message: MessageRef, starred: Boolean) = answer(if (starred) "star" else "unstar", message)
        override suspend fun votePoll(message: MessageRef, optionIds: List<String>) = answer("vote${optionIds}", message)
        override suspend fun deleteForMe(message: MessageRef) = answer("hide", message)
        override suspend fun closePoll(message: MessageRef) = answer("close", message)
        override suspend fun editPoll(message: MessageRef, question: String, options: List<PollOptionEdit>) =
            answer("editPoll[$question: ${options.joinToString { "${it.id}=${it.title}" }}]", message)
    }

    private val queued = mutableListOf<PendingMessageAction>()
    private val local = mutableListOf<String>()
    private val savedMessages = mutableListOf<ConversationMessage>()

    private fun repository(stored: ConversationMessage? = null) = mock<ConversationRepository> {
        everySuspend { savePendingMessageAction(any()) } calls { queued += it.args[0] as PendingMessageAction }
        everySuspend { setMessageStarred(any(), any(), any()) } calls { local += "starred ${it.args[1]}=${it.args[2]}" }
        @Suppress("UNCHECKED_CAST")
        everySuspend { removeMessagesLocally(any(), any()) } calls { local += "removed ${(it.args[1] as List<String>)}" }
        @Suppress("UNCHECKED_CAST")
        everySuspend { saveMessages(any()) } calls { savedMessages += it.args[0] as List<ConversationMessage> }
        everySuspend { findMessageInConversation(any(), any()) } returns stored
    }

    private val owner = object : ObtainOwnerUserUseCase {
        override suspend fun invoke() = User(UserId("me"), null, UserExistType.OWNER, "+1", "Me", UserOnlineStatus.None)
    }

    private fun poll(closed: Boolean = false, multiple: Boolean = false) = ConversationMessage(
        id = ConversationMessageId("m1"), conversationId = ConversationId("c1"), seqNo = 1, senderId = UserId("bob"),
        content = PollMessage("Q", listOf(PollOption("a", "A", listOf(UserId("me"))), PollOption("b", "B", emptyList())), multiple, closed),
        timestamp = now, status = null,
    )

    @Test
    fun `an edit is trimmed and a blank one is refused without a call`() = runTest {
        val actions = FakeActions()
        val edit = DefaultEditMessageUseCase(actions)

        assertEquals(MessageActionResult.Done, edit(m1, "  fixed  "))
        assertEquals(MessageActionResult.Failed(MessageActionError.Rejected), edit(m1, "   "))
        assertEquals(listOf("edit[fixed] m1"), actions.calls)
    }

    @Test
    fun `deleting for everyone goes one by one and stops at the first failure`() = runTest {
        val actions = FakeActions(failing = setOf("m2"), error = MessageActionError.NoConnection)

        assertEquals(MessageActionResult.Failed(MessageActionError.NoConnection), DefaultDeleteMessagesUseCase(actions)(listOf(m1, m2, m3)))
        assertEquals(listOf("delete m1", "delete m2"), actions.calls)
    }

    @Test
    fun `stars show at once and are queued, a newer one replaces the older`() = runTest {
        val repo = repository()

        DefaultStarMessagesUseCase(repo, clock)(listOf(m3, m1, m3), starred = true)
        DefaultStarMessagesUseCase(repo, clock)(listOf(m1), starred = false)

        assertEquals(listOf("starred m3=true", "starred m1=true", "starred m1=false"), local)
        assertEquals(
            listOf(PendingMessageActionKind.Star, PendingMessageActionKind.Star, PendingMessageActionKind.Unstar),
            queued.map { it.kind }
        )
        assertEquals(queued[1].key, queued[2].key, "star and unstar of one message share a key")
    }

    @Test
    fun `a vote shows at once with your choice and is queued, a closed poll refuses`() = runTest {
        val repo = repository(poll())

        assertEquals(MessageActionResult.Done, DefaultVotePollUseCase(repo, owner, clock)(m1, listOf("b", "b")))
        val voted = savedMessages.single().content as PollMessage
        assertEquals(listOf(emptyList(), listOf(UserId("me"))), voted.options.map { it.voters })
        assertEquals(PendingMessageAction(m1, PendingMessageActionKind.Vote, listOf("b"), now), queued.single())

        assertEquals(MessageActionResult.Failed(MessageActionError.Rejected), DefaultVotePollUseCase(repo, owner, clock)(m1, listOf("a", "b")))
        val closed = repository(poll(closed = true))
        assertEquals(MessageActionResult.Failed(MessageActionError.NotAllowed), DefaultVotePollUseCase(closed, owner, clock)(m1, listOf("a")))
    }

    @Test
    fun `delete for me removes the messages here and queues them`() = runTest {
        val repo = repository()

        DefaultDeleteMessagesForMeUseCase(repo, clock)(listOf(m1, m2, m1))

        assertEquals(listOf("removed [m1, m2]"), local)
        assertEquals(listOf("m1|hide", "m2|hide"), queued.map { it.key })
    }

    @Test
    fun `closing and editing polls go to the server, an edit is trimmed and checked first`() = runTest {
        val actions = FakeActions()

        assertEquals(MessageActionResult.Done, DefaultClosePollUseCase(actions)(m1))
        assertEquals(
            MessageActionResult.Done,
            DefaultEditPollUseCase(actions)(m1, " Lunch? ", listOf(PollOptionEdit("a", " Pizza "), PollOptionEdit(null, "Tacos"), PollOptionEdit(null, " ")))
        )
        assertEquals(
            MessageActionResult.Failed(MessageActionError.Rejected),
            DefaultEditPollUseCase(actions)(m1, "Q", listOf(PollOptionEdit(null, "A"), PollOptionEdit(null, "A")))
        )
        assertEquals(listOf("close m1", "editPoll[Lunch?: a=Pizza, null=Tacos] m1"), actions.calls)
    }
}
