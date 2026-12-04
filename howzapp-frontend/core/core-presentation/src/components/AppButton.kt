package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import com.techullurgy.howzapp.core.presentation.animation.bouncyClickable
import com.techullurgy.howzapp.core.presentation.effects.brandGradient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/** How an [AppButton] is drawn: filled with the brand gradient, or text only. */
enum class AppButtonStyle { Filled, Text }

/**
 * The app's button: a brand-gradient pill (or plain text) that squishes when pressed. While [loading] the label morphs
 * into a spinner and clicks are ignored; when not [enabled] it is dimmed. [destructive] uses the error colour
 * (sign out, discard).
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppButtonStyle = AppButtonStyle.Filled,
    enabled: Boolean = true,
    loading: Boolean = false,
    destructive: Boolean = false,
) {
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    val shape = AppThemeProvider.shapes.button
    val filled = style == AppButtonStyle.Filled
    val textColor = when {
        filled -> colors.onPrimaryColor
        destructive -> colors.errorColor
        else -> colors.primaryColor
    }
    val fill = when {
        !filled -> null
        destructive -> Brush.linearGradient(listOf(colors.errorColor, colors.tertiaryColor))
        else -> brandGradient()
    }
    val alpha by animateFloatAsState(if (enabled) 1f else 0.4f, motion.effects(), label = "buttonAlpha")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { this.alpha = alpha }
            .clip(shape)
            .then(if (fill != null) Modifier.background(fill, shape) else Modifier)
            .bouncyClickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        AnimatedContent(
            targetState = loading,
            transitionSpec = { (fadeIn(motion.effects()) + scaleIn(motion.spatial(), initialScale = 0.6f)) togetherWith fadeOut(motion.effects()) },
            label = "buttonLoading",
        ) { isLoading ->
            if (isLoading) {
                CircularProgressIndicator(color = textColor, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                AppText(text, style = AppThemeProvider.typography.label.copy(fontSize = 16.sp, color = textColor))
            }
        }
    }
}

private data class AppButtonPreviewState(
    val style: AppButtonStyle = AppButtonStyle.Filled,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val destructive: Boolean = false,
    val dark: Boolean = false,
)

private class AppButtonPreviewProvider : PreviewParameterProvider<AppButtonPreviewState> {
    override val values = sequenceOf(
        AppButtonPreviewState(),
        AppButtonPreviewState(enabled = false),
        AppButtonPreviewState(loading = true),
        AppButtonPreviewState(style = AppButtonStyle.Text),
        AppButtonPreviewState(style = AppButtonStyle.Text, destructive = true),
        AppButtonPreviewState(dark = true),
    )
}

@Preview
@Composable
private fun AppButtonPreview(@PreviewParameter(AppButtonPreviewProvider::class) state: AppButtonPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AppButton(
            text = if (state.destructive) "Sign out" else "Next",
            onClick = {},
            style = state.style,
            enabled = state.enabled,
            loading = state.loading,
            destructive = state.destructive,
        )
    }
}

