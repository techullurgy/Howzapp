package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.core.download.FileDownloader
import com.techullurgy.howzapp.core.download.MediaStorage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveMediaDownloadUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveMediaDownloadUseCase(
    @Provided private val repository: MediaDownloadRepository,
    @Provided private val downloader: FileDownloader,
    @Provided private val storage: MediaStorage,
) : ObserveMediaDownloadUseCase {
    override operator fun invoke(mediaId: String): Flow<MediaDownloadStatus> =
        repository.observe(mediaId).map { record ->
            val absent = if (downloader.isSupported) MediaDownloadStatus.NotDownloaded else MediaDownloadStatus.Unsupported
            when (record?.state) {
                null -> absent
                MediaDownloadState.QUEUED -> MediaDownloadStatus.Queued
                MediaDownloadState.DOWNLOADING -> MediaDownloadStatus.Downloading(record.progress)
                MediaDownloadState.FAILED -> MediaDownloadStatus.Failed(record.failureReason)
                // The file can be deleted behind our back (storage cleaners, reinstall restore).
                MediaDownloadState.DOWNLOADED ->
                    if (storage.exists(record.relativePath)) {
                        MediaDownloadStatus.Downloaded(storage.resolve(record.relativePath))
                    } else {
                        absent
                    }
            }
        }
}
