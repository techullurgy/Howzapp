package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.GroupMemberUi

/** One member: photo, name, number and a "Group admin" tag. [onClick] null makes the row inert. */
@Composable
internal fun GroupMemberRow(
    member: GroupMemberUi,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .testTag("member_${member.userId}")
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        AppAvatar(url = member.avatarUrl, name = member.name, size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            AppText(member.name, style = TextStyle(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            member.phone?.takeIf { !member.isMe }?.let {
                AppText(it, style = TextStyle(fontSize = 13.sp, color = LocalContentColor.current.copy(alpha = 0.6f)), maxLines = 1)
            }
        }
        if (member.isAdmin) {
            AppText(
                "Group admin",
                style = TextStyle(fontSize = 12.sp, color = AppThemeProvider.colors.onlineIndicatorColor),
                modifier = Modifier
                    .border(1.dp, AppThemeProvider.colors.onlineIndicatorColor, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

private data class MemberRowPreviewState(val member: GroupMemberUi, val dark: Boolean = false)

private class MemberRowPreviewProvider : PreviewParameterProvider<MemberRowPreviewState> {
    private val alice = GroupMemberUi("alice", "Alice", "+91 90000 00001", "https://example.com/alice.jpg", isAdmin = false, isMe = false)
    override val values = sequenceOf(
        MemberRowPreviewState(alice),
        MemberRowPreviewState(alice.copy(isAdmin = true)),
        MemberRowPreviewState(alice.copy(name = "You", isMe = true, isAdmin = true)),
        MemberRowPreviewState(alice.copy(name = "u-unknown", phone = null, avatarUrl = null)),
        MemberRowPreviewState(alice.copy(isAdmin = true), dark = true),
    )
}

@Preview
@Composable
private fun GroupMemberRowPreview(@PreviewParameter(MemberRowPreviewProvider::class) state: MemberRowPreviewState) {
    AppPreview(isDarkTheme = state.dark) { GroupMemberRow(state.member, onClick = {}) }
}
