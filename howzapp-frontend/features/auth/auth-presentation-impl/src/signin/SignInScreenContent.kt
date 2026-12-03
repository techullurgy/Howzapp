package com.techullurgy.howzapp.feature.auth.presentation.impl.signin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.auth.presentation.impl.signin.components.CodeStep
import com.techullurgy.howzapp.feature.auth.presentation.impl.signin.components.PhoneStep

/** The whole sign-in screen, stateless: the top bar and the current step. */
@Composable
internal fun SignInScreenContent(
    state: SignInUiState,
    countryCode: TextFieldState,
    number: TextFieldState,
    code: TextFieldState,
    onSubmitPhone: () -> Unit,
    onSubmitCode: () -> Unit,
    onResendCode: () -> Unit,
    onChangeNumber: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = {
            when (state.step) {
                SignInStep.PHONE -> AppTopBar(title = "Your phone number")
                SignInStep.CODE -> AppTopBar(title = "Verify your number", onBack = onChangeNumber)
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            when (state.step) {
                SignInStep.PHONE -> PhoneStep(
                    countryCode = countryCode,
                    number = number,
                    canSubmit = state.canSubmitPhone,
                    isBusy = state.isBusy,
                    error = state.error,
                    onSubmit = onSubmitPhone,
                )
                SignInStep.CODE -> CodeStep(
                    phone = state.phone.orEmpty(),
                    code = code,
                    canSubmit = state.canSubmitCode,
                    isBusy = state.isBusy,
                    resendInSeconds = state.resendInSeconds,
                    error = state.error,
                    onSubmit = onSubmitCode,
                    onResend = onResendCode,
                    onChangeNumber = onChangeNumber,
                )
            }
        }
    }
}

private class SignInContentPreviewProvider : PreviewParameterProvider<SignInUiState> {
    override val values = sequenceOf(
        SignInUiState(),
        SignInUiState(step = SignInStep.CODE, phone = "+919876543210", resendInSeconds = 30),
    )
}

/** Component preview; every screen state is in `screenpreviews/SignInScreenPreview`. */
@Preview
@Composable
private fun SignInScreenContentPreview(@PreviewParameter(SignInContentPreviewProvider::class) state: SignInUiState) {
    AppPreview {
        SignInScreenContent(
            state = state,
            countryCode = rememberTextFieldState("+91"),
            number = rememberTextFieldState("98765 43210"),
            code = rememberTextFieldState(),
            onSubmitPhone = {},
            onSubmitCode = {},
            onResendCode = {},
            onChangeNumber = {},
        )
    }
}
