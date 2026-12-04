package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import com.techullurgy.howzapp.core.presentation.animation.bouncyClickable
import com.techullurgy.howzapp.core.presentation.effects.glass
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.arrow_back
import com.techullurgy.howzapp.core.presentation.theme.icons.more_vert

/**
 * The app's top bar: a floating glass pill under the status bar with an optional round back button ([onBack]), a
 * [title] that slides in when it changes, and trailing [actions].
 */
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val motion = AppThemeProvider.motion
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .glass(shape = AppThemeProvider.shapes.card, fill = AppThemeProvider.colors.topBarBackgroundColor)
            .height(60.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(AppThemeProvider.shapes.button)
                    .background(AppThemeProvider.colors.primaryColor.copy(alpha = 0.14f))
                    .bouncyClickable(onClickLabel = "Back", onClick = onBack),
            ) {
                AppIcon(imageVector = arrow_back, contentDescription = "Back")
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        AnimatedContent(
            targetState = title,
            transitionSpec = {
                (slideInVertically(motion.spatial()) { it / 2 } + fadeIn(motion.effects())) togetherWith
                    (slideOutVertically(motion.spatial()) { -it / 2 } + fadeOut(motion.effects()))
            },
            label = "topBarTitle",
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
        ) { text ->
            AppText(
                text = text,
                style = AppThemeProvider.typography.headline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            actions()
        }
        Spacer(Modifier.width(4.dp))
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
