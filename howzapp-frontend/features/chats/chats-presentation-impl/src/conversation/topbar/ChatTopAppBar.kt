package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import com.techullurgy.howzapp.core.presentation.animation.SharedElementKeys
import com.techullurgy.howzapp.core.presentation.animation.bouncyClickable
import com.techullurgy.howzapp.core.presentation.animation.sharedBoundsOrSelf
import com.techullurgy.howzapp.core.presentation.animation.sharedElementOrSelf
import com.techullurgy.howzapp.core.presentation.effects.glass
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
    modifier: Modifier = Modifier,
    /** Tapping a group's photo or name (opens its info); not used for direct chats. */
    onHeaderClick: () -> Unit = {},
    /** The overflow menu's "Starred messages". */
    onOpenStarredMessages: () -> Unit = {},
) {
    var menuOpen by remember { mutableStateOf(false) }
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

    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .glass(shape = AppThemeProvider.shapes.card, fill = colors.topBarBackgroundColor)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val headerClick = if (conversation is ConversationUiItem.Group) {
            Modifier.testTag("chat_header").clickable(onClick = onHeaderClick)
        } else {
            Modifier
        }

        // ProfilePicture: flies in from the conversation list's card.
        HeaderProfilePicture(
            title = title,
            pictureUrl = profilePicture,
            isOnline = isOnline,
            modifier = Modifier
                .sharedElementOrSelf(SharedElementKeys.conversationAvatar(conversation.conversationId))
                .size(48.dp)
                .then(headerClick)
        )

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f).then(headerClick)
        ) {
            AppText(
                title,
                style = AppThemeProvider.typography.title.copy(fontSize = 18.sp),
                maxLines = 1,
                modifier = Modifier.sharedBoundsOrSelf(SharedElementKeys.conversationTitle(conversation.conversationId)),
            )
            // "Online" / "typing..." / last seen swap with a little slide.
            AnimatedContent(
                targetState = subtitleText,
                transitionSpec = {
                    (slideInVertically(motion.spatial()) { it } + fadeIn(motion.effects())) togetherWith
                        (slideOutVertically(motion.spatial()) { -it } + fadeOut(motion.effects()))
                },
                label = "chatSubtitle",
            ) { subtitle ->
                if (subtitle == null) return@AnimatedContent
                val canMarquee = onlineStatus is OnlineStatus.LastSeen
                AppText(
                    text = subtitle,
                    style = AppThemeProvider.typography.caption.copy(
                        color = if (isOnline) colors.onlineIndicatorColor else colors.mutedContentColor,
                        fontSize = 13.sp,
                    ),
                    maxLines = 1,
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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeaderAction(videocam, null) {}
            HeaderAction(call, null) {}

            Box {
                HeaderAction(more_vert, "More options", Modifier.testTag("chat_menu")) { menuOpen = true }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    shape = AppThemeProvider.shapes.card,
                ) {
                    if (conversation is ConversationUiItem.Group) {
                        DropdownMenuItem(text = { AppText("Group info") }, onClick = { menuOpen = false; onHeaderClick() })
                    }
                    DropdownMenuItem(
                        text = { AppText("Starred messages") },
                        onClick = { menuOpen = false; onOpenStarredMessages() },
                        modifier = Modifier.testTag("menu_starred"),
                    )
                }
            }
        }
    }
}

/** A round, tinted icon button of the header that squishes when pressed. */
@Composable
private fun HeaderAction(icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(AppThemeProvider.shapes.button)
            .background(AppThemeProvider.colors.primaryColor.copy(alpha = 0.12f))
            .bouncyClickable(onClick = onClick),
    ) {
        AppIcon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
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
