package com.techullurgy.howzapp.feature.chats.presentation.impl.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalFlexBoxApi
import androidx.compose.foundation.layout.FlexAlignItems
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexJustifyContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.delete
import com.techullurgy.howzapp.core.presentation.theme.icons.retry
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.LocationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.StickerMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.PendingMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.PendingSendState
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.ChatContentViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.rememberConversationViewModelStoreOwner
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Conversation messages backed by its own [ChatContentViewModel]. */
@Composable
internal fun ConversationMessages(
    conversationId: String,
    modifier: Modifier = Modifier
) {
    val owner = checkNotNull(rememberConversationViewModelStoreOwner(key = "content")) {
        "ConversationMessages must be used inside the conversation screen"
    }
    val viewModel = koinViewModel<ChatContentViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(conversationId) }
    )
    val pending by viewModel.pendingMessages.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedMessageIds.collectAsStateWithLifecycle()

    MessagesList(
        messages = viewModel.messages.collectAsLazyPagingItems(),
        pending = pending,
        selectedIds = selectedIds,
        onToggleSelection = viewModel::onToggleSelection,
        onRetryPending = viewModel::onRetryPending,
        onDeletePending = viewModel::onDeletePending,
        onIncomingMessagesSeen = viewModel::onIncomingMessagesSeen,
        onJumpToMessage = viewModel::jumpToMessage,
        onReplyToMessage = viewModel::onReplyToMessage,
        modifier = modifier
    )
}

/**
 * Sent messages (paged, newest first) with unsent ones below them. Long-press selects a message;
 * while any is selected, a tap toggles selection instead.
 */
@OptIn(ExperimentalFlexBoxApi::class)
@Composable
internal fun MessagesList(
    messages: LazyPagingItems<ListItem>,
    modifier: Modifier = Modifier,
    pending: List<PendingMessageUiItem> = emptyList(),
    selectedIds: Set<String> = emptySet(),
    onToggleSelection: (MessageUiItem) -> Unit = {},
    onRetryPending: (outboxId: String) -> Unit = {},
    onDeletePending: (outboxId: String) -> Unit = {},
    onIncomingMessagesSeen: (upToSeqNo: Long) -> Unit = {},
    onJumpToMessage: (messageId: String) -> Unit = {},
    onReplyToMessage: (MessageUiItem) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
) {
    ReportSeenIncomingMessages(listState, messages, pendingCount = pending.size, onIncomingMessagesSeen)

    val selectionMode = selectedIds.isNotEmpty()

    LazyColumn(
        state = listState,
        modifier = modifier,
        reverseLayout = true,
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp)
    ) {
        items(
            count = pending.size,
            key = { index -> pending[index].message.id },
            contentType = { "pending" }
        ) { index ->
            val item = pending[index]
            Column(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                PersonMessageItem(
                    message = item.message,
                    anchorDirection = null,
                    modifier = Modifier.align(Alignment.End).padding(start = 40.dp)
                )
                PendingStatusRow(
                    item = item,
                    onRetry = { onRetryPending(item.outboxId) },
                    onDelete = { onDeletePending(item.outboxId) },
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }

        items(
            count = messages.itemCount,
            key = { index -> messages.peek(index)?.id ?: "placeholder_$index" },
            contentType = { index ->
                messages.peek(index)?.let { decideContentType(it) }
            }
        ) { index ->
            val current = messages[index] ?: return@items
            val previous = if (index + 1 < messages.itemCount) messages.peek(index + 1) else null

            val anchorDirection = decideAnchorDirection(previous, current)

            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
            ) {
                when(current) {
                    is ListItem.MessageListItem -> {
                        val message = current.message
                        when(val owner = message.owner) {
                            is OwnerMetadata.Person -> SelectableMessage(
                                message = message,
                                selected = message.id in selectedIds,
                                selectionMode = selectionMode,
                                onToggleSelection = onToggleSelection
                            ) {
                                // Swipe is off while selecting: taps toggle selection then.
                                SwipeToReply(
                                    onReply = { onReplyToMessage(message) },
                                    enabled = !selectionMode
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        PersonMessageRow(message, owner, anchorDirection, onJumpToMessage)
                                    }
                                }
                            }
                            OwnerMetadata.System -> {
                                SystemMessageItem(
                                    item = message.content as SystemMessage,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                        }

                    }
                    is ListItem.Separator.Combined -> {
                        CombinedSeparatorItem(
                            item = current,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                .padding(vertical = 6.dp)
                        )
                    }
                    is ListItem.Separator.DateSeparator -> {
                        DateSeparatorItem(
                            item = current,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                .padding(vertical = 6.dp)
                        )
                    }
                    is ListItem.Separator.UnreadMessagesSeparator -> {
                        UnreadMessagesSeparatorItem(
                            item = current,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }

        item(key = "system_e2ee_banner") {
            FlexBox(
                config = {
                    alignItems(FlexAlignItems.Center)
                    justifyContent(FlexJustifyContent.Center)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                SystemBannerItem(
                    text = "The messages in this chat are end-to-end encrypted. Only you and the members of this chat can view the messages. Tap here for more info",
                    modifier = Modifier.fillParentMaxWidth(0.75f)
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.PersonMessageRow(
    message: MessageUiItem,
    owner: OwnerMetadata.Person,
    anchorDirection: AnchorDirection?,
    onJumpToMessage: (String) -> Unit,
) {
    val alignModifier = Modifier.align(
        when (owner) {
            is OwnerMetadata.Person.Other -> Alignment.Start
            is OwnerMetadata.Person.You -> Alignment.End
        }
    )

    anchorDirection?.let { direction ->
        Row(
            modifier = Modifier.then(alignModifier).padding(top = 4.dp)
        ) {
            when (direction) {
                AnchorDirection.LEFT -> {
                    ProfileMarkerItem(profile = owner, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(6.dp))
                    PersonMessageItem(message = message, anchorDirection = direction, onReplyQuoteClick = onJumpToMessage)
                }
                AnchorDirection.RIGHT -> {
                    PersonMessageItem(message = message, anchorDirection = direction, onReplyQuoteClick = onJumpToMessage)
                    Spacer(Modifier.width(6.dp))
                    ProfileMarkerItem(profile = owner, modifier = Modifier.size(40.dp))
                }
            }
        }
    } ?: PersonMessageItem(
        message = message,
        anchorDirection = null,
        onReplyQuoteClick = onJumpToMessage,
        modifier = Modifier
            .then(alignModifier)
            .padding(horizontal = 40.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SelectableMessage(
    message: MessageUiItem,
    selected: Boolean,
    selectionMode: Boolean,
    onToggleSelection: (MessageUiItem) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val highlight = if (selected) {
        Modifier.background(AppThemeProvider.colors.messageCardYouColor.copy(alpha = 0.25f))
    } else {
        Modifier
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(highlight)
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelection(message) },
                onLongClick = { onToggleSelection(message) }
            ),
        content = content
    )
}

@Composable
private fun PendingStatusRow(
    item: PendingMessageUiItem,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeProvider.colors
    val label = when (val state = item.state) {
        PendingSendState.Sending -> "Sending…"
        is PendingSendState.Uploading -> "Uploading ${state.percent}%"
        PendingSendState.WaitingForEarlier -> "Waiting for an earlier message"
        PendingSendState.Failed -> "Not sent"
        PendingSendState.Cancelled -> "Cancelled"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(top = 2.dp, end = 4.dp)
    ) {
        AppText(
            text = label,
            style = TextStyle(color = colors.contentColor.copy(alpha = 0.7f), fontSize = 11.sp)
        )
        if (item.state.canRetryOrDelete) {
            PendingAction(retry, "Retry", onRetry)
            PendingAction(delete, "Delete", onDelete)
        }
    }
}

@Composable
private fun PendingAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    AppIcon(
        imageVector = icon,
        contentDescription = label,
        tint = AppThemeProvider.colors.contentColor,
        modifier = Modifier
            .padding(start = 6.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(4.dp)
            .size(18.dp)
    )
}

/**
 * Reports the newest incoming message that is on screen. The list is reversed, so the first
 * visible indexes are the newest; pending items come first and are skipped.
 */
@Composable
private fun ReportSeenIncomingMessages(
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

private fun decideAnchorDirection(
    previous: ListItem?,
    current: ListItem
): AnchorDirection? {
    val isAnchorEnabled = previous.let { prev ->
        current.let { curr ->
            when {
                curr is ListItem.MessageListItem -> {
                    if(curr.message.owner is OwnerMetadata.Person) {
                        when {
                            prev !is ListItem.MessageListItem -> true
                            prev.message.owner !is OwnerMetadata.Person -> true
                            else -> {
                                val prevOwnerClass = prev.message.owner::class
                                val currOwnerClass = curr.message.owner::class

                                prevOwnerClass != currOwnerClass
                            }
                        }
                    } else false
                }
                else -> false
            }
        }
    }

    return if(isAnchorEnabled) {
        val owner = (current as ListItem.MessageListItem).message.owner
        when(owner) {
            is OwnerMetadata.Person.Other -> AnchorDirection.LEFT
            is OwnerMetadata.Person.You -> AnchorDirection.RIGHT
            else -> null
        }
    } else null
}

private fun decideContentType(item: ListItem): LazyItemContentType {
    return when(item) {
        is ListItem.MessageListItem -> {
            when(item.message.content) {
                is ImageMessage -> LazyItemContentType.MESSAGE_IMAGE
                is SystemMessage -> LazyItemContentType.MESSAGE_SYSTEM
                is TextMessage -> LazyItemContentType.MESSAGE_TEXT
                is VoiceMessage -> LazyItemContentType.MESSAGE_VOICE
                is VideoMessage, is GifMessage, is StickerMessage -> LazyItemContentType.MESSAGE_VISUAL_MEDIA
                is AudioMessage, is DocumentMessage -> LazyItemContentType.MESSAGE_FILE
                is CallMessage, is ContactMessage, is LocationMessage, is PollMessage ->
                    LazyItemContentType.MESSAGE_CARD
            }
        }
        is ListItem.Separator.Combined -> LazyItemContentType.SEPARATOR_COMBINED
        is ListItem.Separator.DateSeparator -> LazyItemContentType.SEPARATOR_DATE
        is ListItem.Separator.UnreadMessagesSeparator -> LazyItemContentType.SEPARATOR_UNREAD_MESSAGES
    }
}

private enum class LazyItemContentType {
    SEPARATOR_COMBINED,
    SEPARATOR_DATE,
    SEPARATOR_UNREAD_MESSAGES,
    MESSAGE_SYSTEM,
    MESSAGE_TEXT,
    MESSAGE_IMAGE,
    MESSAGE_VOICE,
    MESSAGE_VISUAL_MEDIA,
    MESSAGE_FILE,
    MESSAGE_CARD,
}
