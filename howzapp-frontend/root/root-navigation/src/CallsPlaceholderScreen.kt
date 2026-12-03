package com.techullurgy.howzapp.root.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

/** Content of the Calls tab until a calls feature exists. */
@Composable
internal fun CallsPlaceholderScreen(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        BasicText("Calls are not available yet")
    }
}

@Preview
@Composable
private fun CallsPlaceholderScreenPreview() {
    CallsPlaceholderScreen()
}
