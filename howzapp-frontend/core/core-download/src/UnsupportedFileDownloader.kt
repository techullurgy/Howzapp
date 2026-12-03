package com.techullurgy.howzapp.core.download

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** For platforms without a download facility: every request fails with [DownloadFailureReason.Unsupported]. */
class UnsupportedFileDownloader : FileDownloader {

    override val isSupported: Boolean = false
    override val updates: Flow<DownloadUpdate>
        field = MutableSharedFlow<DownloadUpdate>(extraBufferCapacity = 16)

    override fun enqueue(request: DownloadRequest) {
        updates.tryEmit(DownloadUpdate(request.id, DownloadState.Failed(DownloadFailureReason.Unsupported)))
    }

    override fun cancel(id: String) = Unit

    override suspend fun reconcile(): List<DownloadUpdate> = emptyList()
}
