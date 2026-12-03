package com.techullurgy.howzapp.feature.auth.presentation.impl.screenpreviews

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.auth.presentation.impl.signin.SignInScreenContent
import com.techullurgy.howzapp.feature.auth.presentation.impl.signin.SignInStep
import com.techullurgy.howzapp.feature.auth.presentation.impl.signin.SignInUiState

/** One sign-in screen state plus what is typed in its fields. */
internal data class SignInScreenCase(
    val state: SignInUiState,
    val countryCode: String = "+91",
    val number: String = "98765 43210",
    val code: String = "",
)

/** Every state of the sign-in screen. */
internal class SignInScreenStates : ScreenPreviewParameterProvider<SignInScreenCase>() {
    private val codeStep = SignInUiState(step = SignInStep.CODE, phone = "+919876543210")

    override val cases = listOf(
        "Phone · empty" shows SignInScreenCase(SignInUiState(), countryCode = "+", number = ""),
        "Phone · ready" shows SignInScreenCase(SignInUiState(canSubmitPhone = true)),
        "Phone · sending code" shows SignInScreenCase(SignInUiState(isBusy = true)),
        "Phone · invalid number" shows SignInScreenCase(
            SignInUiState(error = "Enter a valid phone number with its country code."), number = "123"
        ),
        "Phone · no connection" shows SignInScreenCase(
            SignInUiState(canSubmitPhone = true, error = "No connection. Check your internet and try again.")
        ),
        "Code · waiting to resend" shows SignInScreenCase(codeStep.copy(resendInSeconds = 27)),
        "Code · ready" shows SignInScreenCase(codeStep.copy(canSubmitCode = true, resendInSeconds = 9), code = "482913"),
        "Code · verifying" shows SignInScreenCase(codeStep.copy(isBusy = true), code = "482913"),
        "Code · wrong code" shows SignInScreenCase(
            codeStep.copy(canSubmitCode = true, error = "That code is not right. Check it and try again."), code = "111111"
        ),
        "Code · expired" shows SignInScreenCase(codeStep.copy(error = "This code has expired. Request a new one.")),
        "Code · too many attempts" shows SignInScreenCase(
            codeStep.copy(resendInSeconds = 0, error = "Too many attempts. Try again in a few minutes."), code = "000000"
        ),
    )
}

@Preview
@Composable
private fun SignInScreenPreview(
    @PreviewParameter(SignInScreenStates::class) case: ScreenPreviewCase<SignInScreenCase>,
) = SignInScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun SignInScreenPreviewBody(case: ScreenPreviewCase<SignInScreenCase>) {
    ScreenPreview(case) { c ->
        SignInScreenContent(
            state = c.state,
            countryCode = rememberTextFieldState(c.countryCode),
            number = rememberTextFieldState(c.number),
            code = rememberTextFieldState(c.code),
            onSubmitPhone = {},
            onSubmitCode = {},
            onResendCode = {},
            onChangeNumber = {},
        )
    }
}
