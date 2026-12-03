package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.PersonMessageItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.SenderUi

/** Each media component has its own ViewModel; these check what it shows for each download state and what a tap asks for. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class MediaDownloadUiTest {
    private val downloads = FakeMediaDownloads()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun media(id: String, mime: String = "image/jpeg") =
        Media(MediaId(id), "https://cdn/$id", null, mime, 2_097_152, 10, 10)

    private fun message(content: MessageContent, id: String = "m1") = MessageUiItem(
        id = id,
        conversationId = "c1",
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

    private fun androidx.compose.ui.test.ComposeUiTest.show(vararg messages: MessageUiItem) {
        setContent {
            WithMediaDownloads(downloads) {
                AppTheme {
                    Column {
                        messages.forEach { PersonMessageItem(message = it, anchorDirection = null, modifier = Modifier.width(250.dp)) }
                    }
                }
            }
        }
    }

    @Test
    fun imageNotDownloadedShowsDownloadWithSizeAndTapStartsIt() = runComposeUiTest {
        downloads.set("i1", MediaDownloadStatus.NotDownloaded)
        show(message(ImageMessage(listOf(media("i1")), null)))

        onNodeWithText("2.0 MB").assertIsDisplayed()
        onNodeWithContentDescription("Download").performClick()

        assertEquals(listOf("i1"), downloads.downloads)
    }

    @Test
    fun imageDownloadingShowsCancelAndTapCancels() = runComposeUiTest {
        downloads.set("i1", MediaDownloadStatus.Downloading(0.4f))
        show(message(ImageMessage(listOf(media("i1")), null)))

        onNodeWithContentDescription("Cancel download").performClick()

        assertEquals(listOf("i1"), downloads.cancels)
    }

    @Test
    fun failedImageOffersRetry() = runComposeUiTest {
        downloads.set("i1", MediaDownloadStatus.Failed("HTTP 404"))
        show(message(ImageMessage(listOf(media("i1")), null)))

        onNodeWithContentDescription("Retry download").performClick()

        assertEquals(listOf("i1"), downloads.downloads)
    }

    @Test
    fun eachImageOfAMessageHasItsOwnDownloadState() = runComposeUiTest {
        downloads.set("a", MediaDownloadStatus.Downloaded("/media/c1/a.jpg"))
        downloads.set("b", MediaDownloadStatus.NotDownloaded)
        show(message(ImageMessage(listOf(media("a"), media("b")), null)))

        onNodeWithContentDescription("Download").performClick()

        assertEquals(listOf("b"), downloads.downloads)
    }

    @Test
    fun downloadedImageShowsNoDownloadButton() = runComposeUiTest {
        downloads.set("i1", MediaDownloadStatus.Downloaded("/media/c1/i1.jpg"))
        show(message(ImageMessage(listOf(media("i1")), null)))

        assertTrue(onAllNodesWithContentDescriptionCount("Download") == 0)
    }

    @Test
    fun voiceNoteNeedsDownloadBeforeItCanPlay() = runComposeUiTest {
        downloads.set("v1", MediaDownloadStatus.NotDownloaded)
        show(message(VoiceMessage(media("v1", "audio/mp4"), 3, emptyList())))

        onNodeWithContentDescription("Download").performClick()

        assertEquals(listOf("v1"), downloads.downloads)
    }

    @Test
    fun documentShowsProgressTextAndItsAction() = runComposeUiTest {
        downloads.set("d1", MediaDownloadStatus.Downloading(0.5f))
        show(message(DocumentMessage(media("d1", "application/pdf"), "report.pdf", 2_048, "application/pdf")))

        onNodeWithText("Downloading 50%").assertIsDisplayed()
        onNodeWithContentDescription("Cancel download").performClick()

        assertEquals(listOf("d1"), downloads.cancels)
    }

    @Test
    fun unsupportedPlatformShowsTheImageWithoutADownloadButton() = runComposeUiTest {
        downloads.set("i1", MediaDownloadStatus.Unsupported)
        show(message(ImageMessage(listOf(media("i1")), null)))

        assertTrue(onAllNodesWithContentDescriptionCount("Download") == 0)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.onAllNodesWithContentDescriptionCount(description: String): Int =
        onAllNodesWithContentDescription(description).fetchSemanticsNodes().size
}
