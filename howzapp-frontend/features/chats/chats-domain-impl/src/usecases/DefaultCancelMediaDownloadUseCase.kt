package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.core.download.FileDownloader
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.CancelMediaDownloadUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultCancelMediaDownloadUseCase(
    @Provided private val repository: MediaDownloadRepository,
    @Provided private val downloader: FileDownloader,
) : CancelMediaDownloadUseCase {
    override suspend operator fun invoke(mediaId: String) {
        downloader.cancel(mediaId)
        // The downloader reports the cancellation too; deleting here also covers a failed download
        // (which the downloader no longer knows) and keeps the UI responsive.
        repository.delete(mediaId)
    }
}
