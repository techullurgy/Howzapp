package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Engine whose results the test hands out step by step. */
internal class FakeVideoEditorEngine : NativeVideoEditorEngine {
    var durationMs: Long = 10_000L
    var durationError: VideoEditorException? = null

    // ── Frames ───────────────────────────────────────────────────────────────
    var requestedTimes: List<Long>? = null
    var requestedHeight: Int? = null
    /** Each value sent is decoded as the next frame; an exception fails the flow. */
    val frameResults = Channel<Result<Unit>>(Channel.UNLIMITED)

    // ── Trim ─────────────────────────────────────────────────────────────────
    data class TrimCall(val sourcePath: String, val startMs: Long, val endMs: Long, val outputPath: String)
    val trimCalls = mutableListOf<TrimCall>()
    var onProgress: ((Float) -> Unit)? = null
    var trimResult = CompletableDeferred<Long>()
    var trimCancelled = false

    override suspend fun durationMs(sourcePath: String): Long {
        durationError?.let { throw it }
        return durationMs
    }

    override fun extractFrames(sourcePath: String, timesMs: List<Long>, frameHeightPx: Int): Flow<VideoFrame> = flow {
        requestedTimes = timesMs
        requestedHeight = frameHeightPx
        for (time in timesMs) {
            frameResults.receive().getOrThrow()
            emit(VideoFrame(time, StubImageBitmap))
        }
    }

    override suspend fun trim(
        sourcePath: String,
        startMs: Long,
        endMs: Long,
        outputPath: String,
        onProgress: (Float) -> Unit,
    ): Long {
        trimCalls += TrimCall(sourcePath, startMs, endMs, outputPath)
        this.onProgress = onProgress
        try {
            return trimResult.await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            trimCancelled = true
            throw e
        }
    }
}

/** A real [ImageBitmap] needs Skia's native library, which JVM unit tests don't load. */
private object StubImageBitmap : ImageBitmap {
    override val width = 1
    override val height = 1
    override val config = ImageBitmapConfig.Argb8888
    override val hasAlpha = false
    override val colorSpace: ColorSpace = ColorSpaces.Srgb
    override fun prepareToDraw() = Unit
    override fun readPixels(buffer: IntArray, startX: Int, startY: Int, width: Int, height: Int, bufferOffset: Int, stride: Int) = Unit
}
