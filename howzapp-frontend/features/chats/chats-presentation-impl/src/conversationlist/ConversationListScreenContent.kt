package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppFab
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.group_add
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components.ConversationListContent

/**
 * The whole conversation list screen (Chats tab), stateless. [ConversationListScreen] binds it to
 * [ConversationListViewModel]; screen previews draw it directly (`screenpreviews/ConversationListScreenPreview.kt`).
 * The "New group" button shows its label at the top of the list and shrinks to an icon once the list scrolls.
 */
@Composable
internal fun ConversationListScreenContent(
    state: ConversationListUiState,
    onOpenConversation: (conversationId: String) -> Unit,
    onNewGroup: () -> Unit,
    modifier: Modifier = Modifier,
    onFilterChange: (ConversationFilter) -> Unit = {},
) {
    val gridState = rememberLazyGridState()
    val atTop by remember { derivedStateOf { gridState.firstVisibleItemIndex == 0 } }
    AppScaffold(
        containerColor = AppThemeProvider.colors.backgroundColor,
        floatingActionButton = {
            AppFab(
                icon = group_add,
                contentDescription = "New group",
                label = "New group",
                expanded = atTop,
                onClick = onNewGroup,
                // Clear of the app's floating tab bar.
                modifier = Modifier.padding(bottom = 88.dp).testTag("new_group"),
            )
        },
        modifier = modifier.fillMaxSize()
    ) {
        ConversationListContent(
            state = state,
            onOpenConversation = onOpenConversation,
            onFilterChange = onFilterChange,
            gridState = gridState,
            contentPadding = it,
        )
    }
}
