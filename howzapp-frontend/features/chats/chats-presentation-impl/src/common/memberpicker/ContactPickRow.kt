package com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.check_mark

/** One contact in a member picker: tap to pick or unpick; a tick on the photo shows it is picked. */
@Composable
internal fun ContactPickRow(
    contact: PickableContactUi,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pick_${contact.userId}")
            .toggleable(
                value = contact.isSelected,
                enabled = !contact.isAlreadyMember,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            )
            .alpha(if (contact.isAlreadyMember) 0.5f else 1f)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box {
            AppAvatar(url = contact.avatarUrl, name = contact.name, size = 44.dp)
            if (contact.isSelected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .background(AppThemeProvider.colors.onlineIndicatorColor, CircleShape),
                ) {
                    AppIcon(check_mark, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            AppText(contact.name, style = TextStyle(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            AppText(
                if (contact.isAlreadyMember) "Already in the group" else contact.phone,
                style = TextStyle(fontSize = 13.sp, color = LocalContentColor.current.copy(alpha = 0.6f)),
                maxLines = 1,
            )
        }
    }
}

private data class ContactPickRowPreviewState(val contact: PickableContactUi, val dark: Boolean = false)

private class ContactPickRowPreviewProvider : PreviewParameterProvider<ContactPickRowPreviewState> {
    private val alice = PickableContactUi("alice", "Alice", "+91 90000 00001", "https://example.com/alice.jpg")
    override val values = sequenceOf(
        ContactPickRowPreviewState(alice),
        ContactPickRowPreviewState(alice.copy(isSelected = true)),
        ContactPickRowPreviewState(alice.copy(isAlreadyMember = true)),
        ContactPickRowPreviewState(alice.copy(avatarUrl = null, name = "A contact with a very long name that does not fit")),
        ContactPickRowPreviewState(alice.copy(isSelected = true), dark = true),
    )
}

@Preview
@Composable
private fun ContactPickRowPreview(@PreviewParameter(ContactPickRowPreviewProvider::class) state: ContactPickRowPreviewState) {
    AppPreview(isDarkTheme = state.dark) { ContactPickRow(state.contact, onToggle = {}) }
}
