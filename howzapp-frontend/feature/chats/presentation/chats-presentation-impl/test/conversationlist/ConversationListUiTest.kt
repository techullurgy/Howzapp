package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components.ConversationListContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components.ConversationListItem

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ConversationListUiTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun item(
        id: String = "c1",
        title: String = "Alice",
        sender: String? = null,
        text: String = "Hello there",
        unread: Int = 0,
        time: String? = "10:45",
    ) = ConversationListItemUi(id, title, null, ConversationPreviewUi(sender, text), unread, time)

    @Test
    fun `item shows title preview and time`() = runComposeUiTest {
        setContent { AppTheme { ConversationListItem(item(), onClick = {}) } }

        onNodeWithText("Alice").assertIsDisplayed()
        onNodeWithText("Hello there").assertIsDisplayed()
        onNodeWithText("10:45").assertIsDisplayed()
    }

    @Test
    fun `item shows the sender in front of the preview`() = runComposeUiTest {
        setContent { AppTheme { ConversationListItem(item(sender = "You", text = "On my way"), onClick = {}) } }

        onNodeWithText("You: On my way").assertIsDisplayed()
    }

    @Test
    fun `item shows the unread count and caps it at 99+`() = runComposeUiTest {
        setContent {
            AppTheme {
                ConversationListItem(item(unread = 5), onClick = {})
                ConversationListItem(item(id = "c2", title = "Bob", unread = 250), onClick = {})
            }
        }

        onNodeWithText("5").assertIsDisplayed()
        onNodeWithText("99+").assertIsDisplayed()
    }

    @Test
    fun `item without unread messages shows no count`() = runComposeUiTest {
        setContent { AppTheme { ConversationListItem(item(unread = 0), onClick = {}) } }

        onNodeWithText("0").assertDoesNotExist()
    }

    @Test
    fun `item without a time shows none`() = runComposeUiTest {
        setContent { AppTheme { ConversationListItem(item(time = null), onClick = {}) } }

        onNodeWithText("10:45").assertDoesNotExist()
    }

    @Test
    fun `item without a picture shows the first letter of the title`() = runComposeUiTest {
        setContent { AppTheme { ConversationListItem(item(title = "weekend trip"), onClick = {}) } }

        onNodeWithText("W").assertIsDisplayed()
    }

    @Test
    fun `clicking an item opens its conversation`() = runComposeUiTest {
        val opened = mutableListOf<String>()
        setContent {
            AppTheme {
                ConversationListContent(
                    state = ConversationListUiState(
                        isLoading = false,
                        items = listOf(item("c1", "Alice"), item("c2", "Bob"))
                    ),
                    onOpenConversation = { opened += it }
                )
            }
        }

        onNodeWithText("Bob").performClick()

        assertEquals(listOf("c2"), opened)
    }

    @Test
    fun `empty list shows the empty message`() = runComposeUiTest {
        setContent {
            AppTheme { ConversationListContent(ConversationListUiState(isLoading = false), onOpenConversation = {}) }
        }

        onNodeWithText("No conversations yet").assertIsDisplayed()
    }

    @Test
    fun `loading list shows neither items nor the empty message`() = runComposeUiTest {
        setContent {
            AppTheme { ConversationListContent(ConversationListUiState(isLoading = true), onOpenConversation = {}) }
        }

        onNodeWithText("No conversations yet").assertDoesNotExist()
    }
}
