package com.techullurgy.howzapp.root.database.test.media

import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.MediaDownloadEntity
import com.techullurgy.howzapp.feature.chats.db.entities.MediaDownloadSettingsEntity
import com.techullurgy.howzapp.feature.chats.db.models.MediaDownloadModeStored
import com.techullurgy.howzapp.feature.chats.db.models.MediaDownloadStatusStored
import com.techullurgy.howzapp.root.database.HowzappRoomDatabase
import com.techullurgy.howzapp.root.database.test.roomShared.howzappDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MediaDownloadDaoTest {

    private lateinit var db: HowzappRoomDatabase

    @BeforeTest
    fun setup() {
        db = howzappDatabase()
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    private suspend fun download(
        mediaId: String,
        status: MediaDownloadStatusStored,
        conversationId: String = "c1",
    ) {
        db.conversationDao.upsertConversation(ConversationEntity(conversationId))
        db.mediaDownloadDao.upsert(
            MediaDownloadEntity(mediaId, conversationId, status, progress = null, relativePath = "$conversationId/$mediaId.jpg", failureReason = null)
        )
    }

    @Test
    fun updateStateChangesOnlyTheStateColumns() = runTest {
        download("m1", MediaDownloadStatusStored.QUEUED)

        db.mediaDownloadDao.updateState("m1", MediaDownloadStatusStored.DOWNLOADING, 0.25f, null)

        val stored = db.mediaDownloadDao.find("m1")!!
        assertEquals(MediaDownloadStatusStored.DOWNLOADING, stored.status)
        assertEquals(0.25f, stored.progress)
        assertEquals("c1/m1.jpg", stored.relativePath)
    }

    @Test
    fun findActiveReturnsOnlyUnfinishedDownloads() = runTest {
        download("queued", MediaDownloadStatusStored.QUEUED)
        download("running", MediaDownloadStatusStored.DOWNLOADING)
        download("done", MediaDownloadStatusStored.DOWNLOADED)
        download("failed", MediaDownloadStatusStored.FAILED)

        assertEquals(setOf("queued", "running"), db.mediaDownloadDao.findActive().map { it.mediaId }.toSet())
    }

    @Test
    fun observeEmitsNullAfterDelete() = runTest {
        download("m1", MediaDownloadStatusStored.QUEUED)
        assertEquals("m1", db.mediaDownloadDao.observe("m1").first()?.mediaId)

        db.mediaDownloadDao.delete("m1")

        assertNull(db.mediaDownloadDao.observe("m1").first())
    }

    @Test
    fun settingsAreSingleRowAndUpsertable() = runTest {
        assertNull(db.mediaDownloadSettingsDao.find())

        db.mediaDownloadSettingsDao.upsert(MediaDownloadSettingsEntity(mode = MediaDownloadModeStored.MANUAL))
        db.mediaDownloadSettingsDao.upsert(MediaDownloadSettingsEntity(mode = MediaDownloadModeStored.AUTOMATIC))

        assertEquals(MediaDownloadModeStored.AUTOMATIC, db.mediaDownloadSettingsDao.observe().first()?.mode)
    }
}
