package com.techullurgy.howzapp.feature.chats.presentation.impl.preview

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReactionEmojis
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import kotlin.time.Instant
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.LocalMediaDownloads
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadBinding
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.AnchorDirection
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.MessageContainer
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.SenderUi

/** Sample data shared by the `@Preview`s of the conversation components. Used by previews only. */
internal object ChatPreview {
    const val CONVERSATION_ID = "preview_conversation"

    val me = SenderUi(userId = "me", name = "You", color = "", profileUrl = null)
    val alice = SenderUi(userId = "alice", name = "Alice", color = "", profileUrl = "https://example.com/alice.jpg")
    val bob = SenderUi(userId = "bob", name = "Bob", color = "", profileUrl = null)

    val aliceUser = User(UserId("alice"), "https://example.com/alice.jpg", UserExistType.CONTACT, "+91 90000 00001", "Alice", UserOnlineStatus.Online)
    val bobUser = User(UserId("bob"), null, UserExistType.CONTACT, "+91 90000 00002", "Bob", UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(1_700_000_000_000)))

    const val shortText = "On my way!"
    const val longText = "Here is a longer message that wraps over several lines, so the bubble, its padding " +
        "and the line breaks can be checked at a glance. 🚀"

    fun you(status: OwnerMetadata.MessageReceiverStatus = OwnerMetadata.MessageReceiverStatus.READ) =
        OwnerMetadata.Person.You(me, status)

    fun other(
        readStatus: OwnerMetadata.MessageReadStatus = OwnerMetadata.MessageReadStatus.READ,
        sender: SenderUi = alice,
    ) = OwnerMetadata.Person.Other(sender, readStatus)

    fun media(
        id: String = "media_1",
        mimeType: String = "image/jpeg",
        sizeBytes: Long = 2_400_000,
        thumbnailUrl: String? = null,
    ) = Media(
        id = MediaId(id),
        url = "https://example.com/$id",
        thumbnailUrl = thumbnailUrl,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        width = 800,
        height = 600
    )

    /** [count] likes from different people. */
    fun likes(count: Int): List<MessageReaction> = List(count) {
        MessageReaction(MessageReactionEmojis.LIKE, UserId("liker_$it"), Instant.fromEpochMilliseconds(1_700_000_000_000L))
    }

    fun message(
        content: MessageContent,
        owner: OwnerMetadata = other(),
        id: String = "message_1",
        replyTo: String? = null,
        edited: Boolean = false,
        deleted: Boolean = false,
        starred: Boolean = false,
        forwarded: Boolean = false,
        reactions: List<MessageReaction> = emptyList(),
    ) = MessageUiItem(
        id = id,
        conversationId = CONVERSATION_ID,
        seqNo = 1,
        owner = owner,
        content = content,
        timestamp = Instant.fromEpochMilliseconds(1_700_000_000_000),
        reactions = reactions,
        replyTo = replyTo,
        forwarded = forwarded,
        edited = edited,
        starred = starred,
        deleted = deleted
    )

    /** Every download state a media component can be in. */
    val downloadStatuses: List<MediaDownloadStatus> = listOf(
        MediaDownloadStatus.NotDownloaded,
        MediaDownloadStatus.Queued,
        MediaDownloadStatus.Downloading(0.4f),
        MediaDownloadStatus.Downloading(null),
        MediaDownloadStatus.Failed("HTTP 404"),
        MediaDownloadStatus.Downloaded("/media/preview/file"),
        MediaDownloadStatus.Unsupported,
    )
}

/** Makes every media component below show [status] as its download state, with no ViewModel or Koin. */
@Composable
internal fun WithPreviewMediaDownload(status: MediaDownloadStatus, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalMediaDownloads provides { _, _ -> MediaDownloadBinding(status) {} },
        content = content
    )
}

/** A message bubble around [content], as the conversation draws it, for components that assume one. */
@Composable
internal fun PreviewBubble(
    owner: OwnerMetadata,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    MessageContainer(
        item = ChatPreview.message(content = TextMessage(""), owner = owner),
        direction = if (owner is OwnerMetadata.Person.You) AnchorDirection.RIGHT else AnchorDirection.LEFT,
        modifier = modifier.widthIn(max = 260.dp)
    ) { content() }
}
