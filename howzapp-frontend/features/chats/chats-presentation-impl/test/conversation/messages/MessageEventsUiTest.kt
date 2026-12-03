package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.MESSAGE_REACTIONS_TAG
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.SenderUi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Whole-message gestures leave the list as [MessageEvent]s, not as list parameters. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class MessageEventsUiTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val message = MessageUiItem(
        id = "m2",
        conversationId = "conv_1",
        seqNo = 2L,
        owner = OwnerMetadata.Person.Other(SenderUi("u1", "Alice", "", null), OwnerMetadata.MessageReadStatus.READ),
        content = TextMessage("Hello there"),
        timestamp = Instant.fromEpochMilliseconds(1_000L),
        reactions = emptyList(),
        replyTo = "m1",
        forwarded = false,
        edited = false,
        starred = false,
        deleted = false
    )

    @Test
    fun `when a message is long-pressed or its reply quote tapped then the matching events are sent`() = runComposeUiTest {
        val events = mutableListOf<MessageEvent>()
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalMessageEvents provides { events += it }) {
                    MessagesList(
                        messages = flowOf(PagingData.from(listOf<ListItem>(ListItem.MessageListItem(message))))
                            .collectAsLazyPagingItems()
                    )
                }
            }
        }

        onNodeWithText("Hello there").performTouchInput { longClick() }
        onNodeWithText("Reply to a message", substring = true).performClick()

        assertEquals(
            listOf(MessageEvent.LongPressed(message), MessageEvent.ReplyQuoteClicked("m1")),
            events.filter { it !is MessageEvent.Tapped }
        )
    }

    @Test
    fun `when a message is double-tapped then a DoubleTapped event is sent`() = runComposeUiTest {
        val events = mutableListOf<MessageEvent>()
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalMessageEvents provides { events += it }) {
                    MessagesList(
                        messages = flowOf(PagingData.from(listOf<ListItem>(ListItem.MessageListItem(message))))
                            .collectAsLazyPagingItems()
                    )
                }
            }
        }

        onNodeWithText("Hello there").performTouchInput { doubleClick() }
        waitForIdle()

        assertEquals(listOf<MessageEvent>(MessageEvent.DoubleTapped(message)), events)
    }

    @Test
    fun `when a message has reactions then the badge under it shows them with the total`() = runComposeUiTest {
        val at = Instant.fromEpochMilliseconds(1_000L)
        val reacted = message.copy(
            reactions = listOf(
                MessageReaction("❤️", UserId("a"), at),
                MessageReaction("❤️", UserId("b"), at),
                MessageReaction("😂", UserId("c"), at),
            )
        )
        setContent {
            AppTheme {
                MessagesList(
                    messages = flowOf(PagingData.from(listOf<ListItem>(ListItem.MessageListItem(reacted))))
                        .collectAsLazyPagingItems()
                )
            }
        }

        onNodeWithTag(MESSAGE_REACTIONS_TAG, useUnmergedTree = true).assertTextEquals("❤️😂 3")
    }
}
