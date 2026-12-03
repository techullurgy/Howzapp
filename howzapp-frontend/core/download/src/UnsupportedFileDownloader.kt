package com.techullurgy.howzapp.core.download

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** For platforms without a download facility: every request fails with [DownloadFailureReason.Unsupported]. */
class UnsupportedFileDownloader : FileDownloader {
    private val _updates = MutableSharedFlow<DownloadUpdate>(extraBufferCapacity = 16)

    override val isSupported: Boolean = false
    override val updates: Flow<DownloadUpdate> = _updates.asSharedFlow()

    override fun enqueue(request: DownloadRequest) {
        _updates.tryEmit(DownloadUpdate(request.id, DownloadState.Failed(DownloadFailureReason.Unsupported)))
    }

    override fun cancel(id: String) = Unit

    override suspend fun reconcile(): List<DownloadUpdate> = emptyList()
}
