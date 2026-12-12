package com.techullurgy.howzapp.feature.profile.presentation.impl.privacy

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppListRow
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.components.AppTopBar
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.label
import com.techullurgy.howzapp.feature.profile.presentation.impl.privacy.components.AudiencePickerDialog

/** The whole privacy screen, stateless: one row per part, and the audience picker of the part being edited. */
@Composable
internal fun PrivacySettingsScreenContent(
    state: PrivacyUiState,
    onBack: () -> Unit,
    onEdit: (PrivacyPart) -> Unit,
    onChoose: (PrivacyAudience) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        containerColor = AppThemeProvider.colors.backgroundColor,
        topBar = { AppTopBar(title = "Privacy", onBack = onBack) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.isSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
            AppText(
                "Who can see my personal info",
                style = TextStyle(fontSize = 13.sp, color = LocalContentColor.current.copy(alpha = 0.6f)),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            )
            PrivacyPart.entries.forEach { part ->
                AppListRow(
                    title = part.label,
                    subtitle = state.settings.audienceOf(part).label,
                    onClick = if (state.isSaving) null else ({ onEdit(part) }),
                )
            }
            state.error?.let {
                AppText(it, style = TextStyle(color = AppThemeProvider.colors.errorColor), modifier = Modifier.padding(16.dp))
            }
        }
    }
    state.editing?.let { part ->
        AudiencePickerDialog(
            part = part,
            selected = state.settings.audienceOf(part),
            onChoose = onChoose,
            onDismiss = onDismiss,
        )
    }
}

/** Component preview; every screen state is in `screenpreviews/PrivacySettingsScreenPreview`. */
@Preview
@Composable
private fun PrivacySettingsScreenContentPreview() {
    AppPreview {
        PrivacySettingsScreenContent(PrivacyUiState(), onBack = {}, onEdit = {}, onChoose = {}, onDismiss = {})
    }
}
