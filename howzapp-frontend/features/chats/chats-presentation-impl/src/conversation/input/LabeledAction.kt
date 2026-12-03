package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(6.dp)
    ) {
        AppIcon(imageVector = icon, contentDescription = null, tint = AppThemeProvider.colors.contentColor)
        AppText(
            text = label,
            style = TextStyle(color = AppThemeProvider.colors.contentColor, fontSize = 11.sp)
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
