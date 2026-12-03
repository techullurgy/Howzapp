@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readValue
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import platform.AVFoundation.AVAssetExportPresetPassthrough
import platform.AVFoundation.AVAssetExportSession
import platform.AVFoundation.AVAssetExportSessionStatusCancelled
import platform.AVFoundation.AVAssetExportSessionStatusCompleted
import platform.AVFoundation.AVAssetImageGenerator
import platform.AVFoundation.AVFileTypeQuickTimeMovie
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.duration
import platform.AVFoundation.timeRange
import platform.AVFoundation.tracksWithMediaType
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGSizeMake
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.CoreMedia.CMTimeRangeMake
import platform.CoreMedia.kCMTimeZero
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToLong

actual fun provideNativeVideoEditorEngine(context: VideoEditorPlatformContext): NativeVideoEditorEngine = IosVideoEditorEngine()

/**
 * AVFoundation implementation:
 * - frames: [AVAssetImageGenerator] at exact times (zero tolerance), scaled to the requested height
 *   and with the track's rotation applied, decoded off the main thread;
 * - trim: [AVAssetExportSession] with the passthrough preset (no re-encoding, so it is fast and
 *   keeps the original quality) limited to the time range, written as a QuickTime movie.
 *
 * ### Main-thread safety
 * Every function is safe to call from the main thread. Everything that blocks — loading the asset's
 * tracks and duration (synchronous `AVAsset` property loads), decoding and encoding frames, setting up
 * the export and file deletes — runs on [Dispatchers.IO]; the export itself runs on AVFoundation's
 * own queue and reports back through its completion handler.
 */
internal class IosVideoEditorEngine : NativeVideoEditorEngine {

    override suspend fun durationMs(sourcePath: String): Long = withContext(Dispatchers.IO) {
        openVideo(sourcePath).durationMs()
    }

    override fun extractFrames(sourcePath: String, timesMs: List<Long>, frameHeightPx: Int): Flow<VideoFrame> = flow {
        val asset = openVideo(sourcePath)
        val generator = AVAssetImageGenerator(asset = asset).apply {
            appliesPreferredTrackTransform = true
            maximumSize = CGSizeMake(frameHeightPx * MAX_ASPECT, frameHeightPx.toDouble())
            requestedTimeToleranceBefore = kCMTimeZero.readValue()
            requestedTimeToleranceAfter = kCMTimeZero.readValue()
        }
        for (timeMs in timesMs) {
            val image = memScoped {
                val error = alloc<ObjCObjectVar<NSError?>>()
                @Suppress("DEPRECATION") // the async replacement adds nothing for sequential frames
                val cgImage = generator.copyCGImageAtTime(seconds(timeMs), actualTime = null, error = error.ptr)
                    ?: throw VideoEditorException(
                        VideoEditorError.FrameExtractionFailed(
                            error.value?.localizedDescription ?: "No frame at $timeMs ms in $sourcePath"
                        )
                    )
                try {
                    val jpeg = UIImageJPEGRepresentation(UIImage.imageWithCGImage(cgImage), JPEG_QUALITY)
                        ?: throw VideoEditorException(VideoEditorError.FrameExtractionFailed("Cannot encode frame at $timeMs ms"))
                    Image.makeFromEncoded(jpeg.toByteArray()).toComposeImageBitmap()
                } finally {
                    CGImageRelease(cgImage)
                }
            }
            emit(VideoFrame(timeMs = timeMs, image = image))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun trim(
        sourcePath: String,
        startMs: Long,
        endMs: Long,
        outputPath: String,
        onProgress: (Float) -> Unit,
    ): Long = withContext(Dispatchers.IO) {
        val asset = openVideo(sourcePath)
        val durationMs = asset.durationMs()
        if (startMs >= durationMs) {
            throw VideoEditorException(VideoEditorError.InvalidRange("Trim starts at $startMs ms, after the end of the video ($durationMs ms)"))
        }
        val end = endMs.coerceAtMost(durationMs)

        val session = AVAssetExportSession.exportSessionWithAsset(asset, AVAssetExportPresetPassthrough)
            ?: throw VideoEditorException(VideoEditorError.TrimFailed("Cannot export $sourcePath"))
        val outputUrl = NSURL.fileURLWithPath(outputPath)
        NSFileManager.defaultManager.removeItemAtURL(outputUrl, error = null)
        session.outputURL = outputUrl
        session.outputFileType = AVFileTypeQuickTimeMovie
        session.timeRange = CMTimeRangeMake(start = seconds(startMs), duration = seconds(end - startMs))

        try {
            coroutineScope {
                val progressJob = launch {
                    while (isActive) {
                        onProgress(session.progress)
                        delay(PROGRESS_POLL_MS)
                    }
                }
                session.export()
                progressJob.cancel()
                onProgress(1f)
            }
        } catch (e: Throwable) {
            NSFileManager.defaultManager.removeItemAtURL(outputUrl, error = null)
            throw e
        }
        end - startMs
    }

    /** Runs the export; cancelling the coroutine cancels it. */
    @Suppress("DEPRECATION") // the async replacement is Swift-only
    private suspend fun AVAssetExportSession.export() = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancelExport() }
        exportAsynchronouslyWithCompletionHandler {
            when (status) {
                AVAssetExportSessionStatusCompleted -> continuation.resume(Unit)
                AVAssetExportSessionStatusCancelled -> continuation.cancel(CancellationException("Export cancelled"))
                else -> continuation.resumeWithException(
                    VideoEditorException(VideoEditorError.TrimFailed(error?.localizedDescription ?: "Export failed"))
                )
            }
        }
    }

    private fun openVideo(sourcePath: String): AVURLAsset {
        val url = if (sourcePath.contains("://")) NSURL.URLWithString(sourcePath) else NSURL.fileURLWithPath(sourcePath)
        val asset = url?.let { AVURLAsset(uRL = it, options = null) }
        if (asset == null || asset.tracksWithMediaType(AVMediaTypeVideo).isEmpty()) {
            throw VideoEditorException(VideoEditorError.SourceUnreadable("No readable video at $sourcePath"))
        }
        return asset
    }

    private fun AVURLAsset.durationMs(): Long {
        val seconds = CMTimeGetSeconds(duration)
        if (seconds.isNaN() || seconds <= 0.0) {
            throw VideoEditorException(VideoEditorError.SourceUnreadable("Unknown duration"))
        }
        return (seconds * 1000).roundToLong()
    }

    private fun seconds(ms: Long) = CMTimeMakeWithSeconds(ms / 1000.0, preferredTimescale = TIMESCALE)

    private companion object {
        const val TIMESCALE = 600
        const val MAX_ASPECT = 4.0 // width cap relative to the height, for very wide videos
        const val JPEG_QUALITY = 0.85
        const val PROGRESS_POLL_MS = 200L
    }
}

private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val bytes = ByteArray(size)
    if (size > 0) bytes.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
    return bytes
}
