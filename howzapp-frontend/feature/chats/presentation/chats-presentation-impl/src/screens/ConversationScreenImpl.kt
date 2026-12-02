package com.techullurgy.howzapp.feature.chats.presentation.impl.screens

import AudioContentType
import DefaultMediaPlayerWrapper
import PlayerConfig
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationScreen
import com.techullurgy.howzapp.feature.chats.presentation.impl.components.ChatTopAppBar
import com.techullurgy.howzapp.feature.chats.presentation.impl.components.MessagesList
import org.koin.compose.getKoin
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import org.koin.core.parameter.parametersOf
import org.koin.core.scope.Scope
import retainMediaPlatformContext

internal val LocalConversationViewModelStoreProvider = compositionLocalOf<ViewModelStoreProvider?> { null }
internal val LocalConversationKoinScope = compositionLocalOf<Scope?> { null }

@Factory
internal class IConversationScreenImpl : IConversationScreen {
    @Composable
    override operator fun invoke(conversationId: String) {
        ConversationScreen(conversationId)
    }
}

@Composable
private fun ConversationScreen(
    conversationId: String
) {
    val koin = getKoin()
    val conversationScope = remember(conversationId) {
        koin.getOrCreateScope<ConversationScope>(scopeId = "conversation_$conversationId")
    }
    val mediaPlatformContext = retainMediaPlatformContext()
    val audioCoordinator = remember(conversationScope, mediaPlatformContext) {
        conversationScope.get<ConversationAudioCoordinator>().also {
            it.attachPlayerFactory {
                DefaultMediaPlayerWrapper(
                    context = mediaPlatformContext,
                    config = PlayerConfig(audioContentType = AudioContentType.SPEECH)
                )
            }
        }
    }

    DisposableEffect(conversationScope, audioCoordinator) {
        onDispose {
            audioCoordinator.release()
            conversationScope.close()
        }
    }

    val storeProvider = rememberViewModelStoreProvider()

    val topBarOwner = rememberViewModelStoreOwner(key = "top_bar_$conversationId", provider = storeProvider)
    val contentOwner = rememberViewModelStoreOwner(key = "content_$conversationId", provider = storeProvider)
    val inputOwner = rememberViewModelStoreOwner(key = "input_$conversationId", provider = storeProvider)

    val topBarViewModel = koinViewModel<ChatTopBarViewModel>(
        viewModelStoreOwner = topBarOwner,
        scope = conversationScope,
        parameters = { parametersOf(conversationId) }
    )
    val contentViewModel = koinViewModel<ChatContentViewModel>(
        viewModelStoreOwner = contentOwner,
        scope = conversationScope,
        parameters = { parametersOf(conversationId) }
    )
    @Suppress("UNUSED_VARIABLE")
    val inputViewModel = koinViewModel<ChatInputViewModel>(
        viewModelStoreOwner = inputOwner,
        scope = conversationScope,
        parameters = { parametersOf(conversationId) }
    )

    val messages = contentViewModel.messages.collectAsLazyPagingItems()
    val topBarState = topBarViewModel.state.collectAsStateWithLifecycle()

    CompositionLocalProvider(
        LocalConversationViewModelStoreProvider provides storeProvider,
        LocalConversationKoinScope provides conversationScope
    ) {
        AppScaffold(
            topBar = {
                ChatTopAppBar(
                    conversation = topBarState.value.conversation
                )
            },
            containerColor = AppThemeProvider.colors.backgroundColor,
            modifier = Modifier.fillMaxSize()
        ) {
            MessagesList(
                messages = messages,
                modifier = Modifier.padding(it)
            )
        }
    }
}
