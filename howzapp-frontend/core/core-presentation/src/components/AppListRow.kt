package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.chevron_right
import com.techullurgy.howzapp.core.presentation.theme.icons.lock
import com.techullurgy.howzapp.core.presentation.theme.icons.logout

/**
 * One row of a settings-style list: optional leading [icon] on a tinted chip, a [title] with an optional [subtitle], and a chevron
 * when it opens something ([showChevron]). [destructive] draws it in the error colour.
 */
@Composable
fun AppListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    showChevron: Boolean = false,
    destructive: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val color: Color = if (destructive) AppThemeProvider.colors.errorColor else LocalContentColor.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (icon != null) {
            val tint = if (destructive) color else AppThemeProvider.colors.primaryColor
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).background(tint.copy(alpha = 0.14f), AppThemeProvider.shapes.chip),
            ) {
                AppIcon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            AppText(title, style = AppThemeProvider.typography.title.copy(color = color), maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                AppText(it, style = TextStyle(fontSize = 13.sp, color = color.copy(alpha = 0.7f)), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (showChevron) AppIcon(chevron_right, contentDescription = null, tint = color.copy(alpha = 0.6f))
    }
}

private data class AppListRowPreviewState(
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector? = null,
    val chevron: Boolean = false,
    val destructive: Boolean = false,
    val dark: Boolean = false,
)

private class AppListRowPreviewProvider : PreviewParameterProvider<AppListRowPreviewState> {
    override val values = sequenceOf(
        AppListRowPreviewState("Privacy", "Last seen, profile photo, about", icon = lock, chevron = true),
        AppListRowPreviewState("Last seen", "My contacts"),
        AppListRowPreviewState("Sign out", icon = logout, destructive = true),
        AppListRowPreviewState("Privacy", "Last seen, profile photo, about", icon = lock, chevron = true, dark = true),
    )
}

@Preview
@Composable
private fun AppListRowPreview(@PreviewParameter(AppListRowPreviewProvider::class) state: AppListRowPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AppListRow(
            title = state.title,
            subtitle = state.subtitle,
            icon = state.icon,
            showChevron = state.chevron,
            destructive = state.destructive,
            onClick = {},
            modifier = Modifier.width(320.dp),
        )
    }
}
