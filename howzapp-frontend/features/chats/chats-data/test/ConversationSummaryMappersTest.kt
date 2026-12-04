package com.techullurgy.howzapp.feature.chats.data

import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationSummary
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationLocalRepository
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationRepositoryImpl
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.db.entities.DirectConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageContentStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionsStored
import com.techullurgy.howzapp.feature.chats.db.relations.ConversationRelation
import com.techullurgy.howzapp.feature.chats.db.relations.ConversationSummaryRelation
import com.techullurgy.howzapp.feature.chats.db.relations.GroupConversationRelation
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import dev.mokkery.every
import dev.mokkery.answering.returns
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class ConversationSummaryMappersTest {

    private val at = Instant.fromEpochMilliseconds(1_700_000_000_000)

    private fun messageEntity(id: String = "m1") = ConversationMessageEntity(
        id = id, conversation = "c1", seqNo = 7, createdAt = at, updatedAt = at, senderId = "alice",
        content = MessageContentStored.TextMessageStored("hello"), status = null,
        reactions = MessageReactionsStored(emptyList()), replyTo = null,
        forwarded = false, edited = false, starred = false, deleted = false, isRead = false
    )

    private fun directRelation(last: ConversationMessageEntity?, unread: Int) = ConversationSummaryRelation(
        conversationId = "c1",
        lastMessageId = last?.id,
        unreadCount = unread,
        conversation = ConversationRelation(ConversationEntity("c1"), DirectConversationEntity("c1", "alice"), null),
        lastMessage = last
    )

    @Test
    fun `when mapping a direct row then conversation message and unread count are carried over`() {
        val summary = directRelation(messageEntity(), unread = 4).toConversationSummary()

        assertEquals(Conversation.Direct("c1", "alice"), summary.conversation)
        assertEquals("m1", summary.lastMessage?.id?.id)
        assertEquals(TextMessage("hello"), summary.lastMessage?.content)
        assertEquals(7L, summary.lastMessage?.seqNo)
        assertEquals(4, summary.unreadCount)
        assertEquals("c1", summary.conversationId)
    }

    @Test
    fun `when a conversation has no message then last message is null`() {
        val summary = directRelation(last = null, unread = 0).toConversationSummary()

        assertNull(summary.lastMessage)
    }

    @Test
    fun `when mapping a group row then the group details are mapped`() {
        val group = GroupConversationEntity("c1", "Weekend trip", "https://cdn/g.png", at)
        val row = ConversationSummaryRelation(
            conversationId = "c1",
            lastMessageId = null,
            unreadCount = 0,
            conversation = ConversationRelation(
                ConversationEntity("c1"), null, GroupConversationRelation(group, participants = emptyList())
            ),
            lastMessage = null
        )

        val conversation = row.toConversationSummary().conversation

        assertIs<Conversation.Group>(conversation)
        assertEquals("Weekend trip", conversation.title)
        assertEquals("https://cdn/g.png", conversation.avatarUrl)
    }

    @Test
    fun `when the repository observes summaries then it forwards the local repository`() = runTest {
        val expected = listOf(ConversationSummary(Conversation.Direct("c1", "alice"), lastMessage = null, unreadCount = 2))
        val local = mock<ConversationLocalRepository> {
            every { observeConversationSummaries() } returns flowOf(expected)
        }
        val repo = ConversationRepositoryImpl(conversationLocalRepository = local, conversationApi = mock(), database = mock(), resolveUsersUseCase = NoUserLookup())

        assertEquals(expected, repo.observeConversationSummaries().first())
    }
}
