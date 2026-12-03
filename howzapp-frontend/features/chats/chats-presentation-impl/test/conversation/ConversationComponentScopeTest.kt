package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

/**
 * Components of one conversation share the screen's saved state, so each gets its own registry
 * through [ConversationComponentScope]. Without it, two ViewModels of the same class in different
 * components lost their SavedStateHandle on process death, or one received the other's state.
 */
@OptIn(ExperimentalTestApi::class, SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class)
class ConversationComponentScopeTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Same shape as ChatInputViewModel's draft: a TextFieldState kept in the SavedStateHandle. */
    class DraftViewModel(handle: SavedStateHandle) : ViewModel() {
        val draft: TextFieldState = handle.saveable(key = "draft", saver = TextFieldState.Saver) { TextFieldState() }
    }

    private fun newViewModelParent() = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    @Test
    fun `when the app is killed and restored then each component gets back its own draft`() = runComposeUiTest {
        // Stands in for the screen's saved state: saved, the composition torn down, then rebuilt from it.
        // A fresh ViewModel parent at that point means every ViewModel is gone, as after process death.
        var screen by mutableStateOf(Screen(SaveableStateRegistry(restoredValues = null) { true }, newViewModelParent()))
        var shown by mutableStateOf(true)
        var first: DraftViewModel? = null
        var second: DraftViewModel? = null

        setContent {
            CompositionLocalProvider(LocalSaveableStateRegistry provides screen.registry) {
                // Removed and re-added at the same position, so rememberSaveable keys stay the same.
                if (shown) {
                    val provider = remember { ViewModelStoreProvider(screen.viewModelParent) }
                    CompositionLocalProvider(
                        LocalConversationViewModelStoreProvider provides provider,
                        LocalConversationSaveableStateHolder provides rememberSaveableStateHolder(),
                    ) {
                        ConversationComponentScope(key = "first") { owner ->
                            first = viewModel(viewModelStoreOwner = owner) { DraftViewModel(createSavedStateHandle()) }
                        }
                        ConversationComponentScope(key = "second") { owner ->
                            second = viewModel(viewModelStoreOwner = owner) { DraftViewModel(createSavedStateHandle()) }
                        }
                    }
                }
            }
        }
        waitForIdle()
        val firstBefore = checkNotNull(first)
        firstBefore.draft.setTextAndPlaceCursorAtEnd("text A")
        checkNotNull(second).draft.setTextAndPlaceCursorAtEnd("text B")

        val saved = runOnIdle { screen.registry.performSave() }
        shown = false
        waitForIdle()
        screen = Screen(SaveableStateRegistry(restoredValues = saved) { true }, newViewModelParent())
        shown = true
        waitForIdle()

        assertNotSame(firstBefore, first, "the ViewModels should be recreated, as after process death")
        assertEquals("text A", checkNotNull(first).draft.text.toString())
        assertEquals("text B", checkNotNull(second).draft.text.toString())
    }

    private class Screen(val registry: SaveableStateRegistry, val viewModelParent: ViewModelStoreOwner)
}
