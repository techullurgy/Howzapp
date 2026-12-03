package com.techullurgy.howzapp.feature.profile.presentation.impl.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.photo_camera
import com.techullurgy.howzapp.feature.profile.presentation.impl.preview.ProfilePreview

/**
 * The own photo, large, with a camera badge to pick a new one and "Remove photo" when there is one. While
 * [isUploading] a spinner covers it and nothing can be tapped.
 */
@Composable
internal fun AvatarEditor(
    avatarUrl: String?,
    name: String?,
    isUploading: Boolean,
    onPick: () -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .size(128.dp)
                .testTag(ProfileTestTags.AVATAR)
                .clickable(enabled = !isUploading, onClick = onPick)
        ) {
            AppAvatar(url = avatarUrl, name = name, size = 128.dp)
            if (isUploading) {
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.4f), CircleShape), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .background(AppThemeProvider.colors.topBarBackgroundColor, CircleShape)
                    .padding(8.dp)
            ) {
                AppIcon(photo_camera, contentDescription = "Change photo", modifier = Modifier.size(20.dp))
            }
        }
        if (onRemove != null && avatarUrl != null) {
            Row {
                AppButton("Remove photo", onClick = onRemove, style = AppButtonStyle.Text, enabled = !isUploading, destructive = true)
            }
        }
    }
}

private data class AvatarEditorPreviewState(
    val url: String?,
    val name: String?,
    val uploading: Boolean = false,
    val removable: Boolean = true,
    val dark: Boolean = false,
)

private class AvatarEditorPreviewProvider : PreviewParameterProvider<AvatarEditorPreviewState> {
    override val values = sequenceOf(
        AvatarEditorPreviewState(ProfilePreview.AVATAR_URL, ProfilePreview.NAME),
        AvatarEditorPreviewState(null, ProfilePreview.NAME),
        AvatarEditorPreviewState(null, null),
        AvatarEditorPreviewState(ProfilePreview.AVATAR_URL, ProfilePreview.NAME, uploading = true),
        AvatarEditorPreviewState(ProfilePreview.AVATAR_URL, ProfilePreview.NAME, removable = false),
        AvatarEditorPreviewState(null, ProfilePreview.NAME, dark = true),
    )
}

@Preview
@Composable
private fun AvatarEditorPreview(@PreviewParameter(AvatarEditorPreviewProvider::class) state: AvatarEditorPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AvatarEditor(state.url, state.name, state.uploading, onPick = {}, onRemove = if (state.removable) ({}) else null)
    }
}
