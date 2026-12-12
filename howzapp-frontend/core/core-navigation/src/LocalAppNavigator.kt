package com.techullurgy.howzapp.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The app's [Navigator], provided by `Nav3App` around every navigation entry. Feature navigation modules read it here
 * instead of injecting it from Koin: `Nav3App` registers the navigator only at runtime, so a Koin call site for it
 * cannot be checked at compile time.
 */
val LocalAppNavigator = staticCompositionLocalOf<Navigator<AppNavKey>> { error("No Navigator provided: use inside Nav3App") }
