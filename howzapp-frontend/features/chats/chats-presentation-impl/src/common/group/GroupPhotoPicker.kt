package com.techullurgy.howzapp.feature.chats.presentation.impl.common.group

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.photo_camera

/**
 * A group's photo (or its initial) with a camera badge. [onPick] null makes it read-only (non-admins); while
 * [isUploading] a spinner covers it.
 */
@Composable
internal fun GroupPhotoPicker(
    photoUrl: String?,
    name: String?,
    onPick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isUploading: Boolean = false,
    size: Dp = 112.dp,
) {
    Box(
        modifier
            .size(size)
            .testTag("group_photo")
            .then(if (onPick != null) Modifier.clickable(enabled = !isUploading, onClick = onPick) else Modifier)
    ) {
        AppAvatar(url = photoUrl, name = name, size = size)
        if (isUploading) {
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.4f), CircleShape), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
            }
        }
        if (onPick != null) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .background(AppThemeProvider.colors.topBarBackgroundColor, CircleShape)
                    .padding(8.dp)
            ) {
                AppIcon(photo_camera, contentDescription = "Change group photo", modifier = Modifier.size(20.dp))
            }
        }
    }
}

private data class GroupPhotoPreviewState(
    val url: String?,
    val name: String?,
    val editable: Boolean = true,
    val uploading: Boolean = false,
    val dark: Boolean = false,
)

private class GroupPhotoPreviewProvider : PreviewParameterProvider<GroupPhotoPreviewState> {
    override val values = sequenceOf(
        GroupPhotoPreviewState("https://example.com/group.jpg", "Weekend trip"),
        GroupPhotoPreviewState(null, "Weekend trip"),
        GroupPhotoPreviewState(null, null),
        GroupPhotoPreviewState("https://example.com/group.jpg", "Weekend trip", uploading = true),
        GroupPhotoPreviewState("https://example.com/group.jpg", "Weekend trip", editable = false),
        GroupPhotoPreviewState(null, "Weekend trip", dark = true),
    )
}

@Preview
@Composable
private fun GroupPhotoPickerPreview(@PreviewParameter(GroupPhotoPreviewProvider::class) state: GroupPhotoPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        GroupPhotoPicker(state.url, state.name, onPick = if (state.editable) ({}) else null, isUploading = state.uploading)
    }
}
