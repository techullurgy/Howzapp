package com.techullurgy.howzapp.feature.auth.presentation.impl.signin.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTextField

/** Phone step: country code and number, then "Next" sends the code. */
@Composable
internal fun PhoneStep(
    countryCode: TextFieldState,
    number: TextFieldState,
    canSubmit: Boolean,
    isBusy: Boolean,
    error: String?,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        AppText(
            "Howzapp will send a 6-digit code to this number to confirm it is yours.",
            style = TextStyle(fontSize = 15.sp, color = LocalContentColor.current.copy(alpha = 0.8f)),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(
                state = countryCode,
                label = "Country",
                placeholder = "+1",
                enabled = !isBusy,
                inputTransformation = InputTransformation.maxLength(4),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                modifier = Modifier.width(88.dp).testTag(SignInTestTags.COUNTRY_CODE),
            )
            AppTextField(
                state = number,
                label = "Phone number",
                placeholder = "Phone number",
                error = error,
                enabled = !isBusy,
                inputTransformation = InputTransformation.maxLength(20),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                modifier = Modifier.weight(1f).testTag(SignInTestTags.NUMBER),
            )
        }
        AppButton(
            text = "Next",
            onClick = onSubmit,
            enabled = canSubmit,
            loading = isBusy,
            modifier = Modifier.fillMaxWidth().testTag(SignInTestTags.SUBMIT_PHONE),
        )
    }
}

private data class PhoneStepPreviewState(
    val countryCode: String,
    val number: String,
    val canSubmit: Boolean,
    val isBusy: Boolean = false,
    val error: String? = null,
    val dark: Boolean = false,
)

private class PhoneStepPreviewProvider : PreviewParameterProvider<PhoneStepPreviewState> {
    override val values = sequenceOf(
        PhoneStepPreviewState("+", "", canSubmit = false),
        PhoneStepPreviewState("+91", "98765 43210", canSubmit = true),
        PhoneStepPreviewState("+91", "98765 43210", canSubmit = false, isBusy = true),
        PhoneStepPreviewState("+91", "123", canSubmit = false, error = "Enter a valid phone number with its country code."),
        PhoneStepPreviewState("+91", "98765 43210", canSubmit = true, dark = true),
    )
}

@Preview
@Composable
private fun PhoneStepPreview(@PreviewParameter(PhoneStepPreviewProvider::class) state: PhoneStepPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        PhoneStep(
            countryCode = rememberTextFieldState(state.countryCode),
            number = rememberTextFieldState(state.number),
            canSubmit = state.canSubmit,
            isBusy = state.isBusy,
            error = state.error,
            onSubmit = {},
        )
    }
}
