package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.EditingMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.SelectionActions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallType
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScreenContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.ChatInputBar
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.ChatInputUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.MessagesList
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ConversationUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ParticipantInfoUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingSendState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.ChatTopAppBar
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.SelectionTopBar
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.WithPreviewMediaDownload
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Instant

/** Selection mode of the top bar: how many messages are selected and whether one can be replied to. */
internal data class SelectionPreview(val count: Int, val actions: SelectionActions)

/**
 * Everything the conversation screen shows for one state: the top bar ([conversation] or a
 * [selection]), the messages (newest first, as the list is reversed), and the composer.
 */
internal data class ConversationScreenState(
    val conversation: ConversationUiItem?,
    val items: List<ListItem> = emptyList(),
    val pending: List<PendingMessageUiItem> = emptyList(),
    val selection: SelectionPreview? = null,
    val selectedIds: Set<String> = emptySet(),
    val input: ChatInputUiState = ChatInputUiState(),
    val draft: String = "",
    val downloads: MediaDownloadStatus = MediaDownloadStatus.NotDownloaded,
)

/** Sample conversations for the screen previews. */
private object ConversationScreenPreviewData {
    private val epoch = Instant.fromEpochMilliseconds(1_700_000_000_000)

    val direct = ConversationUiItem.Direct("c1", ChatPreview.aliceUser)
    val directLastSeen = ConversationUiItem.Direct("c2", ChatPreview.bobUser)
    val group = ConversationUiItem.Group(
        conversationId = "c3",
        title = "Weekend trip",
        avatarUrl = null,
        createdAt = epoch,
        participants = listOf(
            ParticipantInfoUiItem(ChatPreview.aliceUser, epoch, GroupParticipantType.ADMIN),
            ParticipantInfoUiItem(ChatPreview.bobUser, epoch, GroupParticipantType.MEMBER),
        )
    )

    private fun msg(id: String, content: MessageContent, owner: OwnerMetadata, replyTo: String? = null, likes: Int = 0) =
        ListItem.MessageListItem(ChatPreview.message(content, owner, id = id, replyTo = replyTo, reactions = ChatPreview.likes(likes)))

    private fun text(id: String, text: String, owner: OwnerMetadata, replyTo: String? = null, likes: Int = 0) =
        msg(id, TextMessage(text), owner, replyTo, likes)

    private val you = ChatPreview.you(OwnerMetadata.MessageReceiverStatus.READ)
    private val alice = ChatPreview.other(OwnerMetadata.MessageReadStatus.READ)
    private val aliceUnread = ChatPreview.other(OwnerMetadata.MessageReadStatus.UNREAD)
    private val bob = ChatPreview.other(OwnerMetadata.MessageReadStatus.READ, sender = ChatPreview.bob)

    /** A short one-to-one chat, all read. */
    val chat: List<ListItem> = listOf(
        text("m6", "See you there 👋", ChatPreview.you(OwnerMetadata.MessageReceiverStatus.RECEIVED)),
        text("m5", "Perfect, 5 it is", alice, likes = 1),
        text("m4", "Shall we meet at 5?", you, replyTo = "m2"),
        msg("m3", ImageMessage(listOf(ChatPreview.media("m3_image")), "The view from the top"), alice),
        text("m2", "Are we still on for the hike?", alice),
        ListItem.Separator.DateSeparator("Today"),
        text("m1", "Good morning!", you),
        ListItem.Separator.DateSeparator("Yesterday"),
    )

    /** New messages arrived since the chat was last opened. */
    val withUnread: List<ListItem> = listOf(
        text("u3", "Which one is it?", aliceUnread),
        text("u2", "I found two places", aliceUnread),
        ListItem.Separator.Combined(
            listOf(ListItem.Separator.DateSeparator("Today"), ListItem.Separator.UnreadMessagesSeparator(2))
        ),
        text("u1", ChatPreview.longText, you),
        ListItem.Separator.DateSeparator("Yesterday"),
    )

    /** A group chat with every kind of media and a call. */
    val groupMedia: List<ListItem> = listOf(
        msg("g7", VoiceMessage(ChatPreview.media("g7_voice", "audio/mp4", 120_000), 14, List(40) { (it * 37) % 100 }), you),
        msg("g6", DocumentMessage(ChatPreview.media("g6_doc", "application/pdf", 1_800_000), "Itinerary.pdf", 1_800_000, "application/pdf"), bob),
        msg("g5", VideoMessage(ChatPreview.media("g5_video", "video/mp4", 9_000_000), "Drive up", 42), alice, likes = 3),
        msg("g4", ImageMessage(List(3) { ChatPreview.media("g4_image_$it") }, null), bob),
        msg("g3", CallMessage(CallType.MISSED_AUDIO, 0), alice),
        text("g2", "Packing list is in the doc", bob),
        text("g1", "Who's driving?", alice),
        ListItem.Separator.DateSeparator("Today"),
    )

    fun pending(id: String, state: PendingSendState, content: MessageContent = TextMessage("Unsent: $id")) = PendingMessageUiItem(
        outboxId = id,
        message = ChatPreview.message(content, ChatPreview.you(OwnerMetadata.MessageReceiverStatus.PENDING), id = "pending_$id"),
        state = state
    )

    val replyTarget = ChatPreview.message(TextMessage("Are we still on for the hike?"), id = "m2")
}

/** Every state of the conversation screen. */
internal class ConversationScreenStates : ScreenPreviewParameterProvider<ConversationScreenState>() {
    private val data = ConversationScreenPreviewData

    override val cases = listOf(
//        "Loading" shows ConversationScreenState(conversation = null),
//        "New conversation, no messages" shows ConversationScreenState(data.direct),
//        "Chat, contact online" shows ConversationScreenState(data.direct, data.chat),
        "Unread messages, last seen" shows ConversationScreenState(data.directLastSeen, data.withUnread),
//        "Group with media, not downloaded" shows ConversationScreenState(data.group, data.groupMedia),
//        "Group with media, downloading" shows ConversationScreenState(data.group, data.groupMedia, downloads = MediaDownloadStatus.Downloading(0.4f)),
//        "Group with media, downloaded" shows ConversationScreenState(
//            data.group, data.groupMedia, downloads = MediaDownloadStatus.Downloaded("/media/preview/file")
//        ),
//        "Group with media, downloads failed" shows ConversationScreenState(
//            data.group, data.groupMedia, downloads = MediaDownloadStatus.Failed("HTTP 404")
//        ),
//        "Selecting one message" shows ConversationScreenState(
//            data.direct, data.chat, selection = SelectionPreview(1, SelectionActions(canReply = true, canStar = true)), selectedIds = setOf("m5")
//        ),
//        "Selecting your message" shows ConversationScreenState(
//            data.direct, data.chat,
//            selection = SelectionPreview(1, SelectionActions(canReply = true, canEdit = true, canStar = true, canDeleteForEveryone = true, canDeleteForMe = true)),
//            selectedIds = setOf("m5")
//        ),
//        "Editing a message" shows ConversationScreenState(
//            data.direct, data.chat,
//            input = ChatInputUiState(hasDraftText = true, editing = EditingMessage("c1", "m5", 5, ChatPreview.shortText)),
//            draft = "On my way, 10 minutes"
//        ),
//        "Message action failed" shows ConversationScreenState(
//            data.direct, data.chat, input = ChatInputUiState(error = "That message can't be changed anymore.")
//        ),
//        "Selecting several messages" shows ConversationScreenState(
//            data.direct, data.chat, selection = SelectionPreview(3, SelectionActions(canStar = true, canDeleteForEveryone = true, canDeleteForMe = true)), selectedIds = setOf("m5", "m4", "m2")
//        ),
//        "Messages waiting to send" shows ConversationScreenState(
//            data.direct, data.chat,
//            pending = listOf(
//                data.pending("1", PendingSendState.Failed),
//                data.pending("2", PendingSendState.WaitingForEarlier),
//                data.pending("3", PendingSendState.Uploading(60), ImageMessage(listOf(ChatPreview.media("p3_image")), null)),
//                data.pending("4", PendingSendState.Sending),
//            )
//        ),
//        "Typing a message" shows ConversationScreenState(
//            data.direct, data.chat, input = ChatInputUiState(hasDraftText = true), draft = "On my way, 10 minutes"
//        ),
//        "Replying to a message" shows ConversationScreenState(
//            data.direct, data.chat, input = ChatInputUiState(hasDraftText = true, replyTo = data.replyTarget), draft = "Yes!"
//        ),
//        "Sending" shows ConversationScreenState(
//            data.direct, data.chat, input = ChatInputUiState(hasDraftText = true, isSending = true), draft = "Sending this"
//        ),
//        "Could not send" shows ConversationScreenState(
//            data.direct, data.chat,
//            input = ChatInputUiState(hasDraftText = true, error = "The message could not be queued."), draft = "Try again"
//        ),
    )
}

@Preview
@Composable
private fun ConversationScreenPreview(
    @PreviewParameter(ConversationScreenStates::class) case: ScreenPreviewCase<ConversationScreenState>,
) = ConversationScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun ConversationScreenPreviewBody(case: ScreenPreviewCase<ConversationScreenState>) {
    ScreenPreview(case) { screen ->
        WithPreviewMediaDownload(screen.downloads) {
            ConversationScreenContent(
                topBar = {
                    val selection = screen.selection
                    if (selection != null) {
                        SelectionTopBar(selection.count, selection.actions, onClose = {}, onReply = {})
                    } else {
                        ChatTopAppBar(screen.conversation)
                    }
                },
                inputBar = {
                    ChatInputBar(
                        state = screen.input,
                        draft = rememberTextFieldState(screen.draft),
                        onSendText = {},
                        onPickImages = {},
                        onPickDocument = {},
                        onClearReply = {},
                        onJumpToReply = {},
                        onDismissError = {},
                        onVoiceRecorded = { _, _, _ -> },
                        onRecordingFailed = {},
                    )
                },
                messages = { modifier ->
                    MessagesList(
                        messages = flowOf(PagingData.from(screen.items)).collectAsLazyPagingItems(),
                        pending = screen.pending,
                        selectedIds = screen.selectedIds,
                        modifier = modifier,
                    )
                },
            )
        }
    }
}
