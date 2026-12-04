package com.techullurgy.howzapp.core.presentation.adaptive

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText

/**
 * How wide the space a layout gets is, in the Material window-size buckets: phones in portrait are [Compact],
 * foldables and small tablets [Medium], tablets in landscape and desktop windows [Expanded].
 *
 * It is measured from the layout's own constraints (not the window), so a pane of a two-pane layout or a fixed-size
 * preview gets the class of the space it really has.
 */
enum class WidthClass {
    Compact, Medium, Expanded;

    val isCompact: Boolean get() = this == Compact
    val atLeastMedium: Boolean get() = this != Compact

    companion object {
        val MediumBreakpoint = 600.dp
        val ExpandedBreakpoint = 840.dp

        fun of(width: Dp): WidthClass = when {
            width < MediumBreakpoint -> Compact
            width < ExpandedBreakpoint -> Medium
            else -> Expanded
        }
    }
}

/**
 * A [BoxWithConstraints] that hands its content the [WidthClass] of its width, for screens that rearrange themselves
 * (one column on phones, a grid or two panes on tablets and desktop).
 */
@Composable
fun AdaptiveBox(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxWithConstraintsScope.(WidthClass) -> Unit,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = contentAlignment) {
        content(WidthClass.of(maxWidth))
    }
}

private class AdaptiveBoxPreviewProvider : PreviewParameterProvider<Dp> {
    override val values = sequenceOf(360.dp, 700.dp, 1000.dp)
}

@Preview(widthDp = 1040)
@Composable
private fun AdaptiveBoxPreview(@PreviewParameter(AdaptiveBoxPreviewProvider::class) width: Dp) {
    AppPreview {
        AdaptiveBox(Modifier.size(width = width, height = 80.dp), contentAlignment = Alignment.Center) { AppText("$it") }
    }
}
