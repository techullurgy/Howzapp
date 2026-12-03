package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import MediaPlayerWrapper
import MediaRequest
import PlaybackState
import PlaybackStatus
import PlayerCommand
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.paging.PagingData
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteFailedOutboxMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.MarkMessagesAsReadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.RetryFailedOutboxMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.SendMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.GetFirstUnreadOffsetUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationOutboxMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveForPagedMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveUnreadMessagesCountUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ResolveMessageOffsetUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserPresenceUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.ChatInputViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.FakeMediaPlayer
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.ChatContentViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VoiceNoteMessageViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.ChatTopBarViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationMediatorAndViewModelsTest {

    private val conversationId = "conv_1"

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when selection and reply happen via mediator then topBar input and content viewModels stay synchronized`() = runTest {
        val mediator = ConversationMediator()

        val obtainUser = mock<ObtainUserFromUserIdUseCase> {
            everySuspend { invoke(UserId("u2")) } returns User(
                userId = UserId("u2"),
                profileUrl = null,
                userExistType = UserExistType.OTHER,
                contact = "+123",
                name = "Alice",
                onlineStatus = UserOnlineStatus.Online
            )
        }
        val observeConversation = mock<ObserveConversationUseCase> {
            every { invoke(conversationId) } returns flowOf(Conversation.Direct(conversationId, "u2"))
        }
        val observeUnread = mock<ObserveUnreadMessagesCountUseCase> {
            every { invoke(conversationId) } returns flowOf(0)
        }
        val observePaged = mock<ObserveForPagedMessagesUseCase> {
            every { invoke(conversationId, any()) } returns flowOf(PagingData.empty())
        }
        val getFirstUnread = mock<GetFirstUnreadOffsetUseCase> {
            everySuspend { invoke(conversationId) } returns 0
        }
        val resolveOffset = mock<ResolveMessageOffsetUseCase> {
            everySuspend { invoke(conversationId, "msg_42") } returns 12
        }
        val observeOutbox = mock<ObserveConversationOutboxMessagesUseCase> {
            every { invoke(conversationId) } returns flowOf(emptyList())
        }

        val topBarVm = ChatTopBarViewModel(
            obtainUser,
            observeConversation,
            mock<ObserveUserPresenceUseCase> { every { invoke(any()) } returns flowOf(UserOnlineStatus.Online) },
            mediator,
            conversationId
        )
        val contentVm = ChatContentViewModel(
            obtainUser,
            observeUnread,
            observePaged,
            getFirstUnread,
            resolveOffset,
            observeOutbox,
            mock<RetryFailedOutboxMessageUseCase>(),
            mock<DeleteFailedOutboxMessageUseCase>(),
            mock<MarkMessagesAsReadUseCase>(),
            mediator,
            conversationId
        )
        val inputVm = ChatInputViewModel(mock<SendMessageUseCase>(), mediator, conversationId)

        val topBarJob = launch { topBarVm.state.collect {} }
        val inputJob = launch { inputVm.state.collect {} }
        runCurrent()

        // Selection coordination: Content -> Mediator -> TopBar -> Mediator -> Content
        contentVm.onMessageLongPress("msg_1")
        contentVm.onMessageLongPress("msg_2")
        runCurrent()
        assertEquals(2, topBarVm.state.value.selectedCount)
        assertTrue(topBarVm.state.value.isSelectionMode)

        topBarVm.clearSelection()
        runCurrent()
        assertEquals(0, topBarVm.state.value.selectedCount)
        assertFalse(topBarVm.state.value.isSelectionMode)

        // Reply + Jump coordination: Content -> Mediator -> Input -> Mediator -> Content
        val replyMsg = MessageUiItem(
            id = "msg_42",
            conversationId = conversationId,
            seqNo = 42L,
            owner = OwnerMetadata.System,
            content = TextMessage("Original"),
            timestamp = Instant.fromEpochMilliseconds(1000L),
            reactions = emptyList(),
            replyTo = null,
            forwarded = false,
            edited = false,
            starred = false,
            deleted = false
        )
        contentVm.onReplyToMessage(replyMsg)
        runCurrent()
        assertEquals(replyMsg, inputVm.state.value.replyTo)

        inputVm.onJumpToReply()
        runCurrent()
        verifySuspend(VerifyMode.exactly(1)) { resolveOffset.invoke(conversationId, "msg_42") }

        inputVm.onClearReply()
        runCurrent()
        assertNull(inputVm.state.value.replyTo)

        topBarJob.cancel()
        inputJob.cancel()
    }

    @Test
    fun `when playing second voice note then coordinator automatically stops first voice note`() = runTest {
        val audioCoordinator = ConversationAudioCoordinator(playerFactory = { FakeMediaPlayer() })
        val voiceA = VoiceNoteMessageViewModel(audioCoordinator, "voice_1", "https://cdn.example.com/v1.m4a")
        val voiceB = VoiceNoteMessageViewModel(audioCoordinator, "voice_2", "https://cdn.example.com/v2.m4a")

        val jobA = launch { voiceA.state.collect {} }
        val jobB = launch { voiceB.state.collect {} }
        runCurrent()

        voiceA.togglePlayback()
        runCurrent()
        assertTrue(voiceA.state.value.isPlaying)
        assertFalse(voiceB.state.value.isPlaying)

        voiceB.togglePlayback()
        runCurrent()
        assertFalse(voiceA.state.value.isPlaying)
        assertTrue(voiceB.state.value.isPlaying)

        voiceB.togglePlayback()
        runCurrent()
        assertFalse(voiceB.state.value.isPlaying)

        audioCoordinator.release()
        jobA.cancel()
        jobB.cancel()
    }

    @Test
    fun `when toggling seeking and releasing audio then coordinator dispatches commands to MediaPlayerWrapper`() = runTest {
        val playbackState = mutableStateOf(PlaybackState())
        val dispatched = mutableListOf<PlayerCommand>()
        val player = object : MediaPlayerWrapper {
            override val playbackState = playbackState
            override fun dispatch(command: PlayerCommand) {
                dispatched.add(command)
                when (command) {
                    is PlayerCommand.Load -> {
                        playbackState.value = playbackState.value.copy(
                            activeTrackId = command.trackId,
                            isPlaying = command.autoPlay
                        )
                    }
                    PlayerCommand.Pause -> playbackState.value = playbackState.value.copy(isPlaying = false)
                    PlayerCommand.Play -> playbackState.value = playbackState.value.copy(isPlaying = true)
                    else -> Unit
                }
            }
        }

        val audioCoordinator = ConversationAudioCoordinator(playerFactory = { player })
        val voiceVm = VoiceNoteMessageViewModel(audioCoordinator, "voice_1", "https://cdn.example.com/v1.m4a")

        voiceVm.togglePlayback()
        voiceVm.togglePlayback()
        voiceVm.togglePlayback()
        voiceVm.seekTo(12_000L)
        audioCoordinator.release()

        assertEquals(
            listOf(
                PlayerCommand.Load(
                    trackId = "voice_1",
                    request = MediaRequest.Local("https://cdn.example.com/v1.m4a", isAudioOnly = true),
                    autoPlay = true
                ),
                PlayerCommand.Pause,
                PlayerCommand.Play,
                PlayerCommand.SeekTo(12_000L),
                PlayerCommand.Release
            ),
            dispatched
        )
    }

    @Test
    fun `when audio ends normally or stopPlayback is called then coordinator immediately releases player`() = runTest {
        var createdCount = 0
        val dispatched = mutableListOf<PlayerCommand>()
        val playbackStates = mutableListOf<androidx.compose.runtime.MutableState<PlaybackState>>()

        val audioCoordinator = ConversationAudioCoordinator(
            playerFactory = {
                createdCount++
                val state = mutableStateOf(PlaybackState())
                playbackStates.add(state)
                object : MediaPlayerWrapper {
                    override val playbackState = state
                    override fun dispatch(command: PlayerCommand) {
                        dispatched.add(command)
                        if (command is PlayerCommand.Load) {
                            state.value = state.value.copy(
                                activeTrackId = command.trackId,
                                status = PlaybackStatus.READY,
                                isPlaying = command.autoPlay
                            )
                        }
                    }
                }
            }
        )

        // Not created until first play
        assertEquals(0, createdCount)

        val voiceVm = VoiceNoteMessageViewModel(audioCoordinator, "voice_1", "https://cdn.example.com/v1.m4a")
        val job = launch { voiceVm.state.collect {} }
        runCurrent()

        voiceVm.togglePlayback()
        runCurrent()
        assertEquals(1, createdCount)
        assertTrue(voiceVm.state.value.isPlaying)

        // Audio finishes normally -> immediate Release
        Snapshot.withMutableSnapshot {
            playbackStates.first().value = playbackStates.first().value.copy(
                status = PlaybackStatus.ENDED,
                isPlaying = false
            )
        }
        runCurrent()

        assertEquals(1, dispatched.count { it == PlayerCommand.Release })
        assertFalse(voiceVm.state.value.isPlaying)
        assertNull(audioCoordinator.activeAudioMessageId.value)

        // Playing again lazily creates a fresh player instance
        voiceVm.togglePlayback()
        runCurrent()
        assertEquals(2, createdCount)
        assertTrue(voiceVm.state.value.isPlaying)

        // Explicit stopPlayback also releases the active player
        audioCoordinator.stopPlayback()
        runCurrent()
        assertEquals(2, dispatched.count { it == PlayerCommand.Release })
        assertFalse(voiceVm.state.value.isPlaying)
        assertNull(audioCoordinator.activeAudioMessageId.value)

        audioCoordinator.release()
        job.cancel()
    }

    @Test
    fun `when released while playing then releases player and next play creates a fresh one`() = runTest {
        val players = mutableListOf<FakeMediaPlayer>()
        val audioCoordinator = ConversationAudioCoordinator(playerFactory = { FakeMediaPlayer().also(players::add) })
        val voiceVm = VoiceNoteMessageViewModel(audioCoordinator, "voice_1", "https://cdn.example.com/v1.m4a")
        val job = launch { voiceVm.state.collect {} }
        runCurrent()

        voiceVm.togglePlayback()
        runCurrent()
        assertTrue(voiceVm.state.value.isPlaying)

        // Messages list leaves composition
        audioCoordinator.release()
        runCurrent()
        assertEquals(listOf(PlayerCommand.Release), players.single().dispatched.filter { it == PlayerCommand.Release })
        assertFalse(voiceVm.state.value.isPlaying)
        assertNull(audioCoordinator.activeAudioMessageId.value)

        // Still usable afterwards (e.g. ViewModels retained across a configuration change)
        voiceVm.togglePlayback()
        runCurrent()
        assertEquals(2, players.size)
        assertTrue(voiceVm.state.value.isPlaying)

        audioCoordinator.release()
        job.cancel()
    }

    @Test
    fun `when pausing or seeking a voice note that is not active then coordinator ignores it`() = runTest {
        val player = FakeMediaPlayer()
        val audioCoordinator = ConversationAudioCoordinator(playerFactory = { player })
        val active = VoiceNoteMessageViewModel(audioCoordinator, "voice_1", "https://cdn.example.com/v1.m4a")
        val other = VoiceNoteMessageViewModel(audioCoordinator, "voice_2", "https://cdn.example.com/v2.m4a")

        active.play()
        other.pause()
        other.seekTo(5_000L)
        active.play() // already playing: no-op

        assertEquals(
            listOf<PlayerCommand>(
                PlayerCommand.Load(
                    trackId = "voice_1",
                    request = MediaRequest.Local("https://cdn.example.com/v1.m4a", isAudioOnly = true),
                    autoPlay = true
                )
            ),
            player.dispatched
        )
        assertEquals("voice_1", audioCoordinator.playback.value.activeMessageId)
        assertTrue(audioCoordinator.playback.value.isPlaying)

        audioCoordinator.release()
    }

    @Test
    fun `when a voice note view model goes away then playback continues and a new one picks it up`() = runTest {
        val player = FakeMediaPlayer()
        val audioCoordinator = ConversationAudioCoordinator(playerFactory = { player })

        val store = androidx.lifecycle.ViewModelStore()
        val first = VoiceNoteMessageViewModel(audioCoordinator, "voice_1", "https://cdn.example.com/v1.m4a")
        store.put("voice_1", first)
        first.play()
        runCurrent()

        // Item scrolls out of composition: its ViewModel is cleared.
        store.clear()
        runCurrent()
        assertTrue(audioCoordinator.playback.value.isPlaying)
        assertEquals(0, player.dispatched.count { it == PlayerCommand.Release })

        // Item comes back: a fresh ViewModel reflects the ongoing playback.
        val second = VoiceNoteMessageViewModel(audioCoordinator, "voice_1", "https://cdn.example.com/v1.m4a")
        val job = launch { second.state.collect {} }
        runCurrent()
        assertTrue(second.state.value.isPlaying)

        second.pause()
        runCurrent()
        assertFalse(second.state.value.isPlaying)
        assertEquals(PlayerCommand.Pause, player.dispatched.last())

        job.cancel()
        audioCoordinator.release()
    }
}
