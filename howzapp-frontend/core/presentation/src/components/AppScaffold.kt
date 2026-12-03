package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

@Composable
fun AppScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets,
        content = content
    )
}

private data class AppScaffoldPreviewState(val withTopBar: Boolean, val withBottomBar: Boolean, val dark: Boolean = false)

private class AppScaffoldPreviewProvider : PreviewParameterProvider<AppScaffoldPreviewState> {
    override val values = sequenceOf(
        AppScaffoldPreviewState(withTopBar = false, withBottomBar = false),
        AppScaffoldPreviewState(withTopBar = true, withBottomBar = true),
        AppScaffoldPreviewState(withTopBar = true, withBottomBar = true, dark = true),
    )
}

@Preview
@Composable
private fun AppScaffoldPreview(@PreviewParameter(AppScaffoldPreviewProvider::class) state: AppScaffoldPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AppScaffold(
            modifier = Modifier.size(width = 240.dp, height = 320.dp),
            topBar = {
                if (state.withTopBar) {
                    Box(Modifier.fillMaxWidth().height(48.dp).background(AppThemeProvider.colors.topBarBackgroundColor)) { AppText("Top bar") }
                }
            },
            bottomBar = {
                if (state.withBottomBar) {
                    Box(Modifier.fillMaxWidth().height(48.dp).background(AppThemeProvider.colors.separatorBackgroundColor)) { AppText("Bottom bar") }
                }
            },
            containerColor = AppThemeProvider.colors.backgroundColor
        ) { padding -> AppText("Content", modifier = Modifier.padding(padding).padding(8.dp)) }
    }
}
