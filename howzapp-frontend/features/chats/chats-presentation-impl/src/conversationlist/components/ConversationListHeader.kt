package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalFlexBoxApi
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppChip
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationFilter

/**
 * The top of the Chats tab: a huge gradient "Chats" title and the filter chips in a [FlexBox] (they wrap onto a new
 * line when the space is narrow).
 */
@OptIn(ExperimentalFlexBoxApi::class)
@Composable
internal fun ConversationListHeader(
    filter: ConversationFilter,
    totalCount: Int,
    unreadCount: Int,
    onFilterChange: (ConversationFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeProvider.colors
    Column(modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)) {
        AppText(
            text = "Chats",
            style = AppThemeProvider.typography.display.copy(
                brush = Brush.linearGradient(listOf(colors.primaryColor, colors.tertiaryColor, colors.secondaryColor))
            ),
        )
        FlexBox(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            config = {
                wrap(FlexWrap.Wrap)
                gap(8.dp)
            },
        ) {
            AppChip(
                text = "All · $totalCount",
                selected = filter == ConversationFilter.All,
                onClick = { onFilterChange(ConversationFilter.All) },
                modifier = Modifier.testTag("filter_all"),
            )
            AppChip(
                text = "Unread · $unreadCount",
                selected = filter == ConversationFilter.Unread,
                onClick = { onFilterChange(ConversationFilter.Unread) },
                modifier = Modifier.testTag("filter_unread"),
            )
        }
    }
}

private class HeaderPreviewProvider : PreviewParameterProvider<Pair<ConversationFilter, Boolean>> {
    override val values = sequenceOf(
        ConversationFilter.All to false,
        ConversationFilter.Unread to false,
        ConversationFilter.All to true,
    )
}

@Preview
@Composable
private fun ConversationListHeaderPreview(@PreviewParameter(HeaderPreviewProvider::class) state: Pair<ConversationFilter, Boolean>) {
    AppPreview(isDarkTheme = state.second) {
        ConversationListHeader(state.first, totalCount = 12, unreadCount = 3, onFilterChange = {}, modifier = Modifier.padding(8.dp))
    }
}
