package com.techullurgy.howzapp.core.presentation.effects

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.MeshGradientPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.AppDesign
import com.techullurgy.howzapp.core.presentation.theme.AppDesigns
import com.techullurgy.howzapp.core.presentation.theme.AppMeshStyle
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A [Box] whose background is the design's mesh gradient ([MeshGradientPainter]): the palette's mesh colours spread
 * over a grid of `(rows + 1) × (columns + 1)` vertices whose inner points drift slowly on an infinite loop, so the
 * colours flow into each other. A thin scrim of the canvas colour keeps text on top readable.
 *
 * Only drawing is animated: the drift phase is read inside the painter's draw block, so the mesh redraws without
 * recomposing or relaying out anything. It stands still in previews, when the design's motion is disabled, or when
 * [AppMeshStyle.animated] is false.
 */
@Composable
fun AppMeshBackground(
    modifier: Modifier = Modifier,
    colors: List<Color> = AppThemeProvider.colors.meshColors,
    style: AppMeshStyle = AppThemeProvider.mesh,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val motion = AppThemeProvider.motion
    val canvas = AppThemeProvider.colors.backgroundColor
    val animate = style.animated && motion.enabled && !LocalInspectionMode.current
    val phase: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "mesh").animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(motion.meshCycleMillis, easing = LinearEasing)),
            label = "meshPhase",
        )
    } else {
        remember { mutableFloatStateOf(0.6f) }
    }
    val drift = motion.meshDrift
    val rows = style.rows
    val columns = style.columns
    val painter = remember(rows, columns, colors, drift) {
        MeshGradientPainter(rows = rows, columns = columns, hasBicubicColor = true) {
            val t = phase.value
            for (row in 0..rows) {
                for (column in 0..columns) {
                    // Edge vertices only slide along their edge, so the mesh always covers the whole box.
                    val dx = if (column in 1 until columns) drift / columns * sin(t + row * 1.7f + column * 0.9f) else 0f
                    val dy = if (row in 1 until rows) drift / rows * cos(t * 1.3f + column * 1.1f + row * 0.6f) else 0f
                    setVertex(
                        row = row,
                        column = column,
                        position = Offset(column.toFloat() / columns + dx, row.toFloat() / rows + dy),
                        color = colors[meshColorIndex(row, column, columns, colors.size)],
                    )
                }
            }
        }
    }
    Box(
        modifier = modifier
            .paint(painter, sizeToIntrinsics = false, contentScale = ContentScale.FillBounds)
            .drawWithContent {
                if (style.scrim > 0f) drawRect(canvas.copy(alpha = style.scrim.coerceIn(0f, 1f)))
                drawContent()
            },
        contentAlignment = contentAlignment,
        content = content,
    )
}

/** Spreads the colours over the vertices so that neighbours differ (a diagonal walk instead of row by row). */
private fun meshColorIndex(row: Int, column: Int, columns: Int, count: Int): Int =
    ((row * (columns + 2)) + column * 2 + row) % count

private class MeshPreviewProvider : PreviewParameterProvider<Pair<AppDesign, Boolean>> {
    override val values = AppDesigns.All.asSequence().flatMap { sequenceOf(it to false, it to true) }
}

@Preview
@Composable
private fun AppMeshBackgroundPreview(@PreviewParameter(MeshPreviewProvider::class) state: Pair<AppDesign, Boolean>) {
    AppPreview(isDarkTheme = state.second, design = state.first) {
        AppMeshBackground(Modifier.size(width = 240.dp, height = 360.dp))
    }
}
