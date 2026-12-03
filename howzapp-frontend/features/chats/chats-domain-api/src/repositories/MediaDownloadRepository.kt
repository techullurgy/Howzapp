package com.techullurgy.howzapp.feature.chats.domain.api.repositories

import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadMode
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadRecord
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import kotlinx.coroutines.flow.Flow

interface MediaDownloadRepository {
    /** Null while the media has no download (never started, or cancelled). */
    fun observe(mediaId: String): Flow<MediaDownloadRecord?>

    suspend fun find(mediaId: String): MediaDownloadRecord?

    /** Downloads that were started and have not finished. */
    suspend fun findActive(): List<MediaDownloadRecord>

    suspend fun save(record: MediaDownloadRecord)

    suspend fun updateState(mediaId: String, state: MediaDownloadState, progress: Float?, failureReason: String? = null)

    suspend fun delete(mediaId: String)
}

interface MediaDownloadSettingsRepository {
    /** [MediaDownloadMode.AUTOMATIC] until the user changes it. */
    fun observeMode(): Flow<MediaDownloadMode>

    suspend fun getMode(): MediaDownloadMode

    suspend fun setMode(mode: MediaDownloadMode)
}
