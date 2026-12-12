package com.techullurgy.howzapp

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.techullurgy.howzapp.shared.App
import com.techullurgy.howzapp.shared.initHowzappKoin
import kotlinx.coroutines.delay

/** How long the splash stays at least, so it does not just flash while the main window composes. */
private const val SPLASH_MILLIS = 1_400L

fun main() {
    // Once per process, before any UI asks Koin for a dependency (like HowzappApplication on Android).
    initHowzappKoin()

    application {
        var splashVisible by remember { mutableStateOf(true) }
        val appIcon = remember { BitmapPainter(useResource("app_icon.png", ::loadImageBitmap)) }

        LaunchedEffect(Unit) {
            delay(SPLASH_MILLIS)
            splashVisible = false
        }

        // The main window is composed from the start but stays hidden until the splash is done.
        Window(
            onCloseRequest = ::exitApplication,
            title = "Howzapp",
            icon = appIcon,
            visible = !splashVisible,
        ) {
            App()
        }

        SplashWindow(visible = splashVisible, onCloseRequest = ::exitApplication)
    }
}
