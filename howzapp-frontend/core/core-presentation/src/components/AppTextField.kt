package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import com.techullurgy.howzapp.core.presentation.effects.brandGradient
import com.techullurgy.howzapp.core.presentation.effects.glass
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
 * The app's single-line or multi-line text field on a [TextFieldState] (owned by the caller's ViewModel): a glass
 * field with an optional [label] above and a [placeholder] while empty. While focused its outline glows in the brand
 * gradient; an [error] tints the outline, shows below, and shakes the field once when it appears.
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
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    val contentColor = LocalContentColor.current
    val shape = AppThemeProvider.shapes.field
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val focus by animateFloatAsState(if (focused) 1f else 0f, motion.effects(), label = "fieldFocus")
    val outline: Brush = when {
        error != null -> SolidColor(colors.errorColor)
        else -> Brush.linearGradient(
            listOf(
                lerp(colors.surfaceBorderColor, colors.primaryColor, focus),
                lerp(colors.surfaceBorderColor, colors.tertiaryColor, focus),
            )
        )
    }

    // Shake once whenever a new error appears.
    val shake = remember { Animatable(0f) }
    LaunchedEffect(error) {
        if (error != null && motion.enabled) {
            shake.animateTo(0f, keyframes {
                durationMillis = 360
                -10f at 50
                9f at 110
                -6f at 170
                4f at 230
                -2f at 290
            })
        }
    }

    Column(
        modifier.graphicsLayer { translationX = shake.value * density },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        label?.let {
            AppText(it, style = AppThemeProvider.typography.caption.copy(color = lerp(colors.mutedContentColor, colors.primaryColor, focus)))
        }
        BasicTextField(
            state = state,
            enabled = enabled,
            textStyle = textStyle.copy(color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f)),
            cursorBrush = brandGradient(),
            keyboardOptions = keyboardOptions,
            inputTransformation = inputTransformation,
            interactionSource = interactions,
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
            modifier = Modifier
                .fillMaxWidth()
                .glass(shape = shape, borderWidth = 0.dp)
                .border((1f + focus).dp, outline, shape),
            decorator = { innerTextField ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    if (state.text.isEmpty() && placeholder != null) {
                        AppText(placeholder, style = textStyle.copy(color = colors.mutedContentColor))
                    }
                    innerTextField()
                }
            },
        )
        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(motion.effects()) + expandVertically(motion.spatial()),
            exit = fadeOut(motion.effects()) + shrinkVertically(motion.spatial()),
        ) {
            // Keep showing the last error while it animates out.
            var shown by remember { mutableStateOf(error.orEmpty()) }
            if (error != null) shown = error
            AppText(shown, style = AppThemeProvider.typography.caption.copy(color = colors.errorColor))
        }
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
