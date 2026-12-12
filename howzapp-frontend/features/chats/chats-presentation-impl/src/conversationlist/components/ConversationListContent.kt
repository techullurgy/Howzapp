package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.animation.staggeredEntrance
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationFilter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationListItemUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationListUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.ConversationPreviewUi

/**
 * The conversations list, stateless: the header with filter chips, then a skeleton while loading, an empty message,
 * or one [ConversationListItem] card per conversation. The cards sit in an adaptive grid: one column on phones, as
 * many ~340dp columns as fit on tablets and desktop. Cards cascade in on first show and glide to their new place
 * when the order changes.
 */
@Composable
internal fun ConversationListContent(
    state: ConversationListUiState,
    onOpenConversation: (conversationId: String) -> Unit,
    modifier: Modifier = Modifier,
    onFilterChange: (ConversationFilter) -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(),
) {
    val full: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 340.dp),
        state = gridState,
        contentPadding = PaddingValues(
            start = 16.dp + contentPadding.calculateLeftPadding(LayoutDirection.Ltr),
            end = 16.dp + contentPadding.calculateRightPadding(LayoutDirection.Ltr),
            top = contentPadding.calculateTopPadding(),
            bottom = 140.dp + contentPadding.calculateBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "header", span = full) {
            ConversationListHeader(
                filter = state.filter,
                totalCount = state.totalCount,
                unreadCount = state.unreadCount,
                onFilterChange = onFilterChange,
            )
        }
        when {
            state.isLoading -> items(6, key = { "skeleton_$it" }) { index ->
                ConversationCardSkeleton(Modifier.staggeredEntrance(index))
            }
            state.items.isEmpty() -> item(key = "empty", span = full) {
                ConversationListEmpty(filter = state.filter, modifier = Modifier.animateItem())
            }
            else -> itemsIndexed(state.items, key = { _, item -> item.conversationId }) { index, item ->
                ConversationListItem(
                    item = item,
                    onClick = { onOpenConversation(item.conversationId) },
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = AppThemeProvider.motion.effects(),
                            placementSpec = AppThemeProvider.motion.spatial(),
                            fadeOutSpec = AppThemeProvider.motion.effects(),
                        )
                        .staggeredEntrance(index)
                )
            }
        }
    }
}

private class ConversationListContentPreviewProvider : PreviewParameterProvider<ConversationListUiState> {
    private fun item(id: String, title: String, sender: String?, text: String, unread: Int, time: String?) =
        ConversationListItemUi(id, title, null, ConversationPreviewUi(sender, text), unread, time)

    override val values = sequenceOf(
        ConversationListUiState(isLoading = true),
        ConversationListUiState(isLoading = false, items = emptyList()),
        ConversationListUiState(
            isLoading = false,
            items = listOf(
                item("1", "Alice", null, "Are we still meeting at 5?", 3, "10:45"),
                item("2", "Weekend trip", "Bob", "Photo", 0, "Yesterday"),
                item("3", "Carol", "You", "See you there", 0, "3 Dec"),
                item("4", "Family", "Mom", "Dinner on Sunday?", 120, "14 Nov 2023"),
            )
        ),
    )
}

@Preview
@Composable
private fun ConversationListContentPreview(@PreviewParameter(ConversationListContentPreviewProvider::class) state: ConversationListUiState) {
    AppPreview { ConversationListContent(state, onOpenConversation = {}) }
}
