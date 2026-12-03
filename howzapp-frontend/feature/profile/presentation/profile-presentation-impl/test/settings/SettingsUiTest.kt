package com.techullurgy.howzapp.feature.profile.presentation.impl.settings

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.ProfileTestTags
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SettingsUiTest {

    private val loaded = SettingsUiState(isLoading = false, name = "Alice", about = "Hi", phone = "+919876543210")

    @Test
    fun `rows open the profile and privacy and ask to confirm sign out`() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            AppTheme {
                SettingsScreenContent(
                    state = loaded,
                    onOpenProfile = { calls += "profile" },
                    onOpenPrivacy = { calls += "privacy" },
                    onSignOut = { calls += "signOut" },
                    onConfirmSignOut = {},
                    onDismissSignOut = {},
                )
            }
        }
        onNodeWithTag(ProfileTestTags.SETTINGS_HEADER).performClick()
        onNodeWithText("Privacy").performClick()
        onNodeWithText("Sign out").performClick()
        assertEquals(listOf("profile", "privacy", "signOut"), calls)
    }

    @Test
    fun `the confirmation dialog confirms or cancels`() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            AppTheme {
                SettingsScreenContent(
                    state = loaded.copy(confirmSignOut = true),
                    onOpenProfile = {},
                    onOpenPrivacy = {},
                    onSignOut = {},
                    onConfirmSignOut = { calls += "confirm" },
                    onDismissSignOut = { calls += "dismiss" },
                )
            }
        }
        onNodeWithText("Sign out?").assertExists()
        onNodeWithText("Cancel").performClick()
        assertEquals(listOf("dismiss"), calls)
    }
}
