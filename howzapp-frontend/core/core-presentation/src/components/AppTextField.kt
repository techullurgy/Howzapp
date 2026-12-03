package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * The app's single-line or multi-line text field on a [TextFieldState] (owned by the caller's ViewModel):
 * an optional [label] above, a [placeholder] while empty, and an [error] below that also tints the outline.
 */
@Composable
fun AppTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    inputTransformation: InputTransformation? = null,
    textStyle: TextStyle = TextStyle(fontSize = 18.sp),
) {
    val contentColor = LocalContentColor.current
    val outline = if (error != null) AppThemeProvider.colors.errorColor else contentColor.copy(alpha = 0.4f)
    val shape = RoundedCornerShape(12.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        label?.let { AppText(it, style = TextStyle(fontSize = 13.sp, color = contentColor.copy(alpha = 0.7f))) }
        BasicTextField(
            state = state,
            enabled = enabled,
            textStyle = textStyle.copy(color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f)),
            cursorBrush = SolidColor(contentColor),
            keyboardOptions = keyboardOptions,
            inputTransformation = inputTransformation,
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
            modifier = Modifier
                .fillMaxWidth()
                .background(contentColor.copy(alpha = 0.06f), shape)
                .border(1.dp, outline, shape),
            decorator = { innerTextField ->
                Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    if (state.text.isEmpty() && placeholder != null) {
                        AppText(placeholder, style = textStyle.copy(color = contentColor.copy(alpha = 0.4f)))
                    }
                    innerTextField()
                }
            },
        )
        error?.let { AppText(it, style = TextStyle(fontSize = 13.sp, color = AppThemeProvider.colors.errorColor)) }
    }
}

private data class AppTextFieldPreviewState(
    val text: String,
    val label: String? = "Your name",
    val error: String? = null,
    val enabled: Boolean = true,
    val singleLine: Boolean = true,
    val dark: Boolean = false,
)

private class AppTextFieldPreviewProvider : PreviewParameterProvider<AppTextFieldPreviewState> {
    override val values = sequenceOf(
        AppTextFieldPreviewState(text = ""),
        AppTextFieldPreviewState(text = "Alice"),
        AppTextFieldPreviewState(text = "12", label = "Code", error = "Wrong code. Try again."),
        AppTextFieldPreviewState(text = "Alice", enabled = false),
        AppTextFieldPreviewState(text = "Busy building things.\nBack on Monday.", label = "About", singleLine = false),
        AppTextFieldPreviewState(text = "", label = null),
        AppTextFieldPreviewState(text = "Alice", dark = true),
    )
}

@Preview
@Composable
private fun AppTextFieldPreview(@PreviewParameter(AppTextFieldPreviewProvider::class) state: AppTextFieldPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AppTextField(
            state = rememberTextFieldState(state.text),
            label = state.label,
            placeholder = "Type here",
            error = state.error,
            enabled = state.enabled,
            singleLine = state.singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier.width(280.dp),
        )
    }
}
