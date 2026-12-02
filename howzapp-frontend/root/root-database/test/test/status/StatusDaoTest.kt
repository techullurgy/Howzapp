package com.techullurgy.howzapp.root.database.test.status

import com.techullurgy.howzapp.feature.status.db.entities.StatusEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusOutboxEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusViewReceiptEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusViewerEntity
import com.techullurgy.howzapp.feature.status.db.models.StatusContentStored
import com.techullurgy.howzapp.feature.status.db.models.StatusMediaStored
import com.techullurgy.howzapp.feature.status.db.models.StatusOutboxStatusStored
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
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class StatusDaoTest {

    private lateinit var db: HowzappRoomDatabase

    private val t0 = Instant.fromEpochMilliseconds(1_000_000_000)

    @BeforeTest
    fun setup() {
        db = howzappDatabase()
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    private fun status(
        id: String,
        userId: String = "alice",
        createdAt: Instant = t0,
        seen: Boolean = false,
    ) = StatusEntity(
        statusId = id,
        userId = userId,
        content = StatusContentStored.TextStored("Hi $id", 0xFF112233),
        createdAt = createdAt,
        expiresAt = createdAt + 24.hours,
        seenByMe = seen
    )

    // --- Statuses ---

    @Test
    fun `when observing statuses then they come oldest first`() = runTest {
        db.statusDao.upsertAll(
            listOf(
                status("late", createdAt = t0 + 2.hours),
                status("early", createdAt = t0),
                status("mid", createdAt = t0 + 1.hours),
            )
        )

        assertEquals(listOf("early", "mid", "late"), db.statusDao.observeAll().first().map { it.statusId })
    }

    @Test
    fun `when content is stored then image and video come back with their media`() = runTest {
        val media = StatusMediaStored("https://cdn/a.jpg", null, "image/jpeg", 10, 640, 480)
        db.statusDao.upsertAll(
            listOf(
                status("img").copy(content = StatusContentStored.ImageStored(media, "Cap")),
                status("vid").copy(content = StatusContentStored.VideoStored(media, 20, null)),
            )
        )

        assertEquals(StatusContentStored.ImageStored(media, "Cap"), db.statusDao.find("img")!!.content)
        assertEquals(StatusContentStored.VideoStored(media, 20, null), db.statusDao.find("vid")!!.content)
    }

    @Test
    fun `when marking a status seen then only that status changes`() = runTest {
        db.statusDao.upsertAll(listOf(status("a"), status("b")))

        db.statusDao.markSeen("a")

        assertTrue(db.statusDao.find("a")!!.seenByMe)
        assertFalse(db.statusDao.find("b")!!.seenByMe)
    }

    @Test
    fun `when asking which statuses exist then only stored ids are returned`() = runTest {
        db.statusDao.upsertAll(listOf(status("a"), status("b")))

        assertEquals(setOf("a", "b"), db.statusDao.findExistingIds(listOf("a", "b", "z")).toSet())
    }

    @Test
    fun `when finding the latest creation time then it is the newest status`() = runTest {
        assertNull(db.statusDao.findLatestCreatedAt())

        db.statusDao.upsertAll(listOf(status("a", createdAt = t0), status("b", createdAt = t0 + 3.hours)))

        assertEquals(t0 + 3.hours, db.statusDao.findLatestCreatedAt())
    }

    @Test
    fun `when observing the earliest expiry then it follows the stored statuses`() = runTest {
        assertNull(db.statusDao.observeEarliestExpiry().first())

        db.statusDao.upsertAll(listOf(status("a", createdAt = t0 + 5.hours), status("b", createdAt = t0 + 1.hours)))

        assertEquals(t0 + 1.hours + 24.hours, db.statusDao.observeEarliestExpiry().first())
    }

    @Test
    fun `when deleting expired statuses then those at or past 24 hours go and viewers go with them`() = runTest {
        db.statusDao.upsertAll(
            listOf(
                status("expired", createdAt = t0),
                status("fresh", createdAt = t0 + 10.hours),
            )
        )
        db.statusViewerDao.upsertAll(
            listOf(
                StatusViewerEntity("expired", "bob", t0 + 1.hours),
                StatusViewerEntity("fresh", "bob", t0 + 11.hours),
            )
        )

        val deleted = db.statusDao.deleteExpired(now = t0 + 24.hours) // exactly the expiry moment

        assertEquals(1, deleted)
        assertEquals(listOf("fresh"), db.statusDao.observeAll().first().map { it.statusId })
        assertTrue(db.statusViewerDao.observeViewers("expired").first().isEmpty())
        assertEquals(1, db.statusViewerDao.observeViewers("fresh").first().size)
    }

    @Test
    fun `when nothing expired then nothing is deleted`() = runTest {
        db.statusDao.upsertAll(listOf(status("a", createdAt = t0)))

        assertEquals(0, db.statusDao.deleteExpired(t0 + 24.hours - 1.hours))
    }

    // --- Viewers ---

    @Test
    fun `when observing viewers then the newest comes first and one person appears once`() = runTest {
        db.statusDao.upsertAll(listOf(status("a")))

        db.statusViewerDao.upsertAll(
            listOf(
                StatusViewerEntity("a", "bob", t0 + 1.hours),
                StatusViewerEntity("a", "cara", t0 + 3.hours),
                StatusViewerEntity("a", "dave", t0 + 2.hours),
            )
        )
        db.statusViewerDao.upsertAll(listOf(StatusViewerEntity("a", "bob", t0 + 4.hours))) // watched again

        val viewers = db.statusViewerDao.observeViewers("a").first()
        assertEquals(listOf("bob", "cara", "dave"), viewers.map { it.viewerId })
        assertEquals(t0 + 4.hours, viewers.first().viewedAt)
    }

    // --- View receipts ---

    @Test
    fun `when queueing a receipt twice then the second is ignored and a sent one stays sent`() = runTest {
        val receipt = StatusViewReceiptEntity("s1", "alice", t0)

        assertTrue(db.statusViewReceiptDao.insertIfAbsent(receipt) != -1L)
        db.statusViewReceiptDao.markSent("s1")
        assertEquals(-1L, db.statusViewReceiptDao.insertIfAbsent(receipt))

        assertTrue(db.statusViewReceiptDao.observeUnsent().first().isEmpty())
    }

    @Test
    fun `when observing unsent receipts then they come oldest first and sent ones are left out`() = runTest {
        db.statusViewReceiptDao.insertIfAbsent(StatusViewReceiptEntity("late", "alice", t0 + 2.hours))
        db.statusViewReceiptDao.insertIfAbsent(StatusViewReceiptEntity("early", "alice", t0))
        db.statusViewReceiptDao.insertIfAbsent(StatusViewReceiptEntity("done", "alice", t0 + 1.hours))
        db.statusViewReceiptDao.markSent("done")

        assertEquals(listOf("early", "late"), db.statusViewReceiptDao.observeUnsent().first().map { it.statusId })
    }

    @Test
    fun `when a status expires then its unsent receipt is kept`() = runTest {
        db.statusDao.upsertAll(listOf(status("s1", createdAt = t0)))
        db.statusViewReceiptDao.insertIfAbsent(StatusViewReceiptEntity("s1", "alice", t0 + 1.hours))

        db.statusDao.deleteExpired(t0 + 25.hours)

        assertEquals(1, db.statusViewReceiptDao.observeUnsent().first().size)
    }

    // --- Outbox ---

    private fun outbox(
        id: String,
        status: StatusOutboxStatusStored = StatusOutboxStatusStored.PENDING,
        createdAt: Instant = t0,
        localMedia: String? = null,
    ) = StatusOutboxEntity(
        id = id,
        content = if (localMedia == null) StatusContentStored.TextStored("Hi", 1)
        else StatusContentStored.ImageStored(StatusMediaStored(localMedia, null, "image/png", 5, null, null), null),
        localMediaIdentifier = localMedia,
        status = status,
        uploadProgress = null,
        createdAt = createdAt,
        updateTime = createdAt
    )

    @Test
    fun `when nothing is being created then the outbox is empty`() = runTest {
        assertEquals(0, db.statusOutboxDao.countIncomplete())
        assertNull(db.statusOutboxDao.observeIncomplete().first())
    }

    @Test
    fun `when an entry is stored then it is the one being created and removing it frees the outbox`() = runTest {
        db.statusOutboxDao.upsert(outbox("o1"))

        assertEquals(1, db.statusOutboxDao.countIncomplete())
        assertEquals("o1", db.statusOutboxDao.observeIncomplete().first()!!.id)

        db.statusOutboxDao.delete("o1")
        assertEquals(0, db.statusOutboxDao.countIncomplete())
    }

    @Test
    fun `when the upload finishes then the content has the public url and nothing is left to upload`() = runTest {
        db.statusOutboxDao.upsert(outbox("o1", localMedia = "content://local"))
        db.statusOutboxDao.updateUploadProgress("o1", 0.6f)
        assertEquals(0.6f, db.statusOutboxDao.find("o1")!!.uploadProgress)

        val uploaded = StatusContentStored.ImageStored(StatusMediaStored("https://cdn/final.png", null, "image/png", 5, null, null), null)
        db.statusOutboxDao.updateUploaded("o1", uploaded, t0 + 1.hours)

        val entry = db.statusOutboxDao.find("o1")!!
        assertEquals(uploaded, entry.content)
        assertNull(entry.localMediaIdentifier)
        assertNull(entry.uploadProgress)
        assertEquals(t0 + 1.hours, entry.updateTime)
    }

    @Test
    fun `when an entry failed then it can be retried or discarded but a pending one cannot`() = runTest {
        db.statusOutboxDao.upsert(outbox("o1"))

        assertEquals(0, db.statusOutboxDao.resetFailedToPending("o1", t0))
        assertEquals(0, db.statusOutboxDao.deleteFailed("o1"))

        db.statusOutboxDao.updateStatus("o1", StatusOutboxStatusStored.FAILED, t0 + 1.hours)
        assertEquals(StatusOutboxStatusStored.FAILED, db.statusOutboxDao.observeIncomplete().first()!!.status)

        assertEquals(1, db.statusOutboxDao.resetFailedToPending("o1", t0 + 2.hours))
        assertEquals(StatusOutboxStatusStored.PENDING, db.statusOutboxDao.find("o1")!!.status)

        db.statusOutboxDao.updateStatus("o1", StatusOutboxStatusStored.FAILED, t0 + 3.hours)
        assertEquals(1, db.statusOutboxDao.deleteFailed("o1"))
        assertNull(db.statusOutboxDao.find("o1"))
    }
}
