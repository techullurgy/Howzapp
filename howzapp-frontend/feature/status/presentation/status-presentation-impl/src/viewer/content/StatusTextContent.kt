package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppText
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview

@Composable
internal fun StatusTextContent(
    text: String,
    backgroundColor: Long,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(backgroundColor)),
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = text,
            style = TextStyle(
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .padding(32.dp)
                .testTag("status_text")
        )
    }
}

private data class StatusTextPreviewState(val text: String, val backgroundColor: Long)

private class StatusTextPreviewProvider : PreviewParameterProvider<StatusTextPreviewState> {
    override val values = sequenceOf(
        StatusTextPreviewState(StatusPreview.shortText, 0xFF1B5E20),
        StatusTextPreviewState(StatusPreview.longText, 0xFF4A148C),
        StatusTextPreviewState("🎉", 0xFFB71C1C),
    )
}

@Preview
@Composable
private fun StatusTextContentPreview(@PreviewParameter(StatusTextPreviewProvider::class) state: StatusTextPreviewState) {
    AppPreview {
        StatusTextContent(state.text, state.backgroundColor, Modifier.size(width = 240.dp, height = 400.dp))
    }
}
