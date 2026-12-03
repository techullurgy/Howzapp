package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.AudioMessageViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VideoMessageViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VoiceMessageViewModel
import org.koin.core.parameter.parametersOf
import kotlin.test.assertNotNull
import PlayerCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.dsl.koinApplication
import org.koin.plugin.module.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.FakeMediaPlayer
import com.techullurgy.howzapp.feature.chats.presentation.impl.di.ChatPresentationModule
import com.techullurgy.howzapp.feature.chats.presentation.impl.di.conversationScopeModule

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationScopeResolutionTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when resolved from the conversation scope then coordinator and mediator are scoped singletons`() {
        val koin = koinApplication {
            module<ChatPresentationModule>()
            modules(conversationScopeModule(playerFactory = { FakeMediaPlayer() }))
        }.koin
        val scope = koin.getOrCreateScope<ConversationScope>("conversation_test")

        try {
            val coordinator = scope.get<ConversationAudioCoordinator>()
            assertSame(coordinator, scope.get<ConversationAudioCoordinator>())
            assertSame(scope.get<ConversationMediator>(), scope.get<ConversationMediator>())
        } finally {
            scope.close()
            koin.close()
        }
    }

    @Test
    fun `when message item ViewModels are resolved from the conversation scope then they get its mediator and audio coordinator`() {
        val koin = koinApplication {
            module<ChatPresentationModule>()
            modules(conversationScopeModule(playerFactory = { FakeMediaPlayer() }))
        }.koin
        val scope = koin.getOrCreateScope<ConversationScope>("conversation_test")

        try {
            assertNotNull(scope.get<VoiceMessageViewModel> { parametersOf("voice_1") })
            assertNotNull(scope.get<AudioMessageViewModel> { parametersOf("audio_1") })
            assertTrue(scope.get<VideoMessageViewModel> { parametersOf("video_1") }.state.value.canOpen)
        } finally {
            scope.close()
            koin.close()
        }
    }

    @Test
    fun `when the conversation scope closes then coordinator releases the player it holds`() {
        val players = mutableListOf<FakeMediaPlayer>()
        val koin = koinApplication {
            modules(conversationScopeModule(playerFactory = { FakeMediaPlayer().also(players::add) }))
        }.koin
        val scope = koin.getOrCreateScope<ConversationScope>("conversation_test")
        val coordinator = scope.get<ConversationAudioCoordinator>()

        coordinator.play("voice_1", "https://cdn.example.com/v1.m4a")
        assertTrue(coordinator.playback.value.isPlaying)

        scope.close()

        assertEquals(1, players.single().dispatched.count { it == PlayerCommand.Release })
        assertNull(coordinator.activeAudioMessageId.value)
        koin.close()
    }

    @Test
    fun `when the conversation scope closes without playback then no player is created`() {
        val players = mutableListOf<FakeMediaPlayer>()
        val koin = koinApplication {
            modules(conversationScopeModule(playerFactory = { FakeMediaPlayer().also(players::add) }))
        }.koin
        val scope = koin.getOrCreateScope<ConversationScope>("conversation_test")
        scope.get<ConversationAudioCoordinator>()

        scope.close()

        assertTrue(players.isEmpty())
        koin.close()
    }
}
