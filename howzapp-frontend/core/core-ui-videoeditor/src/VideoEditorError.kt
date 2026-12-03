package com.techullurgy.howzapp.core.ui.videoeditor

/** Failures of the [VideoTrimmer] and the [VideoFrameExtractor]. None of them block later commands. */
sealed interface VideoEditorError {
    val message: String

    /** This platform has no video editing support (desktop). */
    data class Unsupported(override val message: String = "Video editing is not supported on this platform") : VideoEditorError

    /** The requested trim range is empty, negative or outside the video. */
    data class InvalidRange(override val message: String) : VideoEditorError

    /** The source file is missing, unreadable or has no video. */
    data class SourceUnreadable(override val message: String) : VideoEditorError

    data class TrimFailed(override val message: String) : VideoEditorError

    data class FrameExtractionFailed(override val message: String) : VideoEditorError
}

/** Thrown by a [NativeVideoEditorEngine]; the wrappers turn it into state. */
class VideoEditorException(val error: VideoEditorError, cause: Throwable? = null) : Exception(error.message, cause)
