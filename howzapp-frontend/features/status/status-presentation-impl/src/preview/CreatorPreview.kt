package com.techullurgy.howzapp.feature.status.presentation.impl.preview

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import com.techullurgy.howzapp.core.ui.videoeditor.FramesStatus
import com.techullurgy.howzapp.core.ui.videoeditor.VideoFrame
import com.techullurgy.howzapp.core.ui.videoeditor.VideoFramesState

/** Sample data for the status creator's previews. */
internal object CreatorPreview {
    /** [loaded] of [count] frames of a video of [durationMs], each a solid colour. */
    fun frames(loaded: Int, durationMs: Long, count: Int = 10): VideoFramesState {
        val times = if (durationMs > 0) List(count) { i -> durationMs * (2L * i + 1) / (2L * count) } else emptyList()
        return VideoFramesState(
            status = if (durationMs <= 0) FramesStatus.FAILED else if (loaded >= count) FramesStatus.LOADED else FramesStatus.LOADING,
            sourcePath = "preview.mp4",
            durationMs = durationMs,
            frameCount = count,
            frames = times.take(loaded).mapIndexed { i, t ->
                VideoFrame(t, solid(Color.hsv(hue = 20f + i * 25f, saturation = 0.55f, value = 0.6f)))
            },
        )
    }

    private fun solid(color: Color): ImageBitmap = ImageBitmap(9, 16).also {
        Canvas(it).drawRect(Rect(0f, 0f, 9f, 16f), Paint().apply { this.color = color })
    }
}
