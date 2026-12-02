package com.techullurgy.howzapp.feature.status.presentation.impl.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner

/**
 * The status viewer's ViewModelStoreProvider. Every user page and every status item creates its
 * own ViewModelStoreOwner from it, so each of them owns its ViewModel.
 * Null outside the viewer (e.g. when a component is rendered on its own in tests).
 */
internal val LocalStatusViewModelStoreProvider = compositionLocalOf<ViewModelStoreProvider?> { null }

/** A ViewModelStoreOwner for one component of the viewer, or null outside the viewer. */
@Composable
internal fun rememberStatusViewModelStoreOwner(key: String): ViewModelStoreOwner? {
    val provider = LocalStatusViewModelStoreProvider.current ?: return null
    return rememberViewModelStoreOwner(provider = provider, key = key)
}
