package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.call
import com.techullurgy.howzapp.core.presentation.theme.icons.more_vert
import com.techullurgy.howzapp.core.presentation.theme.icons.videocam
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatLastSeen
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ConversationUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OnlineStatus
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ParticipantInfoUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import kotlin.time.Instant

@Composable
internal fun ChatTopAppBar(
    conversation: ConversationUiItem?,
    modifier: Modifier = Modifier
) {
    if(conversation == null) return

    val transientOnlineStatus: OnlineStatus? = null
    val (title, profilePicture, onlineStatus) = provideTopBarData(conversation, transientOnlineStatus)

    val isOnline = onlineStatus == OnlineStatus.Online

    val subtitleText = when(onlineStatus) {
        is OnlineStatus.LastSeen -> formatLastSeen(onlineStatus.instant)
        OnlineStatus.None -> null
        OnlineStatus.Online -> "Online"
        OnlineStatus.RecordingAudio -> "Recording audio..."
        OnlineStatus.Typing -> "typing..."
    }

    Box(
        modifier = modifier
            .background(AppThemeProvider.colors.topBarBackgroundColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ProfilePicture
            HeaderProfilePicture(
                pictureUrl = profilePicture,
                isOnline = isOnline,
                modifier = Modifier
                    .size(60.dp)
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                AppText(title, style = TextStyle(fontWeight = FontWeight.Bold))
                subtitleText?.let { subtitle ->
                    val canMarquee = onlineStatus is OnlineStatus.LastSeen
                    AppText(
                        text = subtitle,
                        style = TextStyle(fontSize = 14.sp),
                        modifier = Modifier
                            .then(
                                if(canMarquee) {
                                    Modifier
                                        .basicMarquee(
                                            iterations = 1,
                                            animationMode = MarqueeAnimationMode.Immediately,
                                            velocity = 40.dp
                                        )
                                } else Modifier
                            )
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                AppIcon(
                    imageVector = videocam,
                    contentDescription = null,
                )

                AppIcon(
                    imageVector = call,
                    contentDescription = null,
                )

                AppIcon(
                    imageVector = more_vert,
                    contentDescription = null,
                )
            }
        }
    }
}

private fun provideTopBarData(
    conversation: ConversationUiItem,
    onlineStatus: OnlineStatus? // Typing, RecordingAudio
): TopBarData {
    return when(conversation) {
        is ConversationUiItem.Direct -> TopBarData(
            title = conversation.to.displayName,
            profilePicture = conversation.to.profileUrl,
            onlineStatus = onlineStatus
                ?: when(val userOnlineStatus = conversation.to.onlineStatus) {
                    is UserOnlineStatus.LastSeen -> OnlineStatus.LastSeen(userOnlineStatus.lastSeenAt)
                    UserOnlineStatus.None -> OnlineStatus.None
                    UserOnlineStatus.Online -> OnlineStatus.Online
                }
        )
        is ConversationUiItem.Group -> TopBarData(
            title = conversation.title,
            profilePicture = conversation.avatarUrl,
            onlineStatus = onlineStatus ?: OnlineStatus.None
        )
    }
}

private data class TopBarData(
    val title: String,
    val profilePicture: String?,
    val onlineStatus: OnlineStatus
)

private class ChatTopBarPreviewProvider : PreviewParameterProvider<ConversationUiItem?> {
    private val epoch = Instant.fromEpochMilliseconds(1_700_000_000_000)

    override val values = sequenceOf(
        ConversationUiItem.Direct("c1", ChatPreview.aliceUser),
        ConversationUiItem.Direct("c1", ChatPreview.bobUser),
        ConversationUiItem.Direct("c1", ChatPreview.bobUser.copy(onlineStatus = UserOnlineStatus.None, name = null)),
        ConversationUiItem.Group(
            conversationId = "c2",
            title = "Weekend trip",
            avatarUrl = null,
            createdAt = epoch,
            participants = listOf(
                ParticipantInfoUiItem(ChatPreview.aliceUser, epoch, GroupParticipantType.ADMIN),
                ParticipantInfoUiItem(ChatPreview.bobUser, epoch, GroupParticipantType.MEMBER),
            )
        ),
        null, // not loaded yet
    )
}

@Preview
@Composable
private fun ChatTopAppBarPreview(@PreviewParameter(ChatTopBarPreviewProvider::class) conversation: ConversationUiItem?) {
    AppPreview { ChatTopAppBar(conversation) }
}
