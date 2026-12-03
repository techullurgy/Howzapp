package com.techullurgy.howzapp.feature.status.presentation.impl.creator

import androidx.compose.runtime.Immutable
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart

/** The three ways to make a status, switched with the tabs at the bottom of the capture step. */
internal enum class CaptureMode { TEXT, CAMERA, AUDIO }

internal fun StatusCreatorStart.toCaptureMode() = when (this) {
    StatusCreatorStart.CAMERA -> CaptureMode.CAMERA
    StatusCreatorStart.TEXT -> CaptureMode.TEXT
    StatusCreatorStart.AUDIO -> CaptureMode.AUDIO
}

/** Where the user is in the creator: capturing, or checking what was captured before posting it. */
@Immutable
internal sealed interface CreatorStep {
    data class Capture(val mode: CaptureMode) : CreatorStep

    /** [identifier]: a file path or URI (camera photo, or picked from the gallery). */
    data class ReviewImage(val identifier: String) : CreatorStep

    /**
     * [knownDurationMs] is set for a camera recording; for a gallery video the length is read
     * while the frames load.
     */
    data class ReviewVideo(val identifier: String, val knownDurationMs: Long?) : CreatorStep

    data class ReviewAudio(val filePath: String, val durationMs: Long) : CreatorStep
}

@Immutable
internal data class StatusCreatorUiState(
    val step: CreatorStep = CreatorStep.Capture(CaptureMode.CAMERA),
    /** ARGB background of a text status. */
    val textBackground: Long = StatusTextBackgrounds.first(),
    val canPostText: Boolean = false,
    val isPosting: Boolean = false,
    /** A one-off message (failure, "still posting"); cleared by the screen once shown. */
    val message: String? = null,
)

/** Background colours a text status cycles through (ARGB). */
internal val StatusTextBackgrounds: List<Long> = listOf(
    0xFF00796B, // teal
    0xFF5E35B1, // deep purple
    0xFFC62828, // red
    0xFF1565C0, // blue
    0xFFEF6C00, // orange
    0xFF2E7D32, // green
    0xFFAD1457, // pink
    0xFF37474F, // blue grey
    0xFF6D4C41, // brown
)
