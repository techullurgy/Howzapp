package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * The conversation screen's layout, stateless: top bar, messages, composer. Each part is its own
 * component with its own ViewModel, so they come in as slots: [ConversationScreen] passes the
 * ViewModel-bound ones (`ConversationTopBar`, `ConversationMessages`, `ConversationInputBar`), screen
 * previews pass their stateless counterparts (`screenpreviews/ConversationScreenPreview.kt`).
 * [messages] gets the modifier that keeps it between the bars.
 */
@Composable
internal fun ConversationScreenContent(
    topBar: @Composable () -> Unit,
    inputBar: @Composable () -> Unit,
    messages: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        topBar = topBar,
        bottomBar = inputBar,
        containerColor = AppThemeProvider.colors.backgroundColor,
        modifier = modifier.fillMaxSize()
    ) {
        messages(Modifier.padding(it))
    }
}
