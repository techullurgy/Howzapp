package com.techullurgy.howzapp.feature.status.presentation.impl.creator.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import kotlinx.coroutines.delay

/** A short notice over the creator; [onShown] is called after a few seconds so it goes away. */
@Composable
internal fun CreatorMessage(
    text: String,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnShown by rememberUpdatedState(onShown)
    LaunchedEffect(text) {
        delay(MESSAGE_MS)
        currentOnShown()
    }
    AppText(
        text = text,
        style = TextStyle(color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xE6212121))
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("creator_message")
    )
}

private const val MESSAGE_MS = 3_500L

@Preview
@Composable
private fun CreatorMessagePreview() {
    AppPreview {
        CreatorMessage("Your previous status is still posting.", onShown = {}, modifier = Modifier.padding(8.dp))
    }
}
