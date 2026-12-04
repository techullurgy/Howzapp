package com.techullurgy.howzapp.core.presentation.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * The frame of a screen-level preview: a phone-sized ([width] × [height]) area, or a tablet-sized
 * ([WideWidth] × [WideHeight]) one for a [ScreenPreviewCase.wide] case, in the app theme of [case] (light or dark),
 * with a placeholder for every image. Unlike `AppPreview` it adds no padding,
 * so the screen fills the frame edge to edge as on a device.
 */
@OptIn(ExperimentalCoilApi::class)
@Composable
fun <T> ScreenPreview(
    case: ScreenPreviewCase<T>,
    width: Dp = 360.dp,
    height: Dp = 760.dp,
    content: @Composable (state: T) -> Unit,
) {
    val imageHandler = AsyncImagePreviewHandler { ColorImage(Color(0xFF8E8E93).toArgb(), 400, 400) }
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides imageHandler) {
        AppTheme(isDarkTheme = case.isDarkTheme) {
            val size = if (case.wide) Modifier.size(WideWidth, WideHeight) else Modifier.size(width, height)
            Box(size.background(AppThemeProvider.colors.backgroundColor)) {
                content(case.state)
            }
        }
    }
}

/** The size [ScreenPreview] draws [ScreenPreviewCase.wide] cases at (a landscape tablet). */
val WideWidth: Dp = 1024.dp
val WideHeight: Dp = 720.dp
