package com.techullurgy.howzapp

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState

/** The brand colour (`AppPalette.Plum.primary`, `ic_launcher_background`): the splash background. */
internal val BrandPlum = Color(0xFF3D0B37)

/**
 * A small undecorated, centred window with the app icon's mark on the brand colour. It stands in for the app while the
 * main window (composed, but hidden) starts up; it never takes input and has no close button.
 */
@Composable
internal fun SplashWindow(visible: Boolean, onCloseRequest: () -> Unit) {
    val logo = remember { useResource("splash_logo.png", ::loadImageBitmap) }
    val state = rememberWindowState(position = WindowPosition(Alignment.Center), size = DpSize(420.dp, 420.dp))

    Window(
        onCloseRequest = onCloseRequest,
        state = state,
        visible = visible,
        title = "Howzapp",
        undecorated = true,
        resizable = false,
        alwaysOnTop = true,
        focusable = false,
    ) {
        Box(Modifier.fillMaxSize().background(BrandPlum), contentAlignment = Alignment.Center) {
            Image(bitmap = logo, contentDescription = "Howzapp", modifier = Modifier.size(240.dp))
        }
    }
}
