package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusItemUi
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusUserUi

/**
 * One status, full screen. Its state lives in [viewModel]; the drawing is [StatusItemContent].
 *
 * @param index position of this status among the user's [count] statuses.
 * @param isActive whether the page is the current one; only then does the status run.
 * @param restartKey a new value plays the status again from its start.
 */
@Composable
internal fun StatusItemScreen(
    item: StatusItemUi,
    user: StatusUserUi,
    index: Int,
    count: Int,
    isActive: Boolean,
    restartKey: Int,
    viewModel: StatusItemViewModel,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isRunning by viewModel.isRunning.collectAsStateWithLifecycle()
    val progress = viewModel.progress.collectAsState()
    val currentOnNext by rememberUpdatedState(onNext)

    LaunchedEffect(viewModel, isActive) { viewModel.setActive(isActive) }
    LaunchedEffect(viewModel, restartKey) { viewModel.restart() }
    LaunchedEffect(viewModel) { viewModel.finished.collect { currentOnNext() } }

    StatusItemContent(
        item = item,
        user = user,
        index = index,
        count = count,
        state = state,
        isRunning = isRunning,
        progress = progress::value,
        onNext = onNext,
        onPrevious = onPrevious,
        onPressedChange = viewModel::setPressed,
        onBufferingChanged = viewModel::setBuffering,
        onViewersSheetVisibleChange = viewModel::setViewersSheetVisible,
        onClose = onClose,
        modifier = modifier
    )
}
