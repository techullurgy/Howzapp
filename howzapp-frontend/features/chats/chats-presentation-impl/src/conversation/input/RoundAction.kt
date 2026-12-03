package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.core.presentation.theme.icons.send

@Composable
internal fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(AppThemeProvider.colors.messageCardYouColor)
            .clickable(onClick = onClick)
    ) {
        AppIcon(
            imageVector = icon,
            contentDescription = description,
            tint = AppThemeProvider.colors.messageCardYouTintContentColor,
            modifier = Modifier.size(22.dp)
        )
    }
}

private class RoundActionPreviewProvider : PreviewParameterProvider<Pair<ImageVector, String>> {
    override val values = sequenceOf(send to "Send", mic to "Record")
}

@Preview
@Composable
private fun RoundActionPreview(@PreviewParameter(RoundActionPreviewProvider::class) action: Pair<ImageVector, String>) {
    AppPreview { RoundAction(action.first, action.second, onClick = {}) }
}
