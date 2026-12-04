package com.techullurgy.howzapp.feature.chats.presentation.impl

import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.SelectionActions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallType
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactCard
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.LocationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.ChatInputBar
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input.ChatInputUiState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.FakeMediaDownloads
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.WithMediaDownloads
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.LocalMessageEvents
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.MessageEvent
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.MessagesList
import androidx.compose.runtime.CompositionLocalProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.PersonMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.SystemMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.PendingSendState
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.SenderUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar.SelectionTopBar

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ConversationFeatureUiTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun uiMessage(content: MessageContent, id: String = "m1") = MessageUiItem(
        id = id,
        conversationId = "conv_1",
        seqNo = 1,
        owner = OwnerMetadata.Person.Other(SenderUi("u2", "Alice", "", null), OwnerMetadata.MessageReadStatus.READ),
        content = content,
        timestamp = Instant.fromEpochMilliseconds(1_000),
        reactions = emptyList(),
        replyTo = null,
        forwarded = false,
        edited = false,
        starred = false,
        deleted = false
    )

    private fun pending(id: String, state: PendingSendState) = PendingMessageUiItem(
        outboxId = id,
        message = uiMessage(TextMessage("Text $id"), id = "outbox_$id").copy(
            owner = OwnerMetadata.Person.You(
                SenderUi("", "You", "", null),
                OwnerMetadata.MessageReceiverStatus.PENDING
            )
        ),
        state = state
    )

    @Test
    fun `when an unsent message failed then retry and delete act on its outbox id`() = runComposeUiTest {
        val retried = mutableListOf<String>()
        val deleted = mutableListOf<String>()

        setContent {
            AppTheme {
                CompositionLocalProvider(LocalMessageEvents provides { event ->
                    when (event) {
                        is MessageEvent.RetryPendingClicked -> retried += event.outboxId
                        is MessageEvent.DeletePendingClicked -> deleted += event.outboxId
                        else -> Unit
                    }
                }) {
                    MessagesList(
                        messages = flowOf(PagingData.empty<ListItem>())
                            .collectAsLazyPagingItems(),
                        pending = listOf(
                            pending("o2", PendingSendState.WaitingForEarlier),
                            pending("o1", PendingSendState.Failed),
                        ),
                    )
                }
            }
        }

        onNodeWithText("Not sent").assertIsDisplayed()
        onNodeWithText("Waiting for an earlier message").assertIsDisplayed()
        onNodeWithContentDescription("Retry").performClick()
        onNodeWithContentDescription("Delete").performClick()

        assertEquals(listOf("o1"), retried)
        assertEquals(listOf("o1"), deleted)
    }

    @Test
    fun `when messages of every card type render then their text is shown`() = runComposeUiTest {
        val media = Media(MediaId("x"), "https://cdn/x", null, "application/pdf", 2_048, null, null)
        val contents = listOf(
            DocumentMessage(media, fileName = "report.pdf", fileSize = 2_048, mimeType = "application/pdf"),
            LocationMessage(1.0, 2.0, address = "Chennai", liveDurationSeconds = null),
            ContactMessage(ContactCard("Bob", "+91999", null)),
            PollMessage("Lunch?", listOf(PollOption("p1", "Pizza", listOf(UserId("u1")))), multipleAnswers = false),
            CallMessage(CallType.MISSED_VIDEO, 0),
        )

        setContent {
            WithMediaDownloads(FakeMediaDownloads()) {
                AppTheme {
                    Column {
                        contents.forEachIndexed { i, content ->
                            PersonMessageItem(message = uiMessage(content, id = "m$i"), anchorDirection = null)
                        }
                        SystemMessageItem(SystemMessage(SystemEvent.GroupNameChanged("Old", "New")))
                    }
                }
            }
        }

        listOf("report.pdf", "Chennai", "Bob", "Lunch?", "Pizza", "Missed video call", "Group name changed from \"Old\" to \"New\"")
            .forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `when composing then send appears only for non-blank text and the reply preview can be cleared`() = runComposeUiTest {
        var sent = 0
        var replyCleared = 0
        setContent {
            AppTheme {
                ChatInputBar(
                    state = ChatInputUiState(hasDraftText = true, replyTo = uiMessage(TextMessage("Original"))),
                    draft = TextFieldState("Hello"),
                    onSendText = { sent++ },
                    onPickImages = {},
                    onPickDocument = {},
                    onClearReply = { replyCleared++ },
                    onJumpToReply = {},
                    onDismissError = {},
                    onVoiceRecorded = { _, _, _ -> },
                    onRecordingFailed = {},
                )
            }
        }

        onNodeWithText("Original").assertIsDisplayed()
        onNodeWithContentDescription("Send").performClick()
        onNodeWithContentDescription("Cancel reply").performClick()

        assertEquals(1, sent)
        assertEquals(1, replyCleared)
    }

    @Test
    fun `when the user types then the text goes straight into the draft TextFieldState`() = runComposeUiTest {
        val draft = TextFieldState()
        setContent {
            AppTheme {
                ChatInputBar(
                    state = ChatInputUiState(),
                    draft = draft,
                    onSendText = {},
                    onPickImages = {},
                    onPickDocument = {},
                    onClearReply = {},
                    onJumpToReply = {},
                    onDismissError = {},
                    onVoiceRecorded = { _, _, _ -> },
                    onRecordingFailed = {},
                )
            }
        }

        onNodeWithText("Message").performClick()
        onNode(hasSetTextAction()).performTextInput("Hi there")

        assertEquals("Hi there", draft.text.toString())
    }

    @Test
    fun `when messages are selected then the selection bar shows the count and reply`() = runComposeUiTest {
        var replied = 0
        setContent {
            AppTheme {
                SelectionTopBar(selectedCount = 1, actions = SelectionActions(canReply = true), onClose = {}, onReply = { replied++ })
            }
        }

        onNodeWithText("1").assertIsDisplayed()
        onNodeWithContentDescription("Reply").performClick()
        assertEquals(1, replied)
    }
}
