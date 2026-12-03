package com.techullurgy.howzapp.core.ui.videoeditor

import kotlinx.coroutines.flow.Flow

/**
 * Platform video operations behind [DefaultVideoTrimmer] and [DefaultVideoFrameExtractor].
 *
 * Unlike the camera and recorder engines this one is not event based: every operation is a single
 * request with a result, so it is a suspend function (or a [Flow]) and cancelling the caller's
 * coroutine cancels the native work. Failures are thrown as [VideoEditorException].
 */
interface NativeVideoEditorEngine {
    /** Length of the video in milliseconds. */
    suspend fun durationMs(sourcePath: String): Long

    /**
     * Decodes one frame per entry of [timesMs] (ascending), scaled to [frameHeightPx] high, and
     * emits them in that order as each one is ready.
     */
    fun extractFrames(sourcePath: String, timesMs: List<Long>, frameHeightPx: Int): Flow<VideoFrame>

    /**
     * Writes [startMs]..[endMs] of [sourcePath] to [outputPath] and returns the length of the result
     * in milliseconds. [onProgress] gets 0..1 where the platform reports progress. On failure or
     * cancellation the partial [outputPath] is deleted.
     */
    suspend fun trim(
        sourcePath: String,
        startMs: Long,
        endMs: Long,
        outputPath: String,
        onProgress: (Float) -> Unit,
    ): Long
}

expect fun provideNativeVideoEditorEngine(context: VideoEditorPlatformContext): NativeVideoEditorEngine
