package com.techullurgy.howzapp.feature.status.presentation.impl.creator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorMessage
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorModeTabs
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.StatusImageReview
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.text.StatusTextComposer

/**
 * The whole status creator screen, stateless: the capture step (text, camera or voice, switched
 * with the tabs, plus a close button) or the review of what was captured, and a message on top.
 *
 * The camera, voice capture and the video/voice reviews own platform wrappers, so they come in as
 * slots ([cameraCapture], [audioCapture], [videoReview], [audioReview]): [StatusCreatorScreen] passes
 * the real ones, screen previews pass their stateless contents (`screenpreviews/StatusCreatorScreenPreview.kt`).
 */
@Composable
internal fun StatusCreatorScreenContent(
    state: StatusCreatorUiState,
    statusText: TextFieldState,
    caption: TextFieldState,
    onClose: () -> Unit,
    onModeSelected: (CaptureMode) -> Unit,
    onNextBackground: () -> Unit,
    onPostText: () -> Unit,
    onPostImage: () -> Unit,
    onBackToCapture: () -> Unit,
    onMessageShown: () -> Unit,
    cameraCapture: @Composable () -> Unit,
    audioCapture: @Composable () -> Unit,
    videoReview: @Composable (CreatorStep.ReviewVideo) -> Unit,
    audioReview: @Composable (CreatorStep.ReviewAudio) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
        when (val step = state.step) {
            is CreatorStep.Capture -> {
                when (step.mode) {
                    CaptureMode.TEXT -> StatusTextComposer(
                        text = statusText,
                        backgroundColor = state.textBackground,
                        canPost = state.canPostText,
                        isPosting = state.isPosting,
                        onNextBackground = onNextBackground,
                        onPost = onPostText,
                    )
                    CaptureMode.CAMERA -> cameraCapture()
                    CaptureMode.AUDIO -> audioCapture()
                }
                CreatorIconButton(close, "Close", onClick = onClose, modifier = Modifier.padding(16.dp))
                CreatorModeTabs(
                    selected = step.mode,
                    onSelect = onModeSelected,
                    enabled = !state.isPosting,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
                )
            }
            is CreatorStep.ReviewImage -> StatusImageReview(
                identifier = step.identifier,
                caption = caption,
                isPosting = state.isPosting,
                onPost = onPostImage,
                onBack = onBackToCapture,
            )
            is CreatorStep.ReviewVideo -> videoReview(step)
            is CreatorStep.ReviewAudio -> audioReview(step)
        }

        state.message?.let {
            CreatorMessage(
                text = it,
                onShown = onMessageShown,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 72.dp, start = 24.dp, end = 24.dp)
            )
        }
    }
}
