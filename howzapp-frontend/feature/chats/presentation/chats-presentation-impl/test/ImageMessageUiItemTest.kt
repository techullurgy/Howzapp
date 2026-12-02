package com.techullurgy.howzapp.feature.chats.presentation.impl

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.assertEquals
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.presentation.impl.components.ImageMessageUiItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ImageMessageUiItemTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when image message has 6 images and caption then renders plus 2 overlay and caption`() = runComposeUiTest {
        val message = ImageMessage(
            medias = (1..6).map { i ->
                Media(
                    id = MediaId("m_$i"),
                    url = "https://cdn.example.com/img_$i.jpg",
                    thumbnailUrl = null,
                    mimeType = "image/jpeg",
                    sizeBytes = 100L,
                    width = 200,
                    height = 200
                )
            },
            caption = "Vacation album"
        )

        setContent {
            AppTheme {
                ImageMessageUiItem(
                    item = message,
                    modifier = Modifier.width(200.dp)
                )
            }
        }

        waitForIdle()
        onNodeWithText("+2").assertIsDisplayed()
        onNodeWithText("Vacation album").assertIsDisplayed()
    }

    @Test
    fun `when image message has 1 to 4 images then renders without overflow overlay`() {
        (1..4).forEach { count ->
            runComposeUiTest {
                val message = ImageMessage(
                    medias = (1..count).map { i ->
                        Media(
                            id = MediaId("m_$i"),
                            url = "https://cdn.example.com/img_$i.jpg",
                            thumbnailUrl = null,
                            mimeType = "image/jpeg",
                            sizeBytes = 100L,
                            width = 200,
                            height = 200
                        )
                    },
                    caption = "Count $count"
                )

                setContent {
                    AppTheme {
                        ImageMessageUiItem(
                            item = message,
                            modifier = Modifier.width(200.dp)
                        )
                    }
                }

                waitForIdle()
                onNodeWithText("Count $count").assertIsDisplayed()
                assertEquals(
                    0,
                    onAllNodesWithText("+", substring = true).fetchSemanticsNodes().size
                )
            }
        }
    }

    @Test
    fun `when caption is null or blank then does not render caption text`() {
        listOf(null, "", "   ").forEach { blankCaption ->
            runComposeUiTest {
                val message = ImageMessage(
                    medias = (1..5).map { i ->
                        Media(
                            id = MediaId("m_$i"),
                            url = "https://cdn.example.com/img_$i.jpg",
                            thumbnailUrl = null,
                            mimeType = "image/jpeg",
                            sizeBytes = 100L,
                            width = 200,
                            height = 200
                        )
                    },
                    caption = blankCaption
                )

                setContent {
                    AppTheme {
                        ImageMessageUiItem(
                            item = message,
                            modifier = Modifier.width(200.dp)
                        )
                    }
                }

                waitForIdle()
                onNodeWithText("+1").assertIsDisplayed()
                if (blankCaption != null) {
                    assertEquals(
                        0,
                        onAllNodesWithText(blankCaption).fetchSemanticsNodes().size
                    )
                }
            }
        }
    }
}
