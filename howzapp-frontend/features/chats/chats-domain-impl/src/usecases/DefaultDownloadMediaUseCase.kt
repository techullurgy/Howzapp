package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.core.download.DownloadRequest
import com.techullurgy.howzapp.core.download.FileDownloader
import com.techullurgy.howzapp.core.download.MediaStorage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadRecord
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DownloadMediaUseCase
import com.techullurgy.howzapp.feature.chats.domain.impl.media.MediaFiles
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultDownloadMediaUseCase(
    @Provided private val repository: MediaDownloadRepository,
    @Provided private val downloader: FileDownloader,
    @Provided private val storage: MediaStorage,
) : DownloadMediaUseCase {
    override suspend operator fun invoke(conversationId: String, media: Media): Boolean {
        if (!downloader.isSupported) return false
        if (!media.url.startsWith("http://") && !media.url.startsWith("https://")) return false

        val existing = repository.find(media.id.id)
        when (existing?.state) {
            MediaDownloadState.QUEUED, MediaDownloadState.DOWNLOADING -> return true
            MediaDownloadState.DOWNLOADED -> if (storage.exists(existing.relativePath)) return true
            MediaDownloadState.FAILED, null -> Unit
        }

        val relativePath = MediaFiles.relativePath(conversationId, media)
        repository.save(
            MediaDownloadRecord(
                mediaId = media.id.id,
                conversationId = conversationId,
                state = MediaDownloadState.QUEUED,
                progress = null,
                relativePath = relativePath
            )
        )
        downloader.enqueue(DownloadRequest(id = media.id.id, url = media.url, relativePath = relativePath))
        return true
    }
}
