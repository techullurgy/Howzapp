package com.techullurgy.howzapp.core.ui.videoeditor

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

actual fun provideNativeVideoEditorEngine(context: VideoEditorPlatformContext): NativeVideoEditorEngine =
    UnsupportedVideoEditorEngine()

/**
 * Desktop has no video editing: every operation fails with [VideoEditorError.Unsupported], so the
 * trimmer and extractor end in an error state instead of hanging.
 */
internal class UnsupportedVideoEditorEngine : NativeVideoEditorEngine {
    private fun unsupported(): Nothing =
        throw VideoEditorException(VideoEditorError.Unsupported("Video editing is not supported on desktop"))

    override suspend fun durationMs(sourcePath: String): Long = unsupported()

    override fun extractFrames(sourcePath: String, timesMs: List<Long>, frameHeightPx: Int): Flow<VideoFrame> =
        flow { unsupported() }

    override suspend fun trim(
        sourcePath: String,
        startMs: Long,
        endMs: Long,
        outputPath: String,
        onProgress: (Float) -> Unit,
    ): Long = unsupported()
}
