package com.techullurgy.howzapp.feature.chats.domain.impl.media

import com.techullurgy.howzapp.core.download.MediaStorage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadMode
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadRecord
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadSettingsRepository
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class InMemoryMediaDownloadRepository : MediaDownloadRepository {
    private val records = MutableStateFlow<Map<String, MediaDownloadRecord>>(emptyMap())

    val all: Map<String, MediaDownloadRecord> get() = records.value

    override fun observe(mediaId: String): Flow<MediaDownloadRecord?> = records.map { it[mediaId] }
    override suspend fun find(mediaId: String) = records.value[mediaId]
    override suspend fun findActive() = records.value.values.filter {
        it.state == MediaDownloadState.QUEUED || it.state == MediaDownloadState.DOWNLOADING
    }
    override suspend fun save(record: MediaDownloadRecord) { records.value = records.value + (record.mediaId to record) }
    override suspend fun updateState(mediaId: String, state: MediaDownloadState, progress: Float?, failureReason: String?) {
        val record = records.value[mediaId] ?: return
        save(record.copy(state = state, progress = progress, failureReason = failureReason))
    }
    override suspend fun delete(mediaId: String) { records.value = records.value - mediaId }
}

class FakeMediaDownloadSettings(var mode: MediaDownloadMode = MediaDownloadMode.AUTOMATIC) : MediaDownloadSettingsRepository {
    override fun observeMode(): Flow<MediaDownloadMode> = MutableStateFlow(mode)
    override suspend fun getMode() = mode
    override suspend fun setMode(mode: MediaDownloadMode) { this.mode = mode }
}

class FakeMediaStorage : MediaStorage {
    val files = mutableSetOf<String>()
    override fun resolve(relativePath: String) = "/media/$relativePath"
    override fun exists(relativePath: String) = relativePath in files
    override fun delete(relativePath: String) = files.remove(relativePath)
}

fun testMedia(id: String, mime: String = "image/jpeg", url: String = "https://cdn/$id.jpg") = Media(
    id = MediaId(id),
    url = url,
    thumbnailUrl = null,
    mimeType = mime,
    sizeBytes = 100,
    width = null,
    height = null
)
