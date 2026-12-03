@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.data.media

import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadMode
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadRecord
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadSettingsRepository
import com.techullurgy.howzapp.feature.chats.db.dao.MediaDownloadDao
import com.techullurgy.howzapp.feature.chats.db.dao.MediaDownloadSettingsDao
import com.techullurgy.howzapp.feature.chats.db.entities.MediaDownloadSettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton(binds = [MediaDownloadRepository::class])
internal class MediaDownloadRepositoryImpl(
    @Provided private val dao: MediaDownloadDao,
) : MediaDownloadRepository {
    override fun observe(mediaId: String): Flow<MediaDownloadRecord?> =
        dao.observe(mediaId).map { it?.toRecord() }

    override suspend fun find(mediaId: String): MediaDownloadRecord? = dao.find(mediaId)?.toRecord()

    override suspend fun findActive(): List<MediaDownloadRecord> = dao.findActive().map { it.toRecord() }

    override suspend fun save(record: MediaDownloadRecord) = dao.upsert(record.toEntity())

    override suspend fun updateState(mediaId: String, state: MediaDownloadState, progress: Float?, failureReason: String?) =
        dao.updateState(mediaId, state.toStored(), progress, failureReason)

    override suspend fun delete(mediaId: String) = dao.delete(mediaId)
}

@Singleton(binds = [MediaDownloadSettingsRepository::class])
internal class MediaDownloadSettingsRepositoryImpl(
    @Provided private val dao: MediaDownloadSettingsDao,
) : MediaDownloadSettingsRepository {
    override fun observeMode(): Flow<MediaDownloadMode> =
        dao.observe().map { it?.mode?.toMode() ?: DEFAULT_MODE }.distinctUntilChanged()

    override suspend fun getMode(): MediaDownloadMode = dao.find()?.mode?.toMode() ?: DEFAULT_MODE

    override suspend fun setMode(mode: MediaDownloadMode) = dao.upsert(MediaDownloadSettingsEntity(mode = mode.toStored()))

    private companion object {
        val DEFAULT_MODE = MediaDownloadMode.AUTOMATIC
    }
}
