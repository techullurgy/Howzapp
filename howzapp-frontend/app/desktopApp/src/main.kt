package com.techullurgy.howzapp

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.techullurgy.howzapp.shared.App
import com.techullurgy.howzapp.shared.initHowzappKoin

fun main() {
    // Once per process, before any UI asks Koin for a dependency (like HowzappApplication on Android).
    initHowzappKoin()

    application {
        Window(onCloseRequest = ::exitApplication, title = "Howzapp") {
            App()
        }
    }
}
