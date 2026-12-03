package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DefaultObserveConversationSummariesUseCaseTest {

    private fun summary(id: String, lastAt: Long?, seqNo: Long = 1, unread: Int = 0) = ConversationSummary(
        conversation = Conversation.Direct(id, "peer_$id"),
        lastMessage = lastAt?.let {
            ConversationMessage(
                id = ConversationMessageId("m_$id"),
                conversationId = ConversationId(id),
                seqNo = seqNo,
                senderId = UserId("peer_$id"),
                content = TextMessage("hi"),
                timestamp = Instant.fromEpochMilliseconds(it),
                status = null
            )
        },
        unreadCount = unread
    )

    private fun useCase(vararg emissions: List<ConversationSummary>) = DefaultObserveConversationSummariesUseCase(
        mock<ConversationRepository> { every { observeConversationSummaries() } returns flowOf(*emissions) }
    )

    @Test
    fun `when conversations are observed then the newest activity comes first`() = runTest {
        val result = useCase(listOf(summary("old", 1_000), summary("new", 9_000), summary("mid", 5_000)))().toList().single()

        assertEquals(listOf("new", "mid", "old"), result.map { it.conversationId })
    }

    @Test
    fun `when a conversation has no message then it comes after every conversation with one`() = runTest {
        val result = useCase(listOf(summary("empty", null), summary("old", 1_000)))().toList().single()

        assertEquals(listOf("old", "empty"), result.map { it.conversationId })
    }

    @Test
    fun `when two conversations have the same time then the higher sequence number wins and ids break the tie`() = runTest {
        val result = useCase(
            listOf(summary("b", 5_000, seqNo = 1), summary("a", 5_000, seqNo = 1), summary("c", 5_000, seqNo = 9))
        )().toList().single()

        assertEquals(listOf("c", "a", "b"), result.map { it.conversationId })
    }

    @Test
    fun `when the repository emits again then each emission is sorted and unread counts are kept`() = runTest {
        val result = useCase(
            listOf(summary("a", 1_000, unread = 2)),
            listOf(summary("a", 1_000, unread = 3), summary("b", 2_000, unread = 1))
        )().toList()

        assertEquals(2, result.size)
        assertEquals(listOf("b" to 1, "a" to 3), result[1].map { it.conversationId to it.unreadCount })
    }

    @Test
    fun `when there are no conversations then the list is empty`() = runTest {
        assertEquals(emptyList(), useCase(emptyList())().toList().single())
    }
}
