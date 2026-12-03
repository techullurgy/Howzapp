package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun AppText(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val resolvedStyle = LocalTextStyle.current.merge(style)

    Text(
        text = text,
        style = resolvedStyle,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow
    )
}

private data class AppTextPreviewState(val text: String, val style: TextStyle = TextStyle.Default, val dark: Boolean = false)

private class AppTextPreviewProvider : PreviewParameterProvider<AppTextPreviewState> {
    override val values = sequenceOf(
        AppTextPreviewState("Regular text"),
        AppTextPreviewState("Bold text", TextStyle(fontWeight = FontWeight.Bold)),
        AppTextPreviewState("Italic, small text", TextStyle(fontStyle = FontStyle.Italic, fontSize = 11.sp)),
        AppTextPreviewState("Coloured, large text", TextStyle(color = Color.Magenta, fontSize = 24.sp)),
        AppTextPreviewState("Text on the dark theme", dark = true),
    )
}

@Preview
@Composable
private fun AppTextPreview(@PreviewParameter(AppTextPreviewProvider::class) state: AppTextPreviewState) {
    AppPreview(isDarkTheme = state.dark) { AppText(state.text, state.style) }
}
