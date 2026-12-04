package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import PlayerCommand
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.FakeMediaPlayer
import com.techullurgy.howzapp.feature.chats.presentation.impl.di.conversationScopeModule

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationScopeHolderTest {

    private val players = mutableListOf<FakeMediaPlayer>()
    private lateinit var koin: Koin

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        koin = koinApplication {
            modules(conversationScopeModule(playerFactory = { FakeMediaPlayer().also(players::add) }))
        }.koin
    }

    @AfterTest
    fun tearDown() {
        koin.close()
        Dispatchers.resetMain()
    }

    /** What the screen does: one holder per conversation, keyed like its ViewModelStoreOwner. */
    private fun ViewModelStore.holder(conversationId: String = "c1"): ConversationScopeHolder =
        ViewModelProvider.create(
            store = this,
            factory = viewModelFactory { initializer { ConversationScopeHolder(koin, conversationId) } }
        )[ConversationScopeHolder::class]

    @Test
    fun `when the store is kept as across a configuration change then scope and coordinator are the same`() {
        val store = ViewModelStore()

        val before = store.holder()
        val coordinatorBefore = before.scope.get<ConversationAudioCoordinator>()
        coordinatorBefore.play("voice_1", "https://cdn.example.com/v1.m4a")

        // Recomposition after the configuration change looks the holder up again.
        val after = store.holder()

        assertSame(before, after)
        assertFalse(after.scope.closed)
        assertSame(coordinatorBefore, after.scope.get<ConversationAudioCoordinator>())
        assertTrue(coordinatorBefore.playback.value.isPlaying)
        assertEquals(0, players.single().dispatched.count { it == PlayerCommand.Release })

        store.clear()
    }

    @Test
    fun `when the store is cleared because the screen left then scope closes and player is released`() {
        val store = ViewModelStore()
        val holder = store.holder()
        val coordinator = holder.scope.get<ConversationAudioCoordinator>()
        coordinator.play("voice_1", "https://cdn.example.com/v1.m4a")

        store.clear()

        assertTrue(holder.scope.closed)
        assertEquals(1, players.single().dispatched.count { it == PlayerCommand.Release })
        assertFalse(coordinator.playback.value.isPlaying)
    }

    @Test
    fun `when the conversation is opened again after leaving then it gets a fresh scope`() {
        val firstVisit = ViewModelStore()
        val first = firstVisit.holder().scope
        firstVisit.clear()

        val secondVisit = ViewModelStore()
        val second = secondVisit.holder().scope

        assertTrue(first.closed)
        assertFalse(second.closed)
        assertEquals(ConversationScopeHolder.scopeId("c1"), second.id)
        secondVisit.clear()
    }
}
