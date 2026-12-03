package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/** How an [AppButton] is drawn: filled with the top-bar colour, or text only. */
enum class AppButtonStyle { Filled, Text }

/**
 * The app's button. While [loading] it shows a spinner and ignores clicks; when not [enabled] it is dimmed.
 * [destructive] draws the text in the error colour (sign out, discard).
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppButtonStyle = AppButtonStyle.Filled,
    enabled: Boolean = true,
    loading: Boolean = false,
    destructive: Boolean = false,
) {
    val colors = AppThemeProvider.colors
    val shape = RoundedCornerShape(24.dp)
    val textColor = when {
        destructive -> colors.errorColor
        else -> LocalContentColor.current
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .then(if (style == AppButtonStyle.Filled) Modifier.background(colors.topBarBackgroundColor, shape) else Modifier)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(color = textColor, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            AppText(text, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = textColor))
        }
    }
}

private data class AppButtonPreviewState(
    val style: AppButtonStyle = AppButtonStyle.Filled,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val destructive: Boolean = false,
    val dark: Boolean = false,
)

private class AppButtonPreviewProvider : PreviewParameterProvider<AppButtonPreviewState> {
    override val values = sequenceOf(
        AppButtonPreviewState(),
        AppButtonPreviewState(enabled = false),
        AppButtonPreviewState(loading = true),
        AppButtonPreviewState(style = AppButtonStyle.Text),
        AppButtonPreviewState(style = AppButtonStyle.Text, destructive = true),
        AppButtonPreviewState(dark = true),
    )
}

@Preview
@Composable
private fun AppButtonPreview(@PreviewParameter(AppButtonPreviewProvider::class) state: AppButtonPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AppButton(
            text = if (state.destructive) "Sign out" else "Next",
            onClick = {},
            style = state.style,
            enabled = state.enabled,
            loading = state.loading,
            destructive = state.destructive,
        )
    }
}

