package com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTextField
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupLimits
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.group.GroupPhotoPicker
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.PickableContactUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.SelectedMembersRow

/** The second step of a new group: photo, name (with a length counter) and the picked members. */
@Composable
internal fun NewGroupDetails(
    title: TextFieldState,
    iconFile: String?,
    members: List<PickableContactUi>,
    enabled: Boolean,
    error: String?,
    onPickIcon: () -> Unit,
    onRemoveMember: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val length = title.text.trim().length
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 24.dp),
    ) {
        GroupPhotoPicker(photoUrl = iconFile, name = title.text.toString().ifBlank { null }, onPick = if (enabled) onPickIcon else null)
        AppTextField(
            state = title,
            label = "Group name",
            placeholder = "Name the group",
            enabled = enabled,
            error = if (length > GroupLimits.MAX_TITLE_LENGTH) "At most ${GroupLimits.MAX_TITLE_LENGTH} characters" else null,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).testTag("group_name"),
        )
        AppText(
            "$length/${GroupLimits.MAX_TITLE_LENGTH}",
            style = TextStyle(fontSize = 12.sp, textAlign = TextAlign.End, color = LocalContentColor.current.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
        error?.let {
            AppText(it, style = TextStyle(color = AppThemeProvider.colors.errorColor), modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
        }
        AppText(
            "Members: ${members.size}",
            style = TextStyle(color = LocalContentColor.current.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
        SelectedMembersRow(members, onRemove = onRemoveMember, modifier = Modifier.fillMaxWidth())
    }
}

private data class NewGroupDetailsPreviewState(
    val title: String,
    val icon: String? = null,
    val error: String? = null,
    val enabled: Boolean = true,
    val dark: Boolean = false,
)

private class NewGroupDetailsPreviewProvider : PreviewParameterProvider<NewGroupDetailsPreviewState> {
    override val values = sequenceOf(
        NewGroupDetailsPreviewState(""),
        NewGroupDetailsPreviewState("Weekend trip", icon = "https://example.com/group.jpg"),
        NewGroupDetailsPreviewState("x".repeat(GroupLimits.MAX_TITLE_LENGTH + 5)),
        NewGroupDetailsPreviewState("Weekend trip", error = "No connection. Nothing was changed."),
        NewGroupDetailsPreviewState("Weekend trip", enabled = false),
        NewGroupDetailsPreviewState("Weekend trip", dark = true),
    )
}

@Preview
@Composable
private fun NewGroupDetailsPreview(@PreviewParameter(NewGroupDetailsPreviewProvider::class) state: NewGroupDetailsPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        NewGroupDetails(
            title = rememberTextFieldState(state.title),
            iconFile = state.icon,
            members = listOf(
                PickableContactUi("alice", "Alice", "+1", "https://example.com/alice.jpg", isSelected = true),
                PickableContactUi("bob", "Bob", "+2", null, isSelected = true),
            ),
            enabled = state.enabled,
            error = state.error,
            onPickIcon = {},
            onRemoveMember = {},
        )
    }
}
