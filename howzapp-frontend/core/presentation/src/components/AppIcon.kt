package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.send
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.core.presentation.theme.icons.play
import com.techullurgy.howzapp.core.presentation.theme.icons.pause

@Composable
fun AppIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}

private data class AppIconPreviewState(val icon: ImageVector, val tint: Color? = null, val dark: Boolean = false)

private class AppIconPreviewProvider : PreviewParameterProvider<AppIconPreviewState> {
    override val values = sequenceOf(
        AppIconPreviewState(send),
        AppIconPreviewState(mic, tint = Color.Red),
        AppIconPreviewState(play, tint = Color(0xFF2E7D32)),
        AppIconPreviewState(pause, dark = true),
    )
}

@Preview
@Composable
private fun AppIconPreview(@PreviewParameter(AppIconPreviewProvider::class) state: AppIconPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        if (state.tint != null) {
            AppIcon(state.icon, contentDescription = null, tint = state.tint)
        } else {
            AppIcon(state.icon, contentDescription = null) // follows the theme's content colour
        }
    }
}
