package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppText
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import com.techullurgy.howzapp.core.presentation.components.AppPreview

@Composable
internal fun StatusCaption(
    text: String,
    modifier: Modifier = Modifier,
) {
    AppText(
        text = text,
        style = TextStyle(color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center),
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.5f))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("status_caption")
    )
}

private class StatusCaptionPreviewProvider : PreviewParameterProvider<String> {
    override val values = sequenceOf(
        "Short caption",
        "A long caption that wraps over several lines so that its background scrim and padding can be checked, even for text that is much longer than the screen is wide.",
    )
}

@Preview
@Composable
private fun StatusCaptionPreview(@PreviewParameter(StatusCaptionPreviewProvider::class) text: String) {
    AppPreview {
        Box(Modifier.fillMaxWidth().height(160.dp).background(Color.DarkGray)) {
            StatusCaption(text, Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
        }
    }
}
