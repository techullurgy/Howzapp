package com.techullurgy.howzapp.root.database.test.conversation

import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.db.entities.DirectConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageContentStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionsStored
import com.techullurgy.howzapp.root.database.HowzappRoomDatabase
import com.techullurgy.howzapp.root.database.test.roomShared.howzappDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ConversationSummariesDaoTest {

    private lateinit var db: HowzappRoomDatabase

    @BeforeTest
    fun setup() {
        db = howzappDatabase()
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    private suspend fun direct(id: String, to: String) {
        db.conversationDao.upsertConversation(ConversationEntity(id))
        db.conversationDao.upsertDirectConversation(DirectConversationEntity(id, to))
    }

    private suspend fun group(id: String, title: String) {
        db.conversationDao.upsertConversation(ConversationEntity(id))
        db.conversationDao.upsertGroupConversation(
            GroupConversationEntity(id, title, avatarUrl = null, createdAt = Instant.fromEpochMilliseconds(1))
        )
    }

    private suspend fun message(
        id: String,
        conversation: String,
        seqNo: Long,
        createdAt: Long = seqNo,
        isRead: Boolean? = false,
    ) = db.conversationMessageDao.upsert(
        ConversationMessageEntity(
            id = id,
            conversation = conversation,
            seqNo = seqNo,
            createdAt = Instant.fromEpochMilliseconds(createdAt),
            updatedAt = Instant.fromEpochMilliseconds(createdAt),
            senderId = "peer",
            content = MessageContentStored.TextMessageStored("text $id"),
            status = null,
            reactions = MessageReactionsStored(emptyList()),
            replyTo = null,
            forwarded = false,
            edited = false,
            starred = false,
            deleted = false,
            isRead = isRead
        )
    )

    private suspend fun summaries() = db.conversationDao.observeConversationSummaries().first()

    @Test
    fun noConversationsGivesAnEmptyList() = runTest {
        assertTrue(summaries().isEmpty())
    }

    @Test
    fun summaryCarriesTheNewestMessageAndTheUnreadCount() = runTest {
        direct("c1", to = "alice")
        message("m1", "c1", seqNo = 1, isRead = true)
        message("m2", "c1", seqNo = 2, isRead = false)
        message("m3", "c1", seqNo = 3, isRead = false)

        val summary = summaries().single()

        assertEquals("c1", summary.conversationId)
        assertEquals("m3", summary.lastMessage?.id)
        assertEquals(2, summary.unreadCount)
        assertEquals("alice", summary.conversation.direct?.to)
    }

    @Test
    fun ownMessagesWithoutReadStateAreNotUnread() = runTest {
        direct("c1", to = "alice")
        message("mine", "c1", seqNo = 1, isRead = null)

        assertEquals(0, summaries().single().unreadCount)
    }

    @Test
    fun groupConversationsAreIncluded() = runTest {
        group("g1", "Weekend trip")
        message("m1", "g1", seqNo = 1)

        val summary = summaries().single()

        assertEquals("Weekend trip", summary.conversation.group?.group?.title)
        assertNull(summary.conversation.direct)
    }

    @Test
    fun newestActivityComesFirstAndConversationsWithoutMessagesLast() = runTest {
        direct("empty", to = "nobody")
        direct("old", to = "a")
        direct("new", to = "b")
        message("o1", "old", seqNo = 1, createdAt = 1_000)
        message("n1", "new", seqNo = 1, createdAt = 5_000)

        assertEquals(listOf("new", "old", "empty"), summaries().map { it.conversationId })
        assertNull(summaries().last().lastMessage)
    }

    @Test
    fun theLastMessageIsTheNewestByTimeNotByInsertOrder() = runTest {
        direct("c1", to = "alice")
        message("late", "c1", seqNo = 2, createdAt = 9_000)
        message("early", "c1", seqNo = 1, createdAt = 1_000)

        assertEquals("late", summaries().single().lastMessage?.id)
    }

    @Test
    fun unreadCountsAreKeptPerConversation() = runTest {
        direct("c1", to = "a")
        direct("c2", to = "b")
        message("a1", "c1", seqNo = 1)
        message("a2", "c1", seqNo = 2)
        message("b1", "c2", seqNo = 1, createdAt = 10, isRead = true)

        val byId = summaries().associateBy { it.conversationId }

        assertEquals(2, byId.getValue("c1").unreadCount)
        assertEquals(0, byId.getValue("c2").unreadCount)
        assertNotNull(byId.getValue("c2").lastMessage)
    }

    @Test
    fun readingMessagesLowersTheUnreadCount() = runTest {
        direct("c1", to = "a")
        message("m1", "c1", seqNo = 1)
        message("m2", "c1", seqNo = 2)

        db.conversationMessageDao.markReadUpTo("c1", upToSeqNo = 2)

        assertEquals(0, summaries().single().unreadCount)
    }

    @Test
    fun theFlowEmitsAgainWhenANewMessageArrives() = runTest {
        direct("c1", to = "a")
        message("m1", "c1", seqNo = 1)
        val flow = db.conversationDao.observeConversationSummaries()

        assertEquals("m1", flow.first().single().lastMessage?.id)

        message("m2", "c1", seqNo = 2)

        assertEquals("m2", flow.first().single().lastMessage?.id)
    }
}
