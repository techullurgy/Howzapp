package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata

@Composable
internal fun OwnerMetadata.tint(): Color = when (this) {
    is OwnerMetadata.Person.You -> AppThemeProvider.colors.messageCardYouTintContentColor
    else -> AppThemeProvider.colors.messageCardOtherTintContentColor
}

@Composable
internal fun OwnerMetadata.muted(): Color = when (this) {
    is OwnerMetadata.Person.You -> AppThemeProvider.colors.messageCardYouMutedContentColor
    else -> AppThemeProvider.colors.messageCardOtherMutedContentColor
}
