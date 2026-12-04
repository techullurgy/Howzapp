package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Draws every case of every chats screen preview, so a preview that crashes (or a state a screen
 * can no longer draw) fails the build instead of only the preview pane. Also checks that each case
 * has a distinct display name in the light and dark theme.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ScreenPreviewsRenderTest {

    // LazyPagingItems collects on Dispatchers.Main, which the JVM test runtime does not have.
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun <T> renderAll(provider: ScreenPreviewParameterProvider<T>, body: @Composable (ScreenPreviewCase<T>) -> Unit) =
        runComposeUiTest {
            val cases = provider.values.toList()
            val names = cases.indices.map { provider.getDisplayName(it) }
            assertEquals(cases.map { it.name }, names)
            assertEquals(names.size, names.toSet().size, "display names must be unique")
            assertTrue(cases.any { it.isDarkTheme } && cases.any { !it.isDarkTheme })

            var current by mutableStateOf(cases.first())
            // Rendered as in the preview pane (preview-only paths such as image placeholders and recorders).
            setContent {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    key(current.name) { body(current) }
                }
            }
            cases.forEach { case ->
                current = case
                waitForIdle()
            }
        }

    @Test
    fun `every conversation list screen state renders`() =
        renderAll(ConversationListScreenStates()) { ConversationListScreenPreviewBody(it) }

    @Test
    fun `every conversation screen state renders`() =
        renderAll(ConversationScreenStates()) { ConversationScreenPreviewBody(it) }

    @Test
    fun `every video player screen state renders`() =
        renderAll(VideoMessagePlayerScreenStates()) { VideoMessagePlayerScreenPreviewBody(it) }

    @Test
    fun `every new group screen state renders`() =
        renderAll(NewGroupScreenStates()) { NewGroupScreenPreviewBody(it) }

    @Test
    fun `every group info screen state renders`() =
        renderAll(GroupInfoScreenStates()) { GroupInfoScreenPreviewBody(it) }

    @Test
    fun `every add group members screen state renders`() =
        renderAll(AddGroupMembersScreenStates()) { AddGroupMembersScreenPreviewBody(it) }

    @Test
    fun `every starred messages screen state renders`() =
        renderAll(StarredMessagesScreenStates()) { StarredMessagesScreenPreviewBody(it) }

    @Test
    fun `every create poll screen state renders`() =
        renderAll(CreatePollScreenStates()) { CreatePollScreenPreviewBody(it) }
}
