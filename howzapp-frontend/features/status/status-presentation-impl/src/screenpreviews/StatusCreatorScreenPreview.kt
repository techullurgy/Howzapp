package com.techullurgy.howzapp.feature.status.presentation.impl.screenpreviews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.core.ui.videoeditor.TrimRange
import com.techullurgy.howzapp.core.ui.videoeditor.VideoFramesState
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.CaptureMode
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.CreatorStep
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.StatusCreatorScreenContent
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.StatusCreatorUiState
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.StatusTextBackgrounds
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.audio.StatusAudioRecorderContent
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera.CameraControlsState
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera.CameraUnavailableTexts
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera.StatusCameraControls
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera.StatusCameraUnavailable
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.AudioReviewPlayback
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.StatusAudioReviewContent
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.StatusVideoReviewContent
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.CreatorPreview

/** The camera step as a preview can draw it: the controls over a stand-in image, or no camera. */
internal data class CameraPreviewState(val controls: CameraControlsState?, val unavailableText: String? = null)

internal data class AudioRecorderPreviewState(val isRecording: Boolean, val elapsedMs: Long = 0, val amplitude: Float = 0f)

internal data class VideoReviewPreviewState(
    val frames: VideoFramesState,
    val range: TrimRange,
    val trimProgress: Float? = null,
    val problem: String? = null,
)

/** Everything the creator screen shows for one state, including what its platform-backed slots would draw. */
internal data class StatusCreatorScreenState(
    val ui: StatusCreatorUiState,
    val text: String = "",
    val caption: String = "",
    val camera: CameraPreviewState = CameraPreviewState(Ready),
    val recorder: AudioRecorderPreviewState = AudioRecorderPreviewState(isRecording = false),
    val video: VideoReviewPreviewState? = null,
    val audioPlayback: AudioReviewPlayback? = AudioReviewPlayback(isPlaying = false, positionMs = 0),
)

private val Ready = CameraControlsState(
    canCapture = true,
    isRecording = false,
    recordingElapsedMs = 0L,
    maxVideoDurationMs = 30_000L,
    flashOn = false,
    hasFlash = true,
    canSwitchLens = true,
)

/** Every state of the status creator screen: each capture mode, each review, posting and messages. */
internal class StatusCreatorScreenStates : ScreenPreviewParameterProvider<StatusCreatorScreenState>() {
    private fun capture(mode: CaptureMode, background: Int = 0, canPostText: Boolean = false, posting: Boolean = false) =
        StatusCreatorUiState(
            step = CreatorStep.Capture(mode),
            textBackground = StatusTextBackgrounds[background],
            canPostText = canPostText,
            isPosting = posting,
        )

    private fun review(step: CreatorStep, posting: Boolean = false, message: String? = null) =
        StatusCreatorUiState(step = step, isPosting = posting, message = message)

    private val cameraVideo = CreatorStep.ReviewVideo("/cache/camera/VID_1.mp4", knownDurationMs = 20_000)
    private val galleryVideo = CreatorStep.ReviewVideo("content://media/video/7", knownDurationMs = null)
    private val voice = CreatorStep.ReviewAudio("/cache/rec_1.m4a", durationMs = 18_400)

    override val cases = listOf(
        // Camera
        "Camera · ready" shows StatusCreatorScreenState(capture(CaptureMode.CAMERA)),
        "Camera · flash on" shows StatusCreatorScreenState(capture(CaptureMode.CAMERA), camera = CameraPreviewState(Ready.copy(flashOn = true))),
        "Camera · recording 12s" shows StatusCreatorScreenState(
            capture(CaptureMode.CAMERA),
            camera = CameraPreviewState(Ready.copy(canCapture = false, isRecording = true, recordingElapsedMs = 12_400))
        ),
        "Camera · no flash, one lens" shows StatusCreatorScreenState(
            capture(CaptureMode.CAMERA), camera = CameraPreviewState(Ready.copy(hasFlash = false, canSwitchLens = false))
        ),
        "Camera · permission denied" shows StatusCreatorScreenState(
            capture(CaptureMode.CAMERA), camera = CameraPreviewState(null, CameraUnavailableTexts.DENIED)
        ),
        "Camera · no camera (desktop)" shows StatusCreatorScreenState(
            capture(CaptureMode.CAMERA), camera = CameraPreviewState(null, CameraUnavailableTexts.NO_CAMERA)
        ),
        // Text
        "Text · empty" shows StatusCreatorScreenState(capture(CaptureMode.TEXT)),
        "Text · typed" shows StatusCreatorScreenState(capture(CaptureMode.TEXT, background = 1, canPostText = true), text = "Good morning ☀️"),
        "Text · long, near the limit" shows StatusCreatorScreenState(
            capture(CaptureMode.TEXT, background = 3, canPostText = true), text = "Lorem ipsum dolor sit amet. ".repeat(23)
        ),
        "Text · posting" shows StatusCreatorScreenState(
            capture(CaptureMode.TEXT, background = 4, canPostText = true, posting = true), text = "Off to the hills!"
        ),
        // Voice
        "Voice · ready to record" shows StatusCreatorScreenState(capture(CaptureMode.AUDIO)),
        "Voice · recording" shows StatusCreatorScreenState(
            capture(CaptureMode.AUDIO), recorder = AudioRecorderPreviewState(true, elapsedMs = 12_300, amplitude = 0.6f)
        ),
        "Voice · about to stop at 30s" shows StatusCreatorScreenState(
            capture(CaptureMode.AUDIO), recorder = AudioRecorderPreviewState(true, elapsedMs = 29_000, amplitude = 0.1f)
        ),
        // Reviews
        "Photo review" shows StatusCreatorScreenState(review(CreatorStep.ReviewImage("/cache/camera/IMG_1.jpg"))),
        "Photo review · captioned, posting" shows StatusCreatorScreenState(
            review(CreatorStep.ReviewImage("/cache/camera/IMG_1.jpg"), posting = true), caption = "Sunset at the beach 🌅"
        ),
        "Video review · camera clip kept whole" shows StatusCreatorScreenState(
            review(cameraVideo),
            video = VideoReviewPreviewState(CreatorPreview.frames(loaded = 10, durationMs = 20_000), TrimRange(0, 20_000))
        ),
        "Video review · long gallery video, frames loading" shows StatusCreatorScreenState(
            review(galleryVideo),
            video = VideoReviewPreviewState(CreatorPreview.frames(loaded = 4, durationMs = 95_000), TrimRange(0, 30_000))
        ),
        "Video review · trimming" shows StatusCreatorScreenState(
            review(galleryVideo),
            caption = "Best part",
            video = VideoReviewPreviewState(
                CreatorPreview.frames(loaded = 10, durationMs = 95_000), TrimRange(40_000, 62_000), trimProgress = 0.45f
            )
        ),
        "Video review · unreadable video" shows StatusCreatorScreenState(
            review(galleryVideo),
            video = VideoReviewPreviewState(CreatorPreview.frames(loaded = 0, durationMs = 0), TrimRange(0, 0), problem = "Can't read this video")
        ),
        "Voice review" shows StatusCreatorScreenState(review(voice)),
        "Voice review · playing" shows StatusCreatorScreenState(
            review(voice), audioPlayback = AudioReviewPlayback(isPlaying = true, positionMs = 6_200)
        ),
        "Voice review · no player (desktop)" shows StatusCreatorScreenState(review(voice), audioPlayback = null),
        "Voice review · posting" shows StatusCreatorScreenState(review(voice, posting = true)),
        "Previous status still posting" shows StatusCreatorScreenState(
            review(voice, message = "Your previous status is still posting. Wait for it, or retry or discard it in the status list.")
        ),
    )
}

private val CameraStandIn = Brush.verticalGradient(listOf(Color(0xFF37474F), Color(0xFF102027)))

@Preview
@Composable
private fun StatusCreatorScreenPreview(
    @PreviewParameter(StatusCreatorScreenStates::class) case: ScreenPreviewCase<StatusCreatorScreenState>,
) = StatusCreatorScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun StatusCreatorScreenPreviewBody(case: ScreenPreviewCase<StatusCreatorScreenState>) {
    ScreenPreview(case) { screen ->
        val caption = rememberTextFieldState(screen.caption)
        StatusCreatorScreenContent(
            state = screen.ui,
            statusText = rememberTextFieldState(screen.text),
            caption = caption,
            onClose = {},
            onModeSelected = {},
            onNextBackground = {},
            onPostText = {},
            onPostImage = {},
            onBackToCapture = {},
            onMessageShown = {},
            cameraCapture = {
                Box(Modifier.fillMaxSize().background(CameraStandIn)) {
                    val controls = screen.camera.controls
                    if (controls != null) {
                        StatusCameraControls(
                            state = controls,
                            onTakePhoto = {}, onStartRecording = {}, onStopRecording = {},
                            onToggleFlash = {}, onSwitchLens = {}, onPickImage = {}, onPickVideo = {},
                        )
                    } else {
                        StatusCameraUnavailable(
                            text = screen.camera.unavailableText.orEmpty(),
                            onRetry = {}, onPickImage = {}, onPickVideo = {},
                        )
                    }
                }
            },
            audioCapture = {
                StatusAudioRecorderContent(
                    isRecording = screen.recorder.isRecording,
                    elapsedMs = screen.recorder.elapsedMs,
                    amplitude = screen.recorder.amplitude,
                    maxDurationMs = 30_000,
                    onStart = {}, onStop = {}, onCancel = {},
                )
            },
            videoReview = {
                val video = screen.video ?: return@StatusCreatorScreenContent
                StatusVideoReviewContent(
                    frames = video.frames,
                    durationMs = video.frames.durationMs,
                    range = video.range,
                    maxDurationMs = 30_000,
                    onRangeChange = {},
                    caption = caption,
                    trimProgress = video.trimProgress,
                    isPosting = screen.ui.isPosting,
                    problem = video.problem,
                    onPost = {},
                    onBack = {},
                )
            },
            audioReview = { step ->
                StatusAudioReviewContent(
                    durationMs = step.durationMs,
                    playback = screen.audioPlayback,
                    isPosting = screen.ui.isPosting,
                    onTogglePlay = {},
                    onPost = {},
                    onRecordAgain = {},
                )
            },
        )
    }
}
