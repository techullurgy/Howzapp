package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import com.techullurgy.howzapp.core.presentation.animation.bouncyClickable
import com.techullurgy.howzapp.core.presentation.components.avatarGradient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.document
import com.techullurgy.howzapp.core.presentation.theme.icons.image

@Composable
internal fun LabeledAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).bouncyClickable(onClick = onClick).padding(6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(48.dp).background(avatarGradient(label), AppThemeProvider.shapes.avatar),
        ) {
            AppIcon(imageVector = icon, contentDescription = null, tint = AppThemeProvider.colors.onPrimaryColor)
        }
        AppText(
            text = label,
            style = AppThemeProvider.typography.caption.copy(color = AppThemeProvider.colors.contentColor),
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private class LabeledActionPreviewProvider : PreviewParameterProvider<Pair<ImageVector, String>> {
    override val values = sequenceOf(image to "Photos", document to "Document")
}

@Preview
@Composable
private fun LabeledActionPreview(@PreviewParameter(LabeledActionPreviewProvider::class) action: Pair<ImageVector, String>) {
    AppPreview { LabeledAction(action.first, action.second, onClick = {}) }
}
