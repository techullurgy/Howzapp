package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import com.techullurgy.howzapp.core.presentation.theme.icons.group_add
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.FloatingActionButton
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components.ConversationListContent

/**
 * The whole conversation list screen (Chats tab), stateless. [ConversationListScreen] binds it to
 * [ConversationListViewModel]; screen previews draw it directly (`screenpreviews/ConversationListScreenPreview.kt`).
 */
@Composable
internal fun ConversationListScreenContent(
    state: ConversationListUiState,
    onOpenConversation: (conversationId: String) -> Unit,
    onNewGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        containerColor = AppThemeProvider.colors.backgroundColor,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewGroup,
                containerColor = AppThemeProvider.colors.topBarBackgroundColor,
                modifier = Modifier.testTag("new_group"),
            ) {
                AppIcon(group_add, contentDescription = "New group")
            }
        },
        modifier = modifier.fillMaxSize()
    ) {
        ConversationListContent(
            state = state,
            onOpenConversation = onOpenConversation,
            modifier = Modifier.padding(it)
        )
    }
}
