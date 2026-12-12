package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.edit
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.core.presentation.theme.icons.photo_camera
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart

/** The status list's create buttons: voice and text (small) above camera (large). */
@Composable
internal fun CreateStatusButtons(
    onCreate: (StatusCreatorStart) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeProvider.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        CreateButton(mic, "New voice status", 44.dp, colors.messageCardOtherColor, colors.contentColor, "create_status_audio") {
            onCreate(StatusCreatorStart.AUDIO)
        }
        CreateButton(edit, "New text status", 44.dp, colors.messageCardOtherColor, colors.contentColor, "create_status_text") {
            onCreate(StatusCreatorStart.TEXT)
        }
        CreateButton(photo_camera, "New photo or video status", 56.dp, colors.topBarBackgroundColor, Color.White, "create_status_camera") {
            onCreate(StatusCreatorStart.CAMERA)
        }
    }
}

@Composable
private fun CreateButton(
    icon: ImageVector,
    description: String,
    size: Dp,
    background: Color,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(size / 3.5f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(background)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        AppIcon(icon, description, tint = tint)
    }
}

@Preview
@Composable
private fun CreateStatusButtonsPreview() {
    AppPreview { CreateStatusButtons(onCreate = {}, modifier = Modifier.padding(16.dp)) }
}
