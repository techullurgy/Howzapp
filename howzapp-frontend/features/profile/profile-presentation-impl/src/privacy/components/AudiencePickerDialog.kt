package com.techullurgy.howzapp.feature.profile.presentation.impl.privacy.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppButton
import com.techullurgy.howzapp.core.presentation.components.AppButtonStyle
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.label
import com.techullurgy.howzapp.feature.profile.presentation.impl.privacy.PrivacyPart

/** Picks who sees [part]; choosing an option applies it. */
@Composable
internal fun AudiencePickerDialog(
    part: PrivacyPart,
    selected: PrivacyAudience,
    onChoose: (PrivacyAudience) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppThemeProvider.colors.backgroundColor,
        title = { AppText(part.label) },
        text = {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PrivacyAudience.entries.forEach { audience ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = audience == selected, role = Role.RadioButton, onClick = { onChoose(audience) })
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(
                            selected = audience == selected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppThemeProvider.colors.topBarBackgroundColor,
                                unselectedColor = LocalContentColor.current.copy(alpha = 0.6f),
                            ),
                        )
                        AppText(audience.label, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = { AppButton("Cancel", onClick = onDismiss, style = AppButtonStyle.Text) },
    )
}

private data class PickerPreviewState(val part: PrivacyPart, val selected: PrivacyAudience, val dark: Boolean = false)

private class PickerPreviewProvider : PreviewParameterProvider<PickerPreviewState> {
    override val values = sequenceOf(
        PickerPreviewState(PrivacyPart.LAST_SEEN, PrivacyAudience.EVERYONE),
        PickerPreviewState(PrivacyPart.PROFILE_PHOTO, PrivacyAudience.CONTACTS),
        PickerPreviewState(PrivacyPart.ABOUT, PrivacyAudience.NOBODY, dark = true),
    )
}

@Preview
@Composable
private fun AudiencePickerDialogPreview(@PreviewParameter(PickerPreviewProvider::class) state: PickerPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        AudiencePickerDialog(state.part, state.selected, onChoose = {}, onDismiss = {})
    }
}
