package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationAudioCoordinator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationMediator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationNavigationRequest
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.FakeMediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MessageItemViewModelsTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when a sent video is opened then the screen is asked to navigate to its player`() = runTest {
        val mediator = ConversationMediator()
        val requests = mutableListOf<ConversationNavigationRequest>()
        val job = launch { mediator.navigationRequests.collect { requests += it } }
        runCurrent()

        val viewModel = VideoMessageViewModel(mediator, "msg_7")
        assertTrue(viewModel.state.value.canOpen)
        viewModel.onEvent(VideoMessageEvent.Open)
        runCurrent()

        assertEquals(listOf<ConversationNavigationRequest>(ConversationNavigationRequest.OpenVideo("msg_7")), requests)
        job.cancel()
    }

    @Test
    fun `when a video is still being sent then it cannot be opened`() = runTest {
        val mediator = ConversationMediator()
        val requests = mutableListOf<ConversationNavigationRequest>()
        val job = launch { mediator.navigationRequests.collect { requests += it } }
        runCurrent()

        val viewModel = VideoMessageViewModel(mediator, "outbox_3")
        assertFalse(viewModel.state.value.canOpen)
        viewModel.onEvent(VideoMessageEvent.Open)
        runCurrent()

        assertTrue(requests.isEmpty())
        job.cancel()
    }

    @Test
    fun `when an audio file plays then a playing voice note stops because they share the conversation player`() = runTest {
        val coordinator = ConversationAudioCoordinator(playerFactory = { FakeMediaPlayer() })
        val voice = VoiceMessageViewModel(coordinator, "voice_1")
        val audio = AudioMessageViewModel(coordinator, "audio_1")
        val jobs = listOf(launch { voice.state.collect {} }, launch { audio.state.collect {} })
        runCurrent()

        voice.onEvent(VoiceMessageEvent.TogglePlayback("/files/v1.m4a"))
        runCurrent()
        assertTrue(voice.state.value.isPlaying)

        audio.onEvent(AudioMessageEvent.TogglePlayback("/files/a1.mp3"))
        runCurrent()
        assertFalse(voice.state.value.isPlaying)
        assertTrue(audio.state.value.isPlaying)

        audio.onEvent(AudioMessageEvent.Pause)
        runCurrent()
        assertFalse(audio.state.value.isPlaying)

        jobs.forEach { it.cancel() }
        coordinator.release()
    }
}
