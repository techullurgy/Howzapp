package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalFlexBoxApi
import androidx.compose.foundation.layout.FlexAlignItems
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexJustifyContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.core.presentation.animation.staggeredEntrance
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.PersonMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.PersonMessageRow
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.SystemBannerItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.SystemMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.separator.CombinedSeparatorItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.separator.DateSeparatorItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.separator.UnreadMessagesSeparatorItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingSendState
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload
import kotlinx.coroutines.flow.flowOf

/**
 * Sent messages (paged, newest first) with unsent ones below them. Whole-message gestures (tap,
 * long-press, swipe to reply) and the unsent messages' retry/delete are sent as [MessageEvent]s to
 * [LocalMessageEvents]; what they do (e.g. long-press selects) is decided by its handler.
 */
@OptIn(ExperimentalFlexBoxApi::class)
@Composable
internal fun MessagesList(
    messages: LazyPagingItems<ListItem>,
    modifier: Modifier = Modifier,
    pending: List<PendingMessageUiItem> = emptyList(),
    selectedIds: Set<String> = emptySet(),
    onIncomingMessagesSeen: (upToSeqNo: Long) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
) {
    ReportSeenIncomingMessages(listState, messages, pendingCount = pending.size, onIncomingMessagesSeen)

    val selectionMode = selectedIds.isNotEmpty()
    val onEvent = LocalMessageEvents.current
    val motion = AppThemeProvider.motion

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
            Column(Modifier.animateItem(placementSpec = motion.spatial()).staggeredEntrance(0).fillMaxWidth().padding(bottom = 2.dp)) {
                PersonMessageItem(
                    message = item.message,
                    anchorDirection = null,
                    modifier = Modifier.align(Alignment.End).padding(start = 40.dp)
                )
                PendingStatusRow(
                    item = item,
                    onRetry = { onEvent(MessageEvent.RetryPendingClicked(item.outboxId)) },
                    onDelete = { onEvent(MessageEvent.DeletePendingClicked(item.outboxId)) },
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
                // New messages rise in (the visible ones cascade up from the composer when the chat opens) and
                // the others glide up to make room.
                modifier = Modifier
                    .animateItem(placementSpec = motion.spatial())
                    .staggeredEntrance(index)
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
            ) {
                when(current) {
                    is ListItem.MessageListItem -> {
                        val message = current.message
                        when(val owner = message.owner) {
                            is OwnerMetadata.Person -> SelectableMessage(
                                selected = message.id in selectedIds,
                                onTap = { onEvent(MessageEvent.Tapped(message)) },
                                onLongPress = { onEvent(MessageEvent.LongPressed(message)) },
                                onDoubleTap = { onEvent(MessageEvent.DoubleTapped(message)) }
                            ) {
                                // Swipe is off while selecting: taps toggle selection then.
                                SwipeToReply(
                                    onReply = { onEvent(MessageEvent.SwipedToReply(message)) },
                                    enabled = !selectionMode
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        PersonMessageRow(message, owner, anchorDirection)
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

private data class MessagesListPreviewState(
    val items: List<ListItem>,
    val pending: List<PendingMessageUiItem> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
)

private object MessagesListPreviewData {
    // Newest first: the list is drawn with a reversed layout.
    private fun text(id: String, text: String, owner: OwnerMetadata) =
        ListItem.MessageListItem(ChatPreview.message(TextMessage(text), owner, id = id))

    val conversation: List<ListItem> = listOf(
        text("m5", "See you there", ChatPreview.you(OwnerMetadata.MessageReceiverStatus.READ)),
        text("m4", "Which one is it?", ChatPreview.other(OwnerMetadata.MessageReadStatus.UNREAD)),
        text("m3", "I found a place", ChatPreview.other(OwnerMetadata.MessageReadStatus.UNREAD)),
        ListItem.MessageListItem(
            ChatPreview.message(
                ImageMessage(listOf(ChatPreview.media("m2_image")), "The view"),
                ChatPreview.other(OwnerMetadata.MessageReadStatus.READ),
                id = "m2"
            )
        ),
        text("m1", "Good morning!", ChatPreview.you(OwnerMetadata.MessageReceiverStatus.READ)),
        ListItem.Separator.DateSeparator("Yesterday"),
    )

    val withUnreadSeparator: List<ListItem> = listOf(
        text("m4", "Which one is it?", ChatPreview.other(OwnerMetadata.MessageReadStatus.UNREAD)),
        text("m3", "I found a place", ChatPreview.other(OwnerMetadata.MessageReadStatus.UNREAD)),
        ListItem.Separator.Combined(
            listOf(ListItem.Separator.DateSeparator("Today"), ListItem.Separator.UnreadMessagesSeparator(2))
        ),
        text("m2", "Good morning!", ChatPreview.you(OwnerMetadata.MessageReceiverStatus.READ)),
    )

    fun pending(id: String, state: PendingSendState) = PendingMessageUiItem(
        outboxId = id,
        message = ChatPreview.message(
            TextMessage("Unsent: $id"),
            ChatPreview.you(OwnerMetadata.MessageReceiverStatus.PENDING),
            id = "pending_$id"
        ),
        state = state
    )
}

private class MessagesListPreviewProvider : PreviewParameterProvider<MessagesListPreviewState> {
    override val values = sequenceOf(
        MessagesListPreviewState(MessagesListPreviewData.conversation),
        MessagesListPreviewState(MessagesListPreviewData.withUnreadSeparator),
        MessagesListPreviewState(MessagesListPreviewData.conversation, selectedIds = setOf("m4", "m1")),
        MessagesListPreviewState(
            MessagesListPreviewData.conversation,
            pending = listOf(
                MessagesListPreviewData.pending("1", PendingSendState.Failed),
                MessagesListPreviewData.pending("2", PendingSendState.WaitingForEarlier),
                MessagesListPreviewData.pending("3", PendingSendState.Uploading(60)),
            )
        ),
        MessagesListPreviewState(emptyList()),
    )
}

@Preview
@Composable
private fun MessagesListPreview(@PreviewParameter(MessagesListPreviewProvider::class) state: MessagesListPreviewState) {
    AppPreview {
        WithPreviewMediaDownload(MediaDownloadStatus.Unsupported) {
            MessagesList(
                messages = flowOf(PagingData.from(state.items)).collectAsLazyPagingItems(),
                pending = state.pending,
                selectedIds = state.selectedIds,
                modifier = Modifier.height(480.dp)
            )
        }
    }
}
