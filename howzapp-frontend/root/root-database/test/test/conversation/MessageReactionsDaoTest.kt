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
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageReactionEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionStored
import kotlin.test.assertEquals

/** The SQL behind double-tap to like: updating a message's reactions and the queue of unsent changes. */
class MessageReactionsDaoTest {

    private lateinit var db: HowzappRoomDatabase

    @BeforeTest
    fun setup() {
        db = howzappDatabase()
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    @Test
    fun updatingReactionsChangesOnlyThatStoredMessage() = runTest {
        db.conversationDao.upsertConversation(ConversationEntity("conv_1"))
        db.conversationMessageDao.upsert(
            ConversationMessageEntity(
                id = "msg_1", conversation = "conv_1", seqNo = 1,
                createdAt = Instant.fromEpochMilliseconds(1), updatedAt = Instant.fromEpochMilliseconds(1),
                senderId = "peer", content = MessageContentStored.TextMessageStored("hi"), status = null,
                reactions = MessageReactionsStored(emptyList()), replyTo = null, forwarded = false,
                edited = false, starred = false, deleted = false, isRead = true
            )
        )
        val liked = MessageReactionsStored(listOf(MessageReactionStored("❤️", "me", Instant.fromEpochMilliseconds(5))))

        assertEquals(1, db.conversationMessageDao.updateReactions("conv_1", "msg_1", liked))
        assertEquals(0, db.conversationMessageDao.updateReactions("conv_1", "missing", liked))
        assertEquals(0, db.conversationMessageDao.updateReactions("other_conv", "msg_1", liked))

        assertEquals(liked, db.conversationMessageDao.findMessage("conv_1", "msg_1")?.reactions)
    }

    @Test
    fun pendingReactionChangesComeOutOldestFirstUntilMarkedDone() = runTest {
        val dao = db.pendingMessageReactionDao
        dao.upsert(PendingMessageReactionEntity("r2", "conv_1", "msg_1", emoji = null, createdAt = 20))
        dao.upsert(PendingMessageReactionEntity("r1", "conv_1", "msg_1", emoji = "❤️", createdAt = 10))

        assertEquals(listOf("r1", "r2"), dao.observeIncomplete().first().map { it.id })

        dao.markDone("r1")

        assertEquals(listOf("r2"), dao.observeIncomplete().first().map { it.id })
    }
}
