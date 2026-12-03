package com.techullurgy.howzapp.feature.status.presentation.impl.creator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart
import com.techullurgy.howzapp.feature.status.presentation.api.screens.IStatusCreatorScreen
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.audio.StatusAudioCapture
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera.StatusCameraCapture
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.StatusAudioReview
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.review.StatusVideoReview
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
 * The status creator, bound to [StatusCreatorViewModel] and drawn by [StatusCreatorScreenContent].
 * The steps that own platform wrappers (camera, recorder, video review, voice review) are passed in
 * as slots, so the content stays stateless and previewable. Closes once the status is queued.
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

    StatusCreatorScreenContent(
        state = state,
        statusText = viewModel.statusText,
        caption = viewModel.caption,
        onClose = viewModel::onClose,
        onModeSelected = viewModel::onModeSelected,
        onNextBackground = viewModel::onNextBackground,
        onPostText = viewModel::onPostText,
        onPostImage = viewModel::onPostImage,
        onBackToCapture = viewModel::onBackToCapture,
        onMessageShown = viewModel::onMessageShown,
        cameraCapture = {
            StatusCameraCapture(
                onPhotoCaptured = viewModel::onPhotoCaptured,
                onVideoCaptured = viewModel::onVideoCaptured,
                onImagePicked = viewModel::onImagePicked,
                onVideoPicked = viewModel::onVideoPicked,
                onError = viewModel::onError,
            )
        },
        audioCapture = {
            StatusAudioCapture(
                onRecorded = viewModel::onAudioRecorded,
                onError = viewModel::onError,
            )
        },
        videoReview = { step ->
            StatusVideoReview(
                identifier = step.identifier,
                knownDurationMs = step.knownDurationMs,
                caption = viewModel.caption,
                isPosting = state.isPosting,
                onPost = viewModel::onPostVideo,
                onBack = viewModel::onBackToCapture,
                onError = viewModel::onError,
            )
        },
        audioReview = { step ->
            StatusAudioReview(
                filePath = step.filePath,
                durationMs = step.durationMs,
                isPosting = state.isPosting,
                onPost = viewModel::onPostAudio,
                onRecordAgain = viewModel::onBackToCapture,
            )
        },
    )
}
