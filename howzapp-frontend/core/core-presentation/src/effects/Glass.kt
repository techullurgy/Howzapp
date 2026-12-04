package com.techullurgy.howzapp.core.presentation.effects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * A frosted-glass surface: a translucent [fill] clipped to [shape] with a light hairline that fades from the top-left
 * corner, so the mesh shows through and the edge catches the light.
 */
@Composable
fun Modifier.glass(
    shape: Shape = AppThemeProvider.shapes.card,
    fill: Color = AppThemeProvider.colors.surfaceColor,
    borderWidth: Dp = 1.dp,
): Modifier {
    val edge = AppThemeProvider.colors.surfaceBorderColor
    return this
        .clip(shape)
        .background(fill, shape)
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(listOf(edge, edge.copy(alpha = edge.alpha * 0.15f), edge.copy(alpha = edge.alpha * 0.5f))),
            shape = shape,
        )
}

/** The brand gradient (primary → tertiary), for filled buttons, your bubbles and highlights. */
@Composable
fun brandGradient(): Brush {
    val colors = AppThemeProvider.colors
    return Brush.linearGradient(listOf(colors.primaryColor, colors.tertiaryColor))
}

private class GlassPreviewProvider : PreviewParameterProvider<Boolean> {
    override val values = sequenceOf(false, true)
}

@Preview
@Composable
private fun GlassPreview(@PreviewParameter(GlassPreviewProvider::class) dark: Boolean) {
    AppPreview(isDarkTheme = dark) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(12.dp)) {
            Box(Modifier.size(width = 220.dp, height = 80.dp).glass(), contentAlignment = Alignment.Center) { AppText("Glass card") }
            Box(
                Modifier.size(width = 220.dp, height = 48.dp).background(brandGradient(), AppThemeProvider.shapes.button),
                contentAlignment = Alignment.Center,
            ) { AppText("Brand gradient", style = AppThemeProvider.typography.label.copy(color = AppThemeProvider.colors.onPrimaryColor)) }
        }
    }
}
