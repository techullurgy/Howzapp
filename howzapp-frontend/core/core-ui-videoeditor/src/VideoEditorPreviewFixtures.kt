package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint

/** Sample [VideoFramesState]s for this module's previews: [loaded] of [count] frames of a 20 s video. */
internal fun previewFramesState(
    loaded: Int,
    status: FramesStatus,
    count: Int = 10,
    durationMs: Long = 20_000L,
): VideoFramesState {
    val frames = frameTimestamps(durationMs, count).take(loaded).mapIndexed { i, timeMs ->
        VideoFrame(timeMs, solidImage(Color.hsv(hue = 200f + i * 12f, saturation = 0.5f, value = 0.4f + i * 0.05f)))
    }
    return VideoFramesState(
        status = status,
        sourcePath = "preview.mp4",
        durationMs = durationMs,
        frameCount = count,
        frames = frames,
        error = if (status == FramesStatus.FAILED) VideoEditorError.FrameExtractionFailed("Decoder error") else null,
    )
}

private fun solidImage(color: Color): ImageBitmap = ImageBitmap(9, 16).also {
    Canvas(it).drawRect(Rect(0f, 0f, 9f, 16f), Paint().apply { this.color = color })
}
