package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReactionEmojis
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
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
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class DefaultToggleMessageReactionUseCaseTest {

    private val now = Instant.fromEpochMilliseconds(1_700_000_000_000L)
    private val me = UserId("me")
    private val alice = UserId("alice")
    private val like = MessageReactionEmojis.LIKE

    private val owner = object : ObtainOwnerUserUseCase {
        override suspend fun invoke() = User(me, null, UserExistType.OWNER, "Me", "Me", UserOnlineStatus.None)
    }
    private val noOwner = object : ObtainOwnerUserUseCase {
        override suspend fun invoke(): User? = null
    }

    private fun message(reactions: List<MessageReaction> = emptyList(), deleted: Boolean = false) = ConversationMessage(
        id = ConversationMessageId("msg_1"),
        conversationId = ConversationId("conv_1"),
        seqNo = 1,
        senderId = alice,
        content = TextMessage("Hi"),
        timestamp = now,
        status = null,
        reactions = reactions,
        deleted = deleted
    )

    private class Recorder {
        val reactions = mutableListOf<List<MessageReaction>>()
        val queued = mutableListOf<PendingMessageReaction>()
    }

    private fun useCase(message: ConversationMessage?, recorder: Recorder, ownerUseCase: ObtainOwnerUserUseCase = owner) =
        DefaultToggleMessageReactionUseCase(
            conversationRepository = mock<ConversationRepository> {
                everySuspend { findMessageInConversation(any(), any()) } returns message
                everySuspend { updateMessageReactions(any(), any(), any()) } calls {
                    @Suppress("UNCHECKED_CAST")
                    recorder.reactions += it.args[2] as List<MessageReaction>
                    true
                }
                everySuspend { savePendingMessageReaction(any()) } calls { recorder.queued += it.args[0] as PendingMessageReaction }
            },
            obtainOwnerUserUseCase = ownerUseCase,
            clock = object : Clock { override fun now() = this@DefaultToggleMessageReactionUseCaseTest.now },
            newId = { "r_${recorder.queued.size + 1}" }
        )

    @Test
    fun `when a message has no reaction of mine then liking adds it locally and queues it`() = runTest {
        val recorder = Recorder()
        val others = MessageReaction("👍", alice, now)

        val result = useCase(message(listOf(others)), recorder)("conv_1", "msg_1", like)

        assertEquals(like, result)
        assertEquals(listOf(others, MessageReaction(like, me, now)), recorder.reactions.single())
        assertEquals(PendingMessageReaction("r_1", "conv_1", "msg_1", like, now), recorder.queued.single())
    }

    @Test
    fun `when I already liked the message then liking again removes only my reaction`() = runTest {
        val recorder = Recorder()
        val others = MessageReaction(like, alice, now)

        val result = useCase(message(listOf(others, MessageReaction(like, me, now))), recorder)("conv_1", "msg_1", like)

        assertNull(result)
        assertEquals(listOf(others), recorder.reactions.single())
        assertNull(recorder.queued.single().emoji)
    }

    @Test
    fun `when I reacted with another emoji then liking replaces it`() = runTest {
        val recorder = Recorder()

        val result = useCase(message(listOf(MessageReaction("😂", me, now))), recorder)("conv_1", "msg_1", like)

        assertEquals(like, result)
        assertEquals(listOf(MessageReaction(like, me, now)), recorder.reactions.single())
    }

    @Test
    fun `when the message is deleted or unknown or the signed-in user is not stored then nothing changes`() = runTest {
        val recorder = Recorder()

        assertNull(useCase(message(deleted = true), recorder)("conv_1", "msg_1", like))
        assertNull(useCase(null, recorder)("conv_1", "msg_1", like))
        assertNull(useCase(message(), recorder, noOwner)("conv_1", "msg_1", like))

        assertTrue(recorder.reactions.isEmpty())
        assertTrue(recorder.queued.isEmpty())
    }
}
