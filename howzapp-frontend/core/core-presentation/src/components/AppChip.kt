package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.animation.bouncyClickable
import com.techullurgy.howzapp.core.presentation.effects.brandGradient
import com.techullurgy.howzapp.core.presentation.effects.glass
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.check_mark

/**
 * A chip for filters, picks and tags, in the design's chip shape. Selected, it fills with the brand gradient and a
 * check mark pops in; unselected it is glass. Made to sit in a `FlexBox` that wraps chips onto new lines.
 */
@Composable
fun AppChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    val shape = AppThemeProvider.shapes.chip
    val contentColor by animateColorAsState(if (selected) colors.onPrimaryColor else colors.contentColor, motion.effects(), label = "chipContent")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .semantics { this.selected = selected }
            .then(
                if (selected) Modifier.clip(shape).background(brandGradient(), shape)
                else Modifier.glass(shape = shape)
            )
            .then(if (onClick != null) Modifier.bouncyClickable(role = Role.Tab, onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(motion.spatial()) + fadeIn(motion.effects()) + expandHorizontally(motion.spatial()),
            exit = scaleOut(motion.effects()) + fadeOut(motion.effects()) + shrinkHorizontally(motion.effects()),
        ) {
            AppIcon(check_mark, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
        }
        if (icon != null) AppIcon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
        AppText(text, style = AppThemeProvider.typography.label.copy(color = contentColor), maxLines = 1)
    }
}

private data class AppChipPreviewState(val text: String, val selected: Boolean, val dark: Boolean = false)

private class AppChipPreviewProvider : PreviewParameterProvider<AppChipPreviewState> {
    override val values = sequenceOf(
        AppChipPreviewState("All", selected = true),
        AppChipPreviewState("Unread", selected = false),
        AppChipPreviewState("All", selected = true, dark = true),
        AppChipPreviewState("Unread", selected = false, dark = true),
    )
}

@Preview
@Composable
private fun AppChipPreview(@PreviewParameter(AppChipPreviewProvider::class) state: AppChipPreviewState) {
    AppPreview(isDarkTheme = state.dark) { AppChip(state.text, selected = state.selected, onClick = {}) }
}
