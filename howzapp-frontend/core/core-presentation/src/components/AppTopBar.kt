package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.arrow_back
import com.techullurgy.howzapp.core.presentation.theme.icons.more_vert

/**
 * The app's plain top bar: an optional back arrow ([onBack]), a [title] and trailing [actions], on the theme's
 * top-bar colour.
 */
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppThemeProvider.colors.topBarBackgroundColor)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            AppIcon(
                imageVector = arrow_back,
                contentDescription = "Back",
                modifier = Modifier.clickable(onClick = onBack).padding(8.dp),
            )
        } else {
            Spacer(Modifier.width(8.dp))
        }
        AppText(
            text = title,
            style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            actions()
        }
    }
}

private data class AppTopBarPreviewState(
    val title: String,
    val withBack: Boolean,
    val withAction: Boolean,
    val dark: Boolean = false,
)

private class AppTopBarPreviewProvider : PreviewParameterProvider<AppTopBarPreviewState> {
    override val values = sequenceOf(
        AppTopBarPreviewState("Settings", withBack = false, withAction = false),
        AppTopBarPreviewState("Profile", withBack = true, withAction = false),
        AppTopBarPreviewState("Privacy", withBack = true, withAction = true),
        AppTopBarPreviewState("A very long title that does not fit on one line at all", withBack = true, withAction = true),
        AppTopBarPreviewState("Profile", withBack = true, withAction = false, dark = true),
    )
}

@Preview
@Composable
private fun AppTopBarPreview(@PreviewParameter(AppTopBarPreviewProvider::class) state: AppTopBarPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AppTopBar(
            title = state.title,
            onBack = if (state.withBack) ({}) else null,
            actions = { if (state.withAction) AppIcon(more_vert, contentDescription = null) },
        )
    }
}
