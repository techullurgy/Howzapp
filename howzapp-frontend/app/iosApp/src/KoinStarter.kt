package com.techullurgy.howzapp

import com.techullurgy.howzapp.shared.initHowzappKoin

/**
 * Starts Koin. Called once from the Swift app's `init` (`KoinStarterKt.startHowzappKoin()`), before
 * any Compose UI asks Koin for a dependency, like `HowzappApplication` does on Android.
 */
fun startHowzappKoin() {
    initHowzappKoin()
}
