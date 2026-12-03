package com.techullurgy.howzapp.feature.profile.presentation.impl.settings.components

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/** Confirms signing out, which removes the chats and media stored on this device. */
@Composable
internal fun SignOutDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppThemeProvider.colors.backgroundColor,
        title = { AppText("Sign out?") },
        text = { AppText("Chats, statuses and media stored on this device will be removed. Messages not sent yet are lost.") },
        confirmButton = { AppButton("Sign out", onClick = onConfirm, style = AppButtonStyle.Text, destructive = true) },
        dismissButton = { AppButton("Cancel", onClick = onDismiss, style = AppButtonStyle.Text) },
    )
}

private class SignOutDialogThemeProvider : PreviewParameterProvider<Boolean> {
    override val values = sequenceOf(false, true)
}

@Preview
@Composable
private fun SignOutDialogPreview(@PreviewParameter(SignOutDialogThemeProvider::class) dark: Boolean) {
    AppPreview(isDarkTheme = dark) { SignOutDialog(onConfirm = {}, onDismiss = {}) }
}
