package com.techullurgy.howzapp.root.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.effects.AppMeshBackground
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/** Content of the Calls tab until a calls feature exists. */
@Composable
internal fun CallsPlaceholderScreen(modifier: Modifier = Modifier) {
    AppMeshBackground(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            AppAvatar(url = null, name = "Calls", modifier = Modifier.size(96.dp), size = 96.dp)
            AppText("Calls", style = AppThemeProvider.typography.display)
            AppText(
                "Calls are not available yet",
                style = AppThemeProvider.typography.body.copy(color = AppThemeProvider.colors.mutedContentColor, textAlign = TextAlign.Center),
            )
        }
    }
}

@Preview
@Composable
private fun CallsPlaceholderScreenPreview() {
    AppPreview { CallsPlaceholderScreen() }
}
