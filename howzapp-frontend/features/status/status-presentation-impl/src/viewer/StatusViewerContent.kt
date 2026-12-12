package com.techullurgy.howzapp.feature.status.presentation.impl.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.page.UserStatusPage
import kotlinx.coroutines.launch

/** What the viewer shows for its feed state: a black screen while loading, a message when empty, else the pager. */
@Composable
internal fun StatusViewerContent(
    state: StatusFeedUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        StatusFeedUiState.Loading -> Box(modifier = modifier.fillMaxSize().background(Color.Black))

        StatusFeedUiState.Empty -> Box(
            modifier = modifier.fillMaxSize().background(Color.Black).clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            AppText(
                text = "No status updates",
                style = TextStyle(color = Color.White),
                modifier = Modifier.padding(32.dp)
            )
        }

        is StatusFeedUiState.Ready -> StatusViewerPager(
            userIds = state.userIds,
            startPage = state.startPage,
            onClose = onClose,
            modifier = modifier
        )
    }
}

/**
 * The users side by side. Swiping horizontally moves to the next or previous user; reaching the
 * end of a user's statuses by tap or time moves on the same way, and past the last user the
 * viewer closes. Only the settled, not-being-dragged page runs its status.
 */
@Composable
private fun StatusViewerPager(
    userIds: List<String>,
    startPage: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = startPage) { userIds.size }
    val scope = rememberCoroutineScope()

    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxSize().background(Color.Black),
        key = { page -> userIds[page] }
    ) { page ->
        UserStatusPage(
            userId = userIds[page],
            isActive = pagerState.settledPage == page && !pagerState.isScrollInProgress,
            isFirstUser = page == 0,
            onNextUser = {
                if (page < userIds.lastIndex) scope.launch { pagerState.animateScrollToPage(page + 1) }
                else onClose()
            },
            onPreviousUser = {
                if (page > 0) scope.launch { pagerState.animateScrollToPage(page - 1) }
            },
            onClose = onClose
        )
    }
}

private class StatusViewerContentPreviewProvider : PreviewParameterProvider<StatusFeedUiState> {
    // Ready is not previewed: every user page creates its own ViewModels.
    override val values = sequenceOf(StatusFeedUiState.Loading, StatusFeedUiState.Empty)
}

@Preview
@Composable
private fun StatusViewerContentPreview(@PreviewParameter(StatusViewerContentPreviewProvider::class) state: StatusFeedUiState) {
    AppPreview {
        StatusViewerContent(state = state, onClose = {})
    }
}
