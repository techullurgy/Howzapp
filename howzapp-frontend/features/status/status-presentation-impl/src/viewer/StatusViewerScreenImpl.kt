package com.techullurgy.howzapp.feature.status.presentation.impl.viewer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import com.techullurgy.howzapp.feature.status.presentation.api.screens.IStatusViewerScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import org.koin.core.parameter.parametersOf

@Factory
internal class IStatusViewerScreenImpl : IStatusViewerScreen {
    @Composable
    override operator fun invoke(startUserId: String?, onClose: () -> Unit) {
        StatusViewerScreen(startUserId, onClose)
    }
}

/**
 * Sets up the viewer's ViewModelStoreProvider (each user page and each status item creates its own
 * ViewModelStoreOwner from it) and the [StatusFeedViewModel] that says which users to page through.
 */
@Composable
internal fun StatusViewerScreen(
    startUserId: String?,
    onClose: () -> Unit,
) {
    val storeProvider = rememberViewModelStoreProvider(key = "status_viewer")

    CompositionLocalProvider(LocalStatusViewModelStoreProvider provides storeProvider) {
        val feedOwner = rememberViewModelStoreOwner(provider = storeProvider, key = "feed")
        val feedViewModel = koinViewModel<StatusFeedViewModel>(
            viewModelStoreOwner = feedOwner,
            parameters = { parametersOf(startUserId.orEmpty()) }
        )
        val state by feedViewModel.state.collectAsStateWithLifecycle()

        StatusViewerContent(state = state, onClose = onClose)
    }
}
