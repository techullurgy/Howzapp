package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationScreen
import com.techullurgy.howzapp.feature.chats.presentation.impl.components.ConversationInputBar
import com.techullurgy.howzapp.feature.chats.presentation.impl.components.ConversationMessages
import com.techullurgy.howzapp.feature.chats.presentation.impl.components.ConversationTopBar
import org.koin.compose.getKoin
import org.koin.compose.scope.UnboundKoinScope
import org.koin.core.annotation.Factory
import org.koin.core.annotation.KoinDelicateAPI
import org.koin.core.annotation.KoinExperimentalAPI

@Factory
internal class IConversationScreenImpl : IConversationScreen {
    @Composable
    override operator fun invoke(conversationId: String) {
        ConversationScreen(conversationId)
    }
}

/**
 * Sets up the conversation's ViewModelStoreProvider (its components create their own
 * ViewModelStoreOwners from it) and the Koin [ConversationScope].
 *
 * The scope is held by [ConversationScopeHolder] in that same provider rather than by
 * `KoinScope`, which would close it on every configuration change. So the scope, the mediator and
 * the audio coordinator live exactly as long as the conversation's ViewModels.
 */
@OptIn(KoinExperimentalAPI::class, KoinDelicateAPI::class)
@Composable
private fun ConversationScreen(
    conversationId: String
) {
    val koin = getKoin()
    val storeProvider = rememberViewModelStoreProvider(key = conversationId)
    val scopeHolder = viewModel(
        viewModelStoreOwner = rememberViewModelStoreOwner(provider = storeProvider, key = "scope")
    ) {
        ConversationScopeHolder(koin, conversationId)
    }

    UnboundKoinScope(scope = scopeHolder.scope) {
        CompositionLocalProvider(
            LocalConversationViewModelStoreProvider provides storeProvider
        ) {
            AppScaffold(
                topBar = { ConversationTopBar(conversationId) },
                bottomBar = { ConversationInputBar(conversationId) },
                containerColor = AppThemeProvider.colors.backgroundColor,
                modifier = Modifier.fillMaxSize()
            ) {
                ConversationMessages(
                    conversationId = conversationId,
                    modifier = Modifier.padding(it)
                )
            }
        }
    }
}
