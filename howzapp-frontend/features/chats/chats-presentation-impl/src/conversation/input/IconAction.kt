package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.attach
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.mic

@Composable
internal fun IconAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    AppIcon(
        imageVector = icon,
        contentDescription = description,
        tint = AppThemeProvider.colors.contentColor,
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick).padding(8.dp).size(24.dp)
    )
}

private class IconActionPreviewProvider : PreviewParameterProvider<Pair<ImageVector, String>> {
    override val values = sequenceOf(attach to "Attach", mic to "Record", close to "Cancel")
}

@Preview
@Composable
private fun IconActionPreview(@PreviewParameter(IconActionPreviewProvider::class) action: Pair<ImageVector, String>) {
    AppPreview { IconAction(action.first, action.second, onClick = {}) }
}
