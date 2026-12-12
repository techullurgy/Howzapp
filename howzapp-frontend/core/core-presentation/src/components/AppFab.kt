package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.techullurgy.howzapp.core.presentation.animation.bouncyClickable
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.group_add

/**
 * The app's floating action button: a glowing gradient blob whose colours slowly rotate (an infinite transition that
 * only redraws). With [expanded] its [label] slides out next to the [icon]; collapse it while the list scrolls.
 */
@Composable
fun AppFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    expanded: Boolean = label != null,
) {
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    val shape = AppThemeProvider.shapes.fab
    val spin: State<Float> = if (motion.enabled && !LocalInspectionMode.current) {
        rememberInfiniteTransition(label = "fab").animateFloat(0f, 1f, infiniteRepeatable(tween(motion.meshCycleMillis / 3)), label = "fabSpin")
    } else {
        remember { mutableFloatStateOf(0.25f) }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .dropShadow(shape) {
                radius = 18.dp.toPx()
                color = colors.primaryColor
                alpha = 0.45f
                offset = Offset(0f, 6.dp.toPx())
            }
            .clip(shape)
            .drawBehind {
                // A gradient whose direction turns with the spin: the light seems to circle the button.
                val angle = spin.value * 2 * PI.toFloat()
                val dx = cos(angle) * size.width / 2
                val dy = sin(angle) * size.height / 2
                drawRect(
                    Brush.linearGradient(
                        listOf(colors.primaryColor, colors.tertiaryColor, colors.secondaryColor),
                        start = center.copy(x = center.x - dx, y = center.y - dy),
                        end = center.copy(x = center.x + dx, y = center.y + dy),
                    )
                )
            }
            .bouncyClickable(onClickLabel = contentDescription, onClick = onClick)
            .defaultMinSize(minWidth = 60.dp, minHeight = 60.dp)
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        AppIcon(icon, contentDescription = contentDescription, tint = colors.onPrimaryColor)
        AnimatedVisibility(
            visible = expanded && label != null,
            enter = fadeIn(motion.effects()) + expandHorizontally(motion.spatial()),
            exit = fadeOut(motion.effects()) + shrinkHorizontally(motion.spatial()),
        ) {
            Row {
                Spacer(Modifier.width(10.dp))
                AppText(label.orEmpty(), style = AppThemeProvider.typography.label.copy(color = colors.onPrimaryColor))
            }
        }
    }
}

private data class AppFabPreviewState(val expanded: Boolean, val dark: Boolean = false)

private class AppFabPreviewProvider : PreviewParameterProvider<AppFabPreviewState> {
    override val values = sequenceOf(AppFabPreviewState(false), AppFabPreviewState(true), AppFabPreviewState(true, dark = true))
}

@Preview
@Composable
private fun AppFabPreview(@PreviewParameter(AppFabPreviewProvider::class) state: AppFabPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AppFab(group_add, "New group", onClick = {}, label = "New group", expanded = state.expanded, modifier = Modifier.padding(12.dp))
    }
}
