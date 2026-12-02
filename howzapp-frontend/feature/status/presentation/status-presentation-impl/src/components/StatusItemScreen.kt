package com.techullurgy.howzapp.feature.status.presentation.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.status.presentation.impl.models.StatusItemUi
import com.techullurgy.howzapp.feature.status.presentation.impl.models.StatusUserUi
import com.techullurgy.howzapp.feature.status.presentation.impl.screens.StatusItemViewModel

/**
 * One status, full screen: its content, the progress bars of the user's statuses, who posted
 * it, the touch handling, and (for an own status) the viewers. Its state lives in [viewModel].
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

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        StatusContentView(
            content = item.content,
            isRunning = isRunning,
            onBufferingChanged = viewModel::setBuffering
        )

        StatusGestureLayer(
            onTapNext = onNext,
            onTapPrevious = onPrevious,
            onPressedChange = viewModel::setPressed,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            StatusProgressBars(
                count = count,
                currentIndex = index,
                currentProgress = progress::value
            )
            StatusUserHeader(
                user = user,
                postedText = item.postedText,
                onClose = onClose,
                modifier = Modifier.padding(top = 10.dp, start = 4.dp)
            )
        }

        if (state.isOwn) {
            StatusViewersButton(
                count = state.viewerCount,
                onClick = { viewModel.setViewersSheetVisible(true) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (item.content.hasCaption()) 64.dp else 16.dp)
            )
        }

        if (state.isViewersSheetVisible) {
            StatusViewersSheet(
                viewers = state.viewers,
                onDismiss = { viewModel.setViewersSheetVisible(false) }
            )
        }
    }
}

private fun com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent.hasCaption(): Boolean = when (this) {
    is com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent.Image -> caption != null
    is com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent.Video -> caption != null
    is com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent.Text -> false
}
