package com.techullurgy.howzapp.feature.chats.presentation.impl.groupinfo.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.edit
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.group.GroupPhotoPicker

/** Photo, name and "Group · N members"; admins get the camera badge and a pencil to rename. */
@Composable
internal fun GroupInfoHeader(
    title: String,
    avatarUrl: String?,
    memberCount: Int,
    canEdit: Boolean,
    isUploadingPhoto: Boolean,
    onPickPhoto: () -> Unit,
    onRename: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 24.dp),
    ) {
        GroupPhotoPicker(
            photoUrl = avatarUrl,
            name = title,
            onPick = if (canEdit) onPickPhoto else null,
            isUploading = isUploadingPhoto,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = if (canEdit) Modifier.testTag("rename").clickable(onClick = onRename) else Modifier,
        ) {
            AppText(title, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center))
            if (canEdit) AppIcon(edit, contentDescription = "Rename group", modifier = Modifier.size(20.dp))
        }
        AppText(
            if (memberCount == 1) "Group · 1 member" else "Group · $memberCount members",
            style = TextStyle(color = LocalContentColor.current.copy(alpha = 0.6f)),
        )
    }
}

private data class HeaderPreviewState(val title: String, val url: String?, val admin: Boolean, val uploading: Boolean = false, val dark: Boolean = false)

private class HeaderPreviewProvider : PreviewParameterProvider<HeaderPreviewState> {
    override val values = sequenceOf(
        HeaderPreviewState("Weekend trip", "https://example.com/group.jpg", admin = true),
        HeaderPreviewState("Weekend trip", null, admin = false),
        HeaderPreviewState("Weekend trip", "https://example.com/group.jpg", admin = true, uploading = true),
        HeaderPreviewState("A group name long enough to need a second line on a phone", null, admin = true),
        HeaderPreviewState("Weekend trip", null, admin = true, dark = true),
    )
}

@Preview
@Composable
private fun GroupInfoHeaderPreview(@PreviewParameter(HeaderPreviewProvider::class) state: HeaderPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        GroupInfoHeader(state.title, state.url, memberCount = 5, canEdit = state.admin, isUploadingPhoto = state.uploading, onPickPhoto = {}, onRename = {})
    }
}
