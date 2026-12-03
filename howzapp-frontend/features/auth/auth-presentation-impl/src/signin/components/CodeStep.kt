package com.techullurgy.howzapp.feature.auth.presentation.impl.signin.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTextField
import com.techullurgy.howzapp.feature.auth.presentation.impl.signin.SignInViewModel

/** Code step: the 6-digit code sent to [phone], "Verify", resend (after [resendInSeconds]) and "Wrong number?". */
@Composable
internal fun CodeStep(
    phone: String,
    code: TextFieldState,
    canSubmit: Boolean,
    isBusy: Boolean,
    resendInSeconds: Int,
    error: String?,
    onSubmit: () -> Unit,
    onResend: () -> Unit,
    onChangeNumber: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        AppText(
            "Enter the 6-digit code sent to $phone.",
            style = TextStyle(fontSize = 15.sp, color = LocalContentColor.current.copy(alpha = 0.8f)),
        )
        AppTextField(
            state = code,
            label = "Code",
            placeholder = "••••••",
            error = error,
            enabled = !isBusy,
            inputTransformation = InputTransformation.maxLength(SignInViewModel.CODE_LENGTH),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            textStyle = TextStyle(fontSize = 24.sp, letterSpacing = 8.sp, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().testTag(SignInTestTags.CODE),
        )
        AppButton(
            text = "Verify",
            onClick = onSubmit,
            enabled = canSubmit,
            loading = isBusy,
            modifier = Modifier.fillMaxWidth().testTag(SignInTestTags.SUBMIT_CODE),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppButton(
                text = if (resendInSeconds > 0) "Resend in ${resendInSeconds}s" else "Resend code",
                onClick = onResend,
                style = AppButtonStyle.Text,
                enabled = resendInSeconds == 0 && !isBusy,
                modifier = Modifier.testTag(SignInTestTags.RESEND),
            )
            AppButton(
                text = "Wrong number?",
                onClick = onChangeNumber,
                style = AppButtonStyle.Text,
                enabled = !isBusy,
            )
        }
    }
}

private data class CodeStepPreviewState(
    val code: String,
    val canSubmit: Boolean,
    val resendInSeconds: Int,
    val isBusy: Boolean = false,
    val error: String? = null,
    val dark: Boolean = false,
)

private class CodeStepPreviewProvider : PreviewParameterProvider<CodeStepPreviewState> {
    override val values = sequenceOf(
        CodeStepPreviewState("", canSubmit = false, resendInSeconds = 30),
        CodeStepPreviewState("123456", canSubmit = true, resendInSeconds = 12),
        CodeStepPreviewState("123456", canSubmit = false, resendInSeconds = 0, isBusy = true),
        CodeStepPreviewState("111111", canSubmit = true, resendInSeconds = 0, error = "That code is not right. Check it and try again."),
        CodeStepPreviewState("", canSubmit = false, resendInSeconds = 0, dark = true),
    )
}

@Preview
@Composable
private fun CodeStepPreview(@PreviewParameter(CodeStepPreviewProvider::class) state: CodeStepPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        CodeStep(
            phone = "+919876543210",
            code = rememberTextFieldState(state.code),
            canSubmit = state.canSubmit,
            isBusy = state.isBusy,
            resendInSeconds = state.resendInSeconds,
            error = state.error,
            onSubmit = {},
            onResend = {},
            onChangeNumber = {},
        )
    }
}
