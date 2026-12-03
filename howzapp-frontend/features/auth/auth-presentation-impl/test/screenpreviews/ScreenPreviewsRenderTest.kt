package com.techullurgy.howzapp.feature.auth.presentation.impl.screenpreviews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Draws every case of every auth screen preview, so a preview that crashes fails the build instead of only the
 * preview pane. Also checks that each case has a distinct display name in the light and dark theme.
 */
@OptIn(ExperimentalTestApi::class)
class ScreenPreviewsRenderTest {

    private fun <T> renderAll(provider: ScreenPreviewParameterProvider<T>, body: @Composable (ScreenPreviewCase<T>) -> Unit) =
        runComposeUiTest {
            val cases = provider.values.toList()
            val names = cases.indices.map { provider.getDisplayName(it) }
            assertEquals(cases.map { it.name }, names)
            assertEquals(names.size, names.toSet().size, "display names must be unique")
            assertTrue(cases.any { it.isDarkTheme } && cases.any { !it.isDarkTheme })

            var current by mutableStateOf(cases.first())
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
    fun `every sign-in screen state renders`() = renderAll(SignInScreenStates()) { SignInScreenPreviewBody(it) }
}
