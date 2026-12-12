package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.techullurgy.howzapp.core.presentation.effects.AppMeshBackground
import com.techullurgy.howzapp.core.presentation.effects.glass
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/** What an [AppScaffold] draws behind its content. */
enum class AppBackdrop {
    /** The design's animated mesh gradient (`AppMeshBackground`) over the container colour. */
    Mesh,

    /** Just the container colour. */
    Plain,
}

/**
 * A Material [Scaffold] laid over the app's [backdrop]: the animated mesh by default, so bars and cards drawn as glass
 * let it shine through. [containerColor] is the canvas under the mesh (or the whole background for [AppBackdrop.Plain]).
 */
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
    backdrop: AppBackdrop = AppBackdrop.Mesh,
    content: @Composable (PaddingValues) -> Unit
) {
    Box(modifier.background(containerColor)) {
        if (backdrop == AppBackdrop.Mesh) AppMeshBackground(Modifier.matchParentSize())
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = topBar,
            bottomBar = bottomBar,
            snackbarHost = snackbarHost,
            floatingActionButton = floatingActionButton,
            floatingActionButtonPosition = floatingActionButtonPosition,
            containerColor = Color.Transparent,
            contentColor = contentColor,
            contentWindowInsets = contentWindowInsets,
            content = content
        )
    }
}

private data class AppScaffoldPreviewState(
    val withTopBar: Boolean,
    val withBottomBar: Boolean,
    val dark: Boolean = false,
    val backdrop: AppBackdrop = AppBackdrop.Mesh,
)

private class AppScaffoldPreviewProvider : PreviewParameterProvider<AppScaffoldPreviewState> {
    override val values = sequenceOf(
        AppScaffoldPreviewState(withTopBar = false, withBottomBar = false),
        AppScaffoldPreviewState(withTopBar = true, withBottomBar = true),
        AppScaffoldPreviewState(withTopBar = true, withBottomBar = true, dark = true),
        AppScaffoldPreviewState(withTopBar = true, withBottomBar = false, backdrop = AppBackdrop.Plain),
    )
}

@Preview
@Composable
private fun AppScaffoldPreview(@PreviewParameter(AppScaffoldPreviewProvider::class) state: AppScaffoldPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AppScaffold(
            modifier = Modifier.size(width = 240.dp, height = 320.dp),
            topBar = {
                if (state.withTopBar) AppTopBar("Top bar")
            },
            bottomBar = {
                if (state.withBottomBar) {
                    Box(Modifier.fillMaxWidth().height(48.dp).padding(8.dp).glass()) { AppText("Bottom bar", modifier = Modifier.padding(8.dp)) }
                }
            },
            containerColor = AppThemeProvider.colors.backgroundColor,
            backdrop = state.backdrop,
        ) { padding -> AppText("Content", modifier = Modifier.padding(padding).padding(8.dp)) }
    }
}
