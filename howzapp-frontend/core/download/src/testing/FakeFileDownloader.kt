package com.techullurgy.howzapp.core.download.testing

import com.techullurgy.howzapp.core.download.DownloadRequest
import com.techullurgy.howzapp.core.download.DownloadState
import com.techullurgy.howzapp.core.download.DownloadUpdate
import com.techullurgy.howzapp.core.download.FileDownloader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Scriptable [FileDownloader] for tests of code that depends on downloads: tests drive progress
 * and outcomes with [emit], and inspect [requests] and [cancelled].
 */
class FakeFileDownloader(override val isSupported: Boolean = true) : FileDownloader {
    private val _updates = MutableSharedFlow<DownloadUpdate>(extraBufferCapacity = 64)
    private val active = linkedMapOf<String, DownloadRequest>()

    val requests = mutableListOf<DownloadRequest>()
    val cancelled = mutableListOf<String>()

    /** What [reconcile] reports; tests set it to simulate downloads that finished while the app was away. */
    var reconcileResult: List<DownloadUpdate> = emptyList()

    override val updates: Flow<DownloadUpdate> = _updates.asSharedFlow()

    override fun enqueue(request: DownloadRequest) {
        if (request.id in active) return
        active[request.id] = request
        requests += request
        _updates.tryEmit(DownloadUpdate(request.id, DownloadState.Queued))
    }

    override fun cancel(id: String) {
        if (active.remove(id) != null) {
            cancelled += id
            _updates.tryEmit(DownloadUpdate(id, DownloadState.Cancelled))
        }
    }

    override suspend fun reconcile(): List<DownloadUpdate> = reconcileResult

    fun emit(id: String, state: DownloadState) {
        if (state.isFinished) active.remove(id)
        _updates.tryEmit(DownloadUpdate(id, state))
    }
}
