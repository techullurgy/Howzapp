package com.techullurgy.howzapp.root.database.test.outbox

import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageOutboxEntity
import com.techullurgy.howzapp.feature.chats.db.entities.MessageUploadsEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageContentStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageOutboxStatusStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageUploadStatusStored
import com.techullurgy.howzapp.root.database.HowzappRoomDatabase
import com.techullurgy.howzapp.root.database.test.roomShared.howzappDatabase
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class OutboxFailedEntryDaoTest {

    private lateinit var db: HowzappRoomDatabase

    @BeforeTest
    fun setup() {
        db = howzappDatabase()
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    private suspend fun insertEntry(id: String, status: MessageOutboxStatusStored, withUpload: Boolean = false) {
        db.conversationDao.upsertConversation(ConversationEntity("conv_1"))
        db.conversationMessageOutboxDao.upsert(
            ConversationMessageOutboxEntity(
                id = id,
                conversationId = "conv_1",
                batchId = id,
                timestamp = Instant.fromEpochMilliseconds(1_000L),
                payload = MessageContentStored.TextMessageStored(id),
                status = status,
                updateTime = Instant.fromEpochMilliseconds(1_000L)
            )
        )
        if (withUpload) {
            db.messageUploadsDao.upsert(
                MessageUploadsEntity(
                    uploadId = "up_$id",
                    conversationId = "conv_1",
                    batchId = id,
                    identifier = "file:///tmp/$id.jpg",
                    status = MessageUploadStatusStored.Failed
                )
            )
        }
    }

    @Test
    fun `when deleting a failed entry then removes it and its uploads`() = runTest {
        insertEntry("out_1", MessageOutboxStatusStored.FAILED, withUpload = true)

        val deleted = db.conversationMessageOutboxDao.deleteFailedOrCancelled("out_1")

        assertEquals(1, deleted)
        assertNull(db.conversationMessageOutboxDao.findById("out_1"))
        assertTrue(db.messageUploadsDao.findByBatch("out_1").isEmpty())
    }

    @Test
    fun `when deleting a cancelled entry then removes it`() = runTest {
        insertEntry("out_1", MessageOutboxStatusStored.CANCELLED)

        assertEquals(1, db.conversationMessageOutboxDao.deleteFailedOrCancelled("out_1"))
        assertNull(db.conversationMessageOutboxDao.findById("out_1"))
    }

    @Test
    fun `when deleting an entry that is pending ready or completed then leaves it untouched`() = runTest {
        listOf(
            MessageOutboxStatusStored.PENDING,
            MessageOutboxStatusStored.READY,
            MessageOutboxStatusStored.COMPLETED
        ).forEach { status ->
            insertEntry("out_$status", status)

            assertEquals(0, db.conversationMessageOutboxDao.deleteFailedOrCancelled("out_$status"))
            assertNotNull(db.conversationMessageOutboxDao.findById("out_$status"))
        }
    }

    @Test
    fun `when retrying a failed entry then sets it to pending with new updateTime and keeps uploads`() = runTest {
        insertEntry("out_1", MessageOutboxStatusStored.FAILED, withUpload = true)
        val retriedAt = Instant.fromEpochMilliseconds(5_000L)

        val updated = db.conversationMessageOutboxDao.resetFailedOrCancelledToPending("out_1", retriedAt)

        assertEquals(1, updated)
        val entry = assertNotNull(db.conversationMessageOutboxDao.findById("out_1"))
        assertEquals(MessageOutboxStatusStored.PENDING, entry.status)
        assertEquals(retriedAt, entry.updateTime)
        assertEquals(1, db.messageUploadsDao.findByBatch("out_1").size)
    }

    @Test
    fun `when retrying an entry that is not failed or cancelled then leaves it untouched`() = runTest {
        insertEntry("out_1", MessageOutboxStatusStored.READY)

        val updated = db.conversationMessageOutboxDao.resetFailedOrCancelledToPending(
            "out_1",
            Instant.fromEpochMilliseconds(5_000L)
        )

        assertEquals(0, updated)
        assertEquals(MessageOutboxStatusStored.READY, db.conversationMessageOutboxDao.findById("out_1")?.status)
    }

    @Test
    fun `when entry does not exist then delete and retry change nothing`() = runTest {
        assertEquals(0, db.conversationMessageOutboxDao.deleteFailedOrCancelled("missing"))
        assertEquals(
            0,
            db.conversationMessageOutboxDao.resetFailedOrCancelledToPending("missing", Instant.fromEpochMilliseconds(1L))
        )
        assertFalse(db.conversationMessageOutboxDao.findById("missing") != null)
    }
}
