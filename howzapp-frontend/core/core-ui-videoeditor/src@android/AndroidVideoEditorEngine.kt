package com.techullurgy.howzapp.core.ui.videoeditor

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.asImageBitmap
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.inspector.MetadataRetriever
import androidx.media3.inspector.frame.FrameExtractor
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ExecutionException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

actual fun provideNativeVideoEditorEngine(context: VideoEditorPlatformContext): NativeVideoEditorEngine =
    AndroidVideoEditorEngine(context.context)

/**
 * Media3 implementation:
 * - duration: [MetadataRetriever] (media3-inspector);
 * - frames: [FrameExtractor] (media3-inspector-frame) with a [Presentation] effect that scales each
 *   frame down on the GPU before it is read back, so thumbnails stay small;
 * - trim: [Transformer] exporting a [MediaItem] clipped to the range, with trim optimisation on —
 *   where the cut points allow, it re-encodes only the part up to the first key frame and copies
 *   the rest, so trimming is fast and keeps the original quality.
 *
 * ### Main-thread safety
 * Every function is safe to call from the main thread. Transformer and the extractors are driven
 * from it (Transformer needs a Looper thread, and FrameExtractor runs its player on the main looper
 * by design), but they only coordinate there: probing, decoding, GPU scaling, encoding and muxing run
 * on Media3's own threads, and results come back through futures and listeners. The engine's own
 * disk access (creating the output folder, deleting partial files) runs on [Dispatchers.IO].
 */
@OptIn(UnstableApi::class)
internal class AndroidVideoEditorEngine(context: Context) : NativeVideoEditorEngine {

    private val context = context.applicationContext

    override suspend fun durationMs(sourcePath: String): Long = withContext(Dispatchers.Main) {
        val durationUs = try {
            MetadataRetriever.Builder(context, mediaItem(sourcePath)).build().use { it.retrieveDurationUs().await() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw VideoEditorException(VideoEditorError.SourceUnreadable(e.message ?: "Cannot read $sourcePath"), e)
        }
        if (durationUs == C.TIME_UNSET || durationUs <= 0) {
            throw VideoEditorException(VideoEditorError.SourceUnreadable("Unknown duration for $sourcePath"))
        }
        durationUs / 1_000
    }

    override fun extractFrames(sourcePath: String, timesMs: List<Long>, frameHeightPx: Int): Flow<VideoFrame> = flow {
        val extractor = FrameExtractor.Builder(context, mediaItem(sourcePath))
            .setEffects(listOf(Presentation.createForHeight(frameHeightPx)))
            .build()
        try {
            // Queue every request up front so decoding runs ahead; emit strictly in order.
            val requests = timesMs.map { extractor.getFrame(it) }
            try {
                for (request in requests) {
                    val frame = request.await()
                    emit(VideoFrame(timeMs = frame.presentationTimeMs, image = frame.bitmap.asImageBitmap()))
                }
            } finally {
                requests.forEach { it.cancel(false) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: VideoEditorException) {
            throw e
        } catch (e: Exception) {
            throw VideoEditorException(VideoEditorError.FrameExtractionFailed(e.message ?: "Cannot read frames of $sourcePath"), e)
        } finally {
            extractor.close()
        }
    }.flowOn(Dispatchers.Main)

    override suspend fun trim(
        sourcePath: String,
        startMs: Long,
        endMs: Long,
        outputPath: String,
        onProgress: (Float) -> Unit,
    ): Long = withContext(Dispatchers.Main) {
        val clipped = mediaItem(sourcePath).buildUpon()
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
            .build()

        withContext(Dispatchers.IO) { File(outputPath).parentFile?.mkdirs() }

        val finished = CompletableDeferred<ExportResult>()
        val transformer = Transformer.Builder(context)
            .experimentalSetTrimOptimizationEnabled(true)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    finished.complete(exportResult)
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    finished.completeExceptionally(exportException)
                }
            })
            .build()

        try {
            coroutineScope {
                transformer.start(clipped, outputPath)
                val progressJob = launch {
                    val holder = ProgressHolder()
                    while (isActive) {
                        if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(holder.progress / 100f)
                        }
                        delay(PROGRESS_POLL_MS)
                    }
                }
                val result = finished.await()
                progressJob.cancel()
                onProgress(1f)
                result.durationMs.takeIf { it > 0 } ?: (endMs - startMs)
            }
        } catch (e: CancellationException) {
            transformer.cancel()
            deleteQuietly(outputPath)
            throw e
        } catch (e: ExportException) {
            deleteQuietly(outputPath)
            val error = if (e.errorCode in SOURCE_ERROR_CODES) {
                VideoEditorError.SourceUnreadable("${e.errorCodeName}: ${e.message}")
            } else {
                VideoEditorError.TrimFailed("${e.errorCodeName}: ${e.message}")
            }
            throw VideoEditorException(error, e)
        }
    }

    /** Off the main thread, and also when the caller was cancelled. */
    private suspend fun deleteQuietly(path: String) {
        withContext(NonCancellable + Dispatchers.IO) { File(path).delete() }
    }

    private fun mediaItem(sourcePath: String): MediaItem = MediaItem.fromUri(sourcePath.toUri())

    private fun String.toUri(): Uri =
        if (contains("://")) Uri.parse(this) else Uri.fromFile(File(this))

    private companion object {
        const val PROGRESS_POLL_MS = 200L
        val SOURCE_ERROR_CODES = setOf(
            ExportException.ERROR_CODE_IO_FILE_NOT_FOUND,
            ExportException.ERROR_CODE_IO_NO_PERMISSION,
            ExportException.ERROR_CODE_IO_UNSPECIFIED,
        )
    }
}

/** Suspends until the future completes; cancelling the coroutine cancels the future. */
private suspend fun <T> ListenableFuture<T>.await(): T {
    if (isDone) return unwrap { get() }
    return suspendCancellableCoroutine { continuation ->
        addListener(
            {
                if (isCancelled) {
                    continuation.cancel()
                } else {
                    try {
                        continuation.resume(unwrap { get() })
                    } catch (e: Throwable) {
                        continuation.resumeWithException(e)
                    }
                }
            },
            Runnable::run,
        )
        continuation.invokeOnCancellation { cancel(false) }
    }
}

private inline fun <T> unwrap(block: () -> T): T =
    try {
        block()
    } catch (e: ExecutionException) {
        throw e.cause ?: e
    }
