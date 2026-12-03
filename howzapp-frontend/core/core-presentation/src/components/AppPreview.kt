package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * The frame every `@Preview` of the app's components is drawn in: the app theme (light or dark),
 * its background colour, and a placeholder for every image (previews have no network).
 */
@OptIn(ExperimentalCoilApi::class)
@Composable
fun AppPreview(
    isDarkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val imageHandler = AsyncImagePreviewHandler { ColorImage(Color(0xFF8E8E93).toArgb(), 400, 400) }
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides imageHandler) {
        AppTheme(isDarkTheme = isDarkTheme) {
            Box(Modifier.background(AppThemeProvider.colors.backgroundColor).padding(8.dp)) {
                content()
            }
        }
    }
}
