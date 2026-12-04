package com.techullurgy.howzapp.feature.chats.presentation.impl.starred

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.starred.components.StarredMessageRow

/**
 * The starred messages screen, stateless. [StarredMessagesScreen] binds it to [StarredMessagesViewModel]; every
 * state is in `screenpreviews/StarredMessagesScreenPreview`.
 */
@Composable
internal fun StarredMessagesScreenContent(
    state: StarredMessagesUiState,
    onBack: () -> Unit,
    onUnstar: (StarredMessageUi) -> Unit,
    modifier: Modifier = Modifier,
    /** Tapping a row: back to the chat, scrolled to that message. */
    onOpen: (StarredMessageUi) -> Unit = {},
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = { AppTopBar(title = "Starred messages", onBack = onBack) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            state.error?.let {
                AppText(it, style = TextStyle(color = AppThemeProvider.colors.errorColor), modifier = Modifier.fillMaxWidth().padding(16.dp))
            }
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.items.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    AppText(
                        "No starred messages. Select a message and tap the star to keep it here.",
                        style = TextStyle(textAlign = TextAlign.Center, color = LocalContentColor.current.copy(alpha = 0.6f)),
                    )
                }
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(state.items, key = { it.messageId }) { item ->
                        StarredMessageRow(
                            item,
                            isUnstarring = state.unstarring == item.messageId,
                            onUnstar = { onUnstar(item) },
                            modifier = Modifier.clickable { onOpen(item) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** Component preview; every screen state is in `screenpreviews/StarredMessagesScreenPreview`. */
@Preview
@Composable
private fun StarredMessagesScreenContentPreview() {
    AppPreview {
        StarredMessagesScreenContent(
            state = StarredMessagesUiState(
                isLoading = false,
                items = listOf(StarredMessageUi("m1", 1, "Alice", null, "The door code is 4821", "Today")),
            ),
            onBack = {},
            onUnstar = {},
        )
    }
}
