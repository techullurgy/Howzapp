package com.techullurgy.howzapp.core.download

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLErrorCancelled
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionDownloadDelegateProtocol
import platform.Foundation.NSURLSessionDownloadTask
import platform.Foundation.NSURLSessionTask
import platform.Foundation.NSURLSessionTaskStateRunning
import platform.Foundation.NSUserDefaults
import platform.Foundation.setValue
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

/**
 * [FileDownloader] over a background `NSURLSession`: transfers continue while the app is
 * suspended, and the system relaunches the app to deliver the results.
 *
 * - Each task's `taskDescription` is `"<our id>\n<relative path>"`, so the platform needs no
 *   id mapping and tasks are recognised again after a relaunch.
 * - A finished download is moved into [MediaStorage]. Outcomes that happen while nobody is
 *   collecting [updates] (typically: app relaunched in the background) are saved and handed out
 *   once by [reconcile]. Collect [updates] before calling [reconcile].
 * - The app must forward `application(_:handleEventsForBackgroundURLSession:completionHandler:)`
 *   to [BackgroundDownloads.handleEvents], or the system is never told that the events were processed.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class UrlSessionFileDownloader private constructor(
    private val storage: MediaStorage,
) : FileDownloader {

    private val _updates = MutableSharedFlow<DownloadUpdate>(extraBufferCapacity = 64)
    private val defaults = NSUserDefaults.standardUserDefaults
    private var backgroundCompletion: (() -> Unit)? = null

    private val delegate = SessionDelegate()
    private val session: NSURLSession = NSURLSession.sessionWithConfiguration(
        configuration = NSURLSessionConfiguration.backgroundSessionConfigurationWithIdentifier(SESSION_ID).apply {
            sessionSendsLaunchEvents = true
        },
        delegate = delegate,
        delegateQueue = null
    )

    override val isSupported: Boolean = true
    override val updates: Flow<DownloadUpdate> = _updates.asSharedFlow()

    override fun enqueue(request: DownloadRequest) {
        val url = NSURL.URLWithString(request.url)
        if (url == null) {
            publish(DownloadUpdate(request.id, DownloadState.Failed(DownloadFailureReason.Unknown, "Invalid url")))
            return
        }
        session.getTasksWithCompletionHandler { _, _, downloads ->
            val alreadyActive = downloads.orEmpty().filterIsInstance<NSURLSessionDownloadTask>()
                .any { it.requestId() == request.id }
            if (alreadyActive) return@getTasksWithCompletionHandler

            val urlRequest = NSMutableURLRequest.requestWithURL(url)
            urlRequest.setAllowsCellularAccess(!request.wifiOnly)
            request.headers.forEach { (name, value) -> urlRequest.setValue(value, forHTTPHeaderField = name) }
            val task = session.downloadTaskWithRequest(urlRequest)
            task.taskDescription = "${request.id}\n${request.relativePath}"
            task.resume()
            publish(DownloadUpdate(request.id, DownloadState.Queued))
        }
    }

    override fun cancel(id: String) {
        session.getTasksWithCompletionHandler { _, _, downloads ->
            // The cancelled outcome is reported by didCompleteWithError.
            downloads.orEmpty().filterIsInstance<NSURLSessionDownloadTask>()
                .filter { it.requestId() == id }
                .forEach { it.cancel() }
        }
    }

    override suspend fun reconcile(): List<DownloadUpdate> {
        val outcomes = takeSavedOutcomes()
        val running = suspendCancellableCoroutine<List<NSURLSessionDownloadTask>> { continuation ->
            session.getTasksWithCompletionHandler { _, _, downloads ->
                continuation.resume(downloads.orEmpty().filterIsInstance<NSURLSessionDownloadTask>())
            }
        }.map { task ->
            DownloadUpdate(
                task.requestId().orEmpty(),
                if (task.state == NSURLSessionTaskStateRunning) {
                    DownloadState.Running(progressOf(task.countOfBytesReceived, task.countOfBytesExpectedToReceive))
                } else {
                    DownloadState.Queued
                }
            )
        }
        val outcomeIds = outcomes.map { it.id }.toSet()
        return outcomes + running.filter { it.id !in outcomeIds }
    }

    /** Called by the app when the system finished delivering background events for this session. */
    internal fun handleBackgroundEvents(completion: () -> Unit) {
        backgroundCompletion = completion
    }

    private fun publish(update: DownloadUpdate) {
        if (update.state.isFinished && _updates.subscriptionCount.value == 0) {
            saveOutcome(update)
        } else {
            _updates.tryEmit(update)
        }
    }

    // -- outcomes that nobody was listening for ------------------------------------------------

    private fun saveOutcome(update: DownloadUpdate) {
        val encoded = when (val state = update.state) {
            is DownloadState.Completed -> "C\n${state.relativePath}"
            is DownloadState.Failed -> "F\n${state.reason.name}\n${state.message.orEmpty()}"
            else -> "X"
        }
        defaults.setObject(encoded, forKey = OUTCOME_PREFIX + update.id)
    }

    private fun takeSavedOutcomes(): List<DownloadUpdate> {
        val keys = defaults.dictionaryRepresentation().keys.filterIsInstance<String>()
            .filter { it.startsWith(OUTCOME_PREFIX) }
        return keys.mapNotNull { key ->
            val parts = defaults.stringForKey(key)?.split('\n', limit = 3)
            defaults.removeObjectForKey(key)
            val state = when (parts?.firstOrNull()) {
                "C" -> DownloadState.Completed(parts.getOrElse(1) { "" })
                "F" -> DownloadState.Failed(
                    reason = parts.getOrNull(1)?.let { name -> DownloadFailureReason.entries.firstOrNull { it.name == name } }
                        ?: DownloadFailureReason.Unknown,
                    message = parts.getOrNull(2)?.ifEmpty { null }
                )
                "X" -> DownloadState.Cancelled
                else -> return@mapNotNull null
            }
            DownloadUpdate(key.removePrefix(OUTCOME_PREFIX), state)
        }
    }

    private fun progressOf(received: Long, expected: Long): Float? =
        if (expected > 0) (received.toFloat() / expected).coerceIn(0f, 1f) else null

    private fun NSURLSessionTask.requestId(): String? = taskDescription?.substringBefore('\n')

    private fun NSURLSessionTask.requestPath(): String? = taskDescription?.substringAfter('\n', "")?.ifEmpty { null }

    private inner class SessionDelegate : NSObject(), NSURLSessionDownloadDelegateProtocol {

        @ObjCSignatureOverride
        override fun URLSession(
            session: NSURLSession,
            downloadTask: NSURLSessionDownloadTask,
            didWriteData: Long,
            totalBytesWritten: Long,
            totalBytesExpectedToWrite: Long,
        ) {
            val id = downloadTask.requestId() ?: return
            publish(DownloadUpdate(id, DownloadState.Running(progressOf(totalBytesWritten, totalBytesExpectedToWrite))))
        }

        @ObjCSignatureOverride
        override fun URLSession(
            session: NSURLSession,
            downloadTask: NSURLSessionDownloadTask,
            didFinishDownloadingToURL: NSURL,
        ) {
            val id = downloadTask.requestId() ?: return
            val relativePath = downloadTask.requestPath() ?: return
            val status = (downloadTask.response as? NSHTTPURLResponse)?.statusCode ?: 200L
            // A 404 still "finishes" a download task, with the error page as its body.
            if (status !in 200L..299L) {
                publish(DownloadUpdate(id, DownloadState.Failed(DownloadFailureReason.Http, "HTTP $status")))
                return
            }
            val state = try {
                val destination = NSURL.fileURLWithPath(storage.resolve(relativePath))
                val manager = NSFileManager.defaultManager
                destination.URLByDeletingLastPathComponent?.path?.let {
                    manager.createDirectoryAtPath(it, withIntermediateDirectories = true, attributes = null, error = null)
                }
                manager.removeItemAtURL(destination, error = null)
                if (manager.moveItemAtURL(didFinishDownloadingToURL, toURL = destination, error = null)) {
                    DownloadState.Completed(relativePath)
                } else {
                    DownloadState.Failed(DownloadFailureReason.Storage, "Could not move the downloaded file")
                }
            } catch (e: Exception) {
                DownloadState.Failed(DownloadFailureReason.Storage, e.message)
            }
            publish(DownloadUpdate(id, state))
        }

        @ObjCSignatureOverride
        override fun URLSession(session: NSURLSession, task: NSURLSessionTask, didCompleteWithError: NSError?) {
            val error = didCompleteWithError ?: return // success was reported when the file arrived
            val id = task.requestId() ?: return
            val state = if (error.domain == NSURLErrorDomain && error.code == NSURLErrorCancelled) {
                DownloadState.Cancelled
            } else {
                DownloadState.Failed(DownloadFailureReason.Network, error.localizedDescription)
            }
            publish(DownloadUpdate(id, state))
        }

        override fun URLSessionDidFinishEventsForBackgroundURLSession(session: NSURLSession) {
            val completion = backgroundCompletion ?: return
            backgroundCompletion = null
            dispatch_async(dispatch_get_main_queue()) { completion() }
        }
    }

    companion object {
        private const val SESSION_ID = "com.techullurgy.howzapp.downloads"
        private const val OUTCOME_PREFIX = "howzapp.download.outcome."

        private var instance: UrlSessionFileDownloader? = null

        /** One instance per process: a background session identifier must not be created twice. */
        fun shared(storage: MediaStorage): UrlSessionFileDownloader =
            instance ?: UrlSessionFileDownloader(storage).also { instance = it }
    }
}

/**
 * Entry point for the iOS app delegate. Forward
 * `application(_:handleEventsForBackgroundURLSession:completionHandler:)` here: it re-creates the
 * background session (so its pending events are delivered) and calls [completion] once they were.
 */
object BackgroundDownloads {
    fun handleEvents(identifier: String, completion: () -> Unit) {
        val downloader = createFileDownloader(createMediaStorage()) as? UrlSessionFileDownloader ?: return completion()
        downloader.handleBackgroundEvents(completion)
    }
}
