package com.techullurgy.howzapp.root.database.test.outbox

import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageOutboxEntity
import com.techullurgy.howzapp.feature.chats.db.entities.MessageUploadsEntity
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageAcksEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageAcksStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageContentStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageOutboxStatusStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionsStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageUploadStatusStored
import com.techullurgy.howzapp.root.database.HowzappRoomDatabase
import com.techullurgy.howzapp.root.database.test.roomShared.howzappDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ChatDataLayerDaoTest {

    private lateinit var db: HowzappRoomDatabase

    @BeforeTest
    fun setup() {
        db = howzappDatabase()
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    private suspend fun conversation(id: String = "conv_1") =
        db.conversationDao.upsertConversation(ConversationEntity(id))

    private suspend fun outbox(
        id: String,
        status: MessageOutboxStatusStored,
        timestampMs: Long,
        conversationId: String = "conv_1",
    ) = db.conversationMessageOutboxDao.upsert(
        ConversationMessageOutboxEntity(
            id = id,
            conversationId = conversationId,
            batchId = "batch_$id",
            timestamp = Instant.fromEpochMilliseconds(timestampMs),
            payload = MessageContentStored.TextMessageStored(id),
            status = status,
            updateTime = Instant.fromEpochMilliseconds(timestampMs)
        )
    )

    private suspend fun message(seqNo: Long, createdAtMs: Long, isRead: Boolean? = true) =
        db.conversationMessageDao.upsert(
            ConversationMessageEntity(
                id = "msg_$seqNo",
                conversation = "conv_1",
                seqNo = seqNo,
                createdAt = Instant.fromEpochMilliseconds(createdAtMs),
                updatedAt = Instant.fromEpochMilliseconds(createdAtMs),
                senderId = "user_1",
                content = MessageContentStored.TextMessageStored("Msg $seqNo"),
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

    // --- Messages ---

    @Test
    fun `when ordering messages then uses real time order not ISO text order`() = runTest {
        conversation()
        // As text, "...:01Z" sorts after "...:01.500Z"; as epoch millis 1000 < 1500.
        message(seqNo = 1, createdAtMs = 1_000)
        message(seqNo = 2, createdAtMs = 1_500)

        assertEquals(0, db.conversationMessageDao.getMessageOffset("conv_1", "msg_2"))
        assertEquals(1, db.conversationMessageDao.getMessageOffset("conv_1", "msg_1"))
    }

    @Test
    fun `when querying seqNos and special messages then returns oldest latest and first unread`() = runTest {
        conversation()
        message(seqNo = 3, createdAtMs = 3_000, isRead = true)
        message(seqNo = 4, createdAtMs = 4_000, isRead = false)
        message(seqNo = 5, createdAtMs = 5_000, isRead = false)

        assertEquals(3L, db.conversationMessageDao.getOldestSeqNo("conv_1"))
        assertEquals(5L, db.conversationMessageDao.getLatestSeqNo("conv_1"))
        assertEquals("msg_5", db.conversationMessageDao.findLatestMessage("conv_1")?.id)
        assertEquals("msg_4", db.conversationMessageDao.findFirstUnreadMessage("conv_1")?.id)
        assertNull(db.conversationMessageDao.getLatestSeqNo("other"))
    }

    // --- Outbox ---

    @Test
    fun `when observing incomplete outbox then includes failed and cancelled excludes completed oldest first`() = runTest {
        conversation()
        outbox("o3", MessageOutboxStatusStored.READY, timestampMs = 3_000)
        outbox("o1", MessageOutboxStatusStored.FAILED, timestampMs = 1_000)
        outbox("o2", MessageOutboxStatusStored.CANCELLED, timestampMs = 2_000)
        outbox("o0", MessageOutboxStatusStored.COMPLETED, timestampMs = 500)

        val ids = db.conversationMessageOutboxDao.observeIncomplete().first().map { it.id }

        assertEquals(listOf("o1", "o2", "o3"), ids)
    }

    @Test
    fun `when completing or updating by batch then status changes on the right entry`() = runTest {
        conversation()
        outbox("o1", MessageOutboxStatusStored.PENDING, timestampMs = 1_000)
        outbox("o2", MessageOutboxStatusStored.PENDING, timestampMs = 2_000)

        db.conversationMessageOutboxDao.markCompleted("o1", Instant.fromEpochMilliseconds(9_000))
        db.conversationMessageOutboxDao.updateStatusByBatchId(
            "batch_o2", MessageOutboxStatusStored.FAILED, Instant.fromEpochMilliseconds(9_000)
        )

        assertEquals(MessageOutboxStatusStored.COMPLETED, db.conversationMessageOutboxDao.findById("o1")?.status)
        val o2 = db.conversationMessageOutboxDao.findByBatchId("batch_o2")
        assertEquals(MessageOutboxStatusStored.FAILED, o2?.status)
        assertEquals(Instant.fromEpochMilliseconds(9_000), o2?.updateTime)
    }

    @Test
    fun `when a batch is cancelled or deleted then cancellation is observed`() = runTest {
        conversation()
        outbox("o1", MessageOutboxStatusStored.PENDING, timestampMs = 1_000)
        val dao = db.conversationMessageOutboxDao

        assertFalse(dao.observeIsBatchCancelledOrDeleted("batch_o1").first())

        dao.updateStatusByBatchId("batch_o1", MessageOutboxStatusStored.CANCELLED, Instant.fromEpochMilliseconds(2_000))
        assertTrue(dao.observeIsBatchCancelledOrDeleted("batch_o1").first())

        dao.deleteFailedOrCancelled("o1")
        assertTrue(dao.observeIsBatchCancelledOrDeleted("batch_o1").first())
    }

    // --- Uploads ---

    @Test
    fun `when an upload progresses then its nullable status is stored and read back`() = runTest {
        conversation()
        outbox("o1", MessageOutboxStatusStored.PENDING, timestampMs = 1_000)
        db.messageUploadsDao.upsert(
            MessageUploadsEntity(
                uploadId = "up_1",
                conversationId = "conv_1",
                batchId = "batch_o1",
                identifier = "content://media/1",
                status = null
            )
        )

        assertNull(db.messageUploadsDao.find("batch_o1", "up_1")?.status)

        db.messageUploadsDao.updateStatus("up_1", MessageUploadStatusStored.Success("https://cdn/1.jpg"))

        val upload = db.messageUploadsDao.find("batch_o1", "up_1")
        assertEquals(MessageUploadStatusStored.Success("https://cdn/1.jpg"), upload?.status)
        assertEquals("content://media/1", upload?.identifier)
    }

    // --- Acks ---

    @Test
    fun `when acks are queued and sent then only unsent ones are observed and duplicates are detected`() = runTest {
        val dao = db.pendingMessageAcksDao
        dao.upsert(PendingMessageAcksEntity("a1", "conv_1", "msg_1", MessageAcksStored.DeliveryReceipt))
        dao.upsert(PendingMessageAcksEntity("a2", "conv_1", "msg_1", MessageAcksStored.ReadReceipt))

        dao.markDone("a1")

        assertEquals(listOf("a2"), dao.observeIncomplete().first().map { it.id })
        // A sent ack still counts as queued, so it is not queued again.
        assertTrue(dao.exists("conv_1", "msg_1", MessageAcksStored.DeliveryReceipt))
        assertFalse(dao.exists("conv_1", "msg_2", MessageAcksStored.DeliveryReceipt))
    }

    @Test
    fun `when marking read up to a seqNo then only unread messages up to it change`() = runTest {
        conversation()
        message(seqNo = 1, createdAtMs = 1_000, isRead = false)
        message(seqNo = 2, createdAtMs = 2_000, isRead = false)
        message(seqNo = 3, createdAtMs = 3_000, isRead = false)
        message(seqNo = 4, createdAtMs = 4_000, isRead = null) // own message

        val unread = db.conversationMessageDao.findUnreadUpTo("conv_1", upToSeqNo = 3)
        val updated = db.conversationMessageDao.markReadUpTo("conv_1", upToSeqNo = 2)

        assertEquals(listOf(1L, 2L, 3L), unread.map { it.seqNo })
        assertEquals(2, updated)
        assertEquals("msg_3", db.conversationMessageDao.findFirstUnreadMessage("conv_1")?.id)
        assertNull(db.conversationMessageDao.findMessage("conv_1", "msg_4")?.isRead)
    }

    @Test
    fun `when looking up a direct conversation then returns it with its peer`() = runTest {
        conversation()
        db.conversationDao.upsertDirectConversation(
            com.techullurgy.howzapp.feature.chats.db.entities.DirectConversationEntity("conv_1", to = "peer_1")
        )

        assertEquals("peer_1", db.conversationDao.findConversation("conv_1")?.direct?.to)
        assertNull(db.conversationDao.findConversation("missing"))
    }

    @Test
    fun `when an outbox entry replies to a message then the reply target is stored`() = runTest {
        conversation()
        db.conversationMessageOutboxDao.upsert(
            ConversationMessageOutboxEntity(
                id = "o1",
                conversationId = "conv_1",
                batchId = "batch_o1",
                timestamp = Instant.fromEpochMilliseconds(1_000),
                payload = MessageContentStored.TextMessageStored("hi"),
                status = MessageOutboxStatusStored.PENDING,
                replyTo = "msg_7"
            )
        )

        assertEquals("msg_7", db.conversationMessageOutboxDao.findById("o1")?.replyTo)
    }
}
