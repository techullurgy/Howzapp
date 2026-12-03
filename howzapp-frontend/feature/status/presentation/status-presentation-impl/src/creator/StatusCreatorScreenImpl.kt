package com.techullurgy.howzapp.feature.status.presentation.impl.creator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart
import com.techullurgy.howzapp.feature.status.presentation.api.screens.IStatusCreatorScreen
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.audio.StatusAudioCapture
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera.StatusCameraCapture
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorMessage
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorModeTabs
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.StatusAudioReview
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.StatusImageReview
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.StatusVideoReview
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.text.StatusTextComposer
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import org.koin.core.parameter.parametersOf

@Factory
internal class IStatusCreatorScreenImpl : IStatusCreatorScreen {
    @Composable
    override operator fun invoke(start: StatusCreatorStart, onClose: () -> Unit) {
        StatusCreatorScreen(start, onClose)
    }
}

/**
 * The status creator, bound to [StatusCreatorViewModel]: the capture step (text, camera or voice,
 * switched with the tabs) or the review of what was captured. Closes once the status is queued.
 */
@Composable
internal fun StatusCreatorScreen(
    start: StatusCreatorStart,
    onClose: () -> Unit,
    viewModel: StatusCreatorViewModel = koinViewModel { parametersOf(start) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.closeEvents.collect { currentOnClose() }
    }

    Box(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
        when (val step = state.step) {
            is CreatorStep.Capture -> {
                when (step.mode) {
                    CaptureMode.TEXT -> StatusTextComposer(
                        text = viewModel.statusText,
                        backgroundColor = state.textBackground,
                        canPost = state.canPostText,
                        isPosting = state.isPosting,
                        onNextBackground = viewModel::onNextBackground,
                        onPost = viewModel::onPostText,
                    )
                    CaptureMode.CAMERA -> StatusCameraCapture(
                        onPhotoCaptured = viewModel::onPhotoCaptured,
                        onVideoCaptured = viewModel::onVideoCaptured,
                        onImagePicked = viewModel::onImagePicked,
                        onVideoPicked = viewModel::onVideoPicked,
                        onError = viewModel::onError,
                    )
                    CaptureMode.AUDIO -> StatusAudioCapture(
                        onRecorded = viewModel::onAudioRecorded,
                        onError = viewModel::onError,
                    )
                }
                CreatorIconButton(close, "Close", onClick = viewModel::onClose, modifier = Modifier.padding(16.dp))
                CreatorModeTabs(
                    selected = step.mode,
                    onSelect = viewModel::onModeSelected,
                    enabled = !state.isPosting,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
                )
            }
            is CreatorStep.ReviewImage -> StatusImageReview(
                identifier = step.identifier,
                caption = viewModel.caption,
                isPosting = state.isPosting,
                onPost = viewModel::onPostImage,
                onBack = viewModel::onBackToCapture,
            )
            is CreatorStep.ReviewVideo -> StatusVideoReview(
                identifier = step.identifier,
                knownDurationMs = step.knownDurationMs,
                caption = viewModel.caption,
                isPosting = state.isPosting,
                onPost = viewModel::onPostVideo,
                onBack = viewModel::onBackToCapture,
                onError = viewModel::onError,
            )
            is CreatorStep.ReviewAudio -> StatusAudioReview(
                filePath = step.filePath,
                durationMs = step.durationMs,
                isPosting = state.isPosting,
                onPost = viewModel::onPostAudio,
                onRecordAgain = viewModel::onBackToCapture,
            )
        }

        state.message?.let {
            CreatorMessage(
                text = it,
                onShown = viewModel::onMessageShown,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 72.dp, start = 24.dp, end = 24.dp)
            )
        }
    }
}
