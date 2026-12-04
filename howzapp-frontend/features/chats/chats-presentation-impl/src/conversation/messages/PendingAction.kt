package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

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
import com.techullurgy.howzapp.core.presentation.theme.icons.delete
import com.techullurgy.howzapp.core.presentation.theme.icons.retry

@Composable
internal fun PendingAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    AppIcon(
        imageVector = icon,
        contentDescription = label,
        tint = AppThemeProvider.colors.contentColor,
        modifier = Modifier
            .padding(start = 6.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(4.dp)
            .size(18.dp)
    )
}

private class PendingActionPreviewProvider : PreviewParameterProvider<Pair<ImageVector, String>> {
    override val values = sequenceOf(retry to "Retry", delete to "Delete")
}

@Preview
@Composable
private fun PendingActionPreview(@PreviewParameter(PendingActionPreviewProvider::class) action: Pair<ImageVector, String>) {
    AppPreview { PendingAction(action.first, action.second, onClick = {}) }
}
