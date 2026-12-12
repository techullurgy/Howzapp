package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.separator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem

@Composable
internal fun CombinedSeparatorItem(
    item: ListItem.Separator.Combined,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item.separators.forEach { separator ->
            require(separator !is ListItem.Separator.Combined)
            when(separator) {
                is ListItem.Separator.DateSeparator -> DateSeparatorItem(item = separator)
                is ListItem.Separator.UnreadMessagesSeparator -> UnreadMessagesSeparatorItem(item = separator)
            }
        }
    }
}

@Preview
@Composable
private fun CombinedSeparatorItemPreview() {
    AppPreview {
        CombinedSeparatorItem(
            ListItem.Separator.Combined(
                listOf(ListItem.Separator.DateSeparator("Today"), ListItem.Separator.UnreadMessagesSeparator(3))
            )
        )
    }
}
