package com.techullurgy.howzapp.feature.auth.presentation.impl.signin

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.auth.presentation.impl.signin.components.SignInTestTags
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SignInUiTest {

    private class Calls {
        var submitPhone = 0
        var submitCode = 0
        var resend = 0
        var changeNumber = 0
    }

    private fun render(state: SignInUiState, calls: Calls = Calls()) = calls.also {
        runComposeUiTest {
            setContent {
                AppTheme {
                    SignInScreenContent(
                        state = state,
                        countryCode = rememberTextFieldState("+91"),
                        number = rememberTextFieldState("9876543210"),
                        code = rememberTextFieldState(),
                        onSubmitPhone = { calls.submitPhone++ },
                        onSubmitCode = { calls.submitCode++ },
                        onResendCode = { calls.resend++ },
                        onChangeNumber = { calls.changeNumber++ },
                    )
                }
            }
            when (state.step) {
                SignInStep.PHONE -> {
                    val next = onNodeWithTag(SignInTestTags.SUBMIT_PHONE)
                    if (state.canSubmitPhone) next.assertIsEnabled() else next.assertIsNotEnabled()
                    next.performClick()
                }
                SignInStep.CODE -> {
                    onNodeWithText("Enter the 6-digit code sent to ${state.phone}.").assertExists()
                    onNodeWithTag(SignInTestTags.SUBMIT_CODE).performClick()
                    onNodeWithTag(SignInTestTags.RESEND).performClick()
                    onNodeWithText("Wrong number?").performClick()
                    onNodeWithText(if (state.resendInSeconds > 0) "Resend in ${state.resendInSeconds}s" else "Resend code")
                        .assertExists()
                }
            }
            state.error?.let { onNodeWithText(it).assertExists() }
        }
    }

    @Test
    fun `the phone step submits only when the number is valid`() {
        assertEquals(1, render(SignInUiState(canSubmitPhone = true)).submitPhone)
        assertEquals(0, render(SignInUiState(canSubmitPhone = false)).submitPhone)
    }

    @Test
    fun `the phone step shows the error`() {
        render(SignInUiState(error = "No connection. Check your internet and try again."))
    }

    @Test
    fun `the code step verifies and resends only after the countdown`() {
        val waiting = render(SignInUiState(step = SignInStep.CODE, phone = "+919876543210", canSubmitCode = true, resendInSeconds = 20))
        assertEquals(1, waiting.submitCode)
        assertEquals(0, waiting.resend)
        assertEquals(1, waiting.changeNumber)

        val ready = render(SignInUiState(step = SignInStep.CODE, phone = "+919876543210", resendInSeconds = 0))
        assertEquals(0, ready.submitCode)
        assertEquals(1, ready.resend)
    }
}
