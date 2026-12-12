package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.paging.compose.LazyPagingItems
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata

/**
 * Reports the newest incoming message that is on screen. The list is reversed, so the first
 * visible indexes are the newest; pending items come first and are skipped.
 */
@Composable
internal fun ReportSeenIncomingMessages(
    listState: LazyListState,
    messages: LazyPagingItems<ListItem>,
    pendingCount: Int,
    onSeen: (upToSeqNo: Long) -> Unit,
) {
    val currentOnSeen by rememberUpdatedState(onSeen)
    val currentPendingCount by rememberUpdatedState(pendingCount)

    LaunchedEffect(listState, messages) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo
                .mapNotNull { info ->
                    val index = info.index - currentPendingCount
                    if (index !in 0 until messages.itemCount) return@mapNotNull null
                    val message = (messages.peek(index) as? ListItem.MessageListItem)?.message
                    message?.takeIf { it.owner is OwnerMetadata.Person.Other }?.seqNo
                }
                .maxOrNull()
        }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { currentOnSeen(it) }
    }
}
