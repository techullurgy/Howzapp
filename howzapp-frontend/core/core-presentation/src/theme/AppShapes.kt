package com.techullurgy.howzapp.core.presentation.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText

/**
 * Every shape of the app in one place. Components read them through `AppThemeProvider.shapes`, so swapping a preset
 * ([Organic], [Rounded], [Geometric]) or one field reshapes the whole app.
 *
 * @param avatar profile pictures and initials.
 * @param card glass cards (conversation tiles, sections, dialogs).
 * @param button buttons and the composer's round actions.
 * @param chip chips, tabs and badges.
 * @param field text fields and the message composer.
 * @param fab floating action buttons.
 * @param bubbleCorner the corner radius of message bubbles; [bubbleTailCorner] the radius of the corner a bubble
 *   points from (the first message of a run).
 */
@Immutable
data class AppShapes(
    val name: String,
    val avatar: Shape,
    val card: Shape,
    val button: Shape,
    val chip: Shape,
    val field: Shape,
    val fab: Shape,
    val bubbleCorner: Dp,
    val bubbleTailCorner: Dp,
    /** True for cut (angular) corners instead of rounded ones, for bubbles too. */
    val cutCorners: Boolean = false,
) {
    /** The shape of a message bubble: [mine] points right, else left; with [tail] one top corner is tight. */
    fun bubble(mine: Boolean, tail: Boolean): Shape {
        val big = bubbleCorner
        val small = if (tail) bubbleTailCorner else bubbleCorner * 0.45f
        return corners(
            topStart = if (mine) big else small,
            topEnd = if (mine) small else big,
            bottomEnd = if (mine) bubbleCorner * 0.45f else big,
            bottomStart = if (mine) big else bubbleCorner * 0.45f,
        )
    }

    private fun corners(topStart: Dp, topEnd: Dp, bottomEnd: Dp, bottomStart: Dp): CornerBasedShape =
        if (cutCorners) CutCornerShape(topStart * 0.5f, topEnd * 0.5f, bottomEnd * 0.5f, bottomStart * 0.5f)
        else RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    companion object {
        /** Leaf-shaped avatars, asymmetric cards and soft bubbles. The default. */
        val Organic = AppShapes(
            name = "Organic",
            avatar = RoundedCornerShape(topStartPercent = 50, topEndPercent = 22, bottomEndPercent = 50, bottomStartPercent = 22),
            card = RoundedCornerShape(topStart = 28.dp, topEnd = 10.dp, bottomEnd = 28.dp, bottomStart = 28.dp),
            button = RoundedCornerShape(50),
            chip = RoundedCornerShape(topStart = 14.dp, topEnd = 6.dp, bottomEnd = 14.dp, bottomStart = 14.dp),
            field = RoundedCornerShape(22.dp),
            fab = RoundedCornerShape(topStart = 24.dp, topEnd = 8.dp, bottomEnd = 24.dp, bottomStart = 24.dp),
            bubbleCorner = 22.dp,
            bubbleTailCorner = 4.dp,
        )

        /** Circles and evenly rounded corners: a calmer, classic look. */
        val Rounded = AppShapes(
            name = "Rounded",
            avatar = CircleShape,
            card = RoundedCornerShape(20.dp),
            button = RoundedCornerShape(50),
            chip = RoundedCornerShape(50),
            field = RoundedCornerShape(50),
            fab = CircleShape,
            bubbleCorner = 18.dp,
            bubbleTailCorner = 6.dp,
        )

        /** Cut corners everywhere: sharp and techy. */
        val Geometric = AppShapes(
            name = "Geometric",
            avatar = CutCornerShape(30),
            card = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp),
            button = CutCornerShape(12.dp),
            chip = CutCornerShape(8.dp),
            field = CutCornerShape(10.dp),
            fab = CutCornerShape(30),
            bubbleCorner = 20.dp,
            bubbleTailCorner = 0.dp,
            cutCorners = true,
        )

        val All: List<AppShapes> = listOf(Organic, Rounded, Geometric)
    }
}

private class AppShapesPreviewProvider : PreviewParameterProvider<AppShapes> {
    override val values = AppShapes.All.asSequence()
}

/** Each shape of every preset, filled with the brand colour. */
@Preview
@Composable
private fun AppShapesPreview(@PreviewParameter(AppShapesPreviewProvider::class) shapes: AppShapes) {
    AppPreview {
        val color = AppThemeProvider.colors.primaryColor
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppText(shapes.name)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(shapes.avatar, shapes.card, shapes.button, shapes.chip, shapes.field, shapes.fab)
                    .forEach { Box(Modifier.size(44.dp).background(color, it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to true, true to false, false to true, false to false).forEach { (mine, tail) ->
                    Box(Modifier.size(width = 64.dp, height = 40.dp).background(color, shapes.bubble(mine, tail)))
                }
            }
        }
    }
}
