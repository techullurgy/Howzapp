package com.techullurgy.howzapp.feature.profile.presentation.impl.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAvatar
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.chevron_right
import com.techullurgy.howzapp.feature.profile.presentation.impl.common.ProfileTestTags
import com.techullurgy.howzapp.feature.profile.presentation.impl.preview.ProfilePreview

/** The own avatar, name (else the number) and about at the top of Settings; tapping opens the profile editor. */
@Composable
internal fun SettingsProfileHeader(
    isLoading: Boolean,
    name: String?,
    about: String?,
    phone: String?,
    avatarUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val muted = LocalContentColor.current.copy(alpha = 0.7f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(ProfileTestTags.SETTINGS_HEADER)
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(16.dp),
    ) {
        AppAvatar(url = avatarUrl, name = name, size = 64.dp)
        Column(Modifier.weight(1f)) {
            AppText(
                text = if (isLoading) "Loading…" else name ?: phone.orEmpty(),
                style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!isLoading) {
                val subtitle = about?.takeIf { it.isNotBlank() } ?: if (name != null) phone else null
                subtitle?.let {
                    AppText(it, style = TextStyle(fontSize = 14.sp, color = muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (!isLoading) AppIcon(chevron_right, contentDescription = null, tint = muted)
    }
}

private data class HeaderPreviewState(
    val isLoading: Boolean = false,
    val name: String? = ProfilePreview.NAME,
    val about: String? = ProfilePreview.ABOUT,
    val avatarUrl: String? = null,
    val dark: Boolean = false,
)

private class HeaderPreviewProvider : PreviewParameterProvider<HeaderPreviewState> {
    override val values = sequenceOf(
        HeaderPreviewState(),
        HeaderPreviewState(avatarUrl = ProfilePreview.AVATAR_URL),
        HeaderPreviewState(about = null),
        HeaderPreviewState(name = null, about = null),
        HeaderPreviewState(name = ProfilePreview.LONG_NAME, about = ProfilePreview.LONG_ABOUT),
        HeaderPreviewState(isLoading = true),
        HeaderPreviewState(dark = true),
    )
}

@Preview
@Composable
private fun SettingsProfileHeaderPreview(@PreviewParameter(HeaderPreviewProvider::class) state: HeaderPreviewState) {
    AppPreview(isDarkTheme = state.dark) {
        SettingsProfileHeader(
            isLoading = state.isLoading,
            name = state.name,
            about = state.about,
            phone = ProfilePreview.PHONE,
            avatarUrl = state.avatarUrl,
            onClick = {},
            modifier = Modifier.width(360.dp),
        )
    }
}
