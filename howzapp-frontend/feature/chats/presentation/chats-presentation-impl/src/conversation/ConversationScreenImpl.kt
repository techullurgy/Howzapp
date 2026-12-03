package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationScreen
import org.koin.compose.getKoin
import org.koin.compose.scope.UnboundKoinScope
import org.koin.core.annotation.Factory
import org.koin.core.annotation.KoinDelicateAPI
import org.koin.core.annotation.KoinExperimentalAPI
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.ConversationInputBar
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.ConversationMessages
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.ConversationTopBar

@Factory
internal class IConversationScreenImpl : IConversationScreen {
    @Composable
    override operator fun invoke(conversationId: String, onOpenVideo: (messageId: String) -> Unit) {
        ConversationScreen(conversationId, onOpenVideo)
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
    conversationId: String,
    onOpenVideo: (messageId: String) -> Unit,
) {
    val koin = getKoin()
    val storeProvider = rememberViewModelStoreProvider(key = conversationId)
    val scopeHolder = viewModel(
        viewModelStoreOwner = rememberViewModelStoreOwner(provider = storeProvider, key = "scope")
    ) {
        ConversationScopeHolder(koin, conversationId)
    }

    // Components ask to leave the conversation through the mediator; the screen does the navigating.
    val currentOnOpenVideo by rememberUpdatedState(onOpenVideo)
    LaunchedEffect(scopeHolder) {
        scopeHolder.scope.get<ConversationMediator>().navigationRequests.collect { request ->
            when (request) {
                is ConversationNavigationRequest.OpenVideo -> currentOnOpenVideo(request.messageId)
            }
        }
    }

    // Gives each component its own saved state (see ConversationComponentScope).
    val componentStates = rememberSaveableStateHolder()

    UnboundKoinScope(scope = scopeHolder.scope) {
        CompositionLocalProvider(
            LocalConversationViewModelStoreProvider provides storeProvider,
            LocalConversationSaveableStateHolder provides componentStates,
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
