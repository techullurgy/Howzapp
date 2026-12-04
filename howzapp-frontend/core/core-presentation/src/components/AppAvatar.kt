package com.techullurgy.howzapp.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.person

/**
 * An avatar in the design's avatar shape: the picture at [url], else the [name]'s initials on a gradient picked from
 * the name (so each person keeps their colours), else a person icon.
 */
@Composable
fun AppAvatar(
    url: String?,
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val shape = AppThemeProvider.shapes.avatar
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(avatarGradient(name.orEmpty()), shape),
    ) {
        val initials = name?.let(::initialsOf).orEmpty()
        val onGradient = AppThemeProvider.colors.onPrimaryColor
        when {
            url != null -> AppAsyncImage(url, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
            initials.isNotEmpty() -> AppText(
                initials,
                style = TextStyle(
                    fontSize = (size.value * 0.38f).sp,
                    fontWeight = FontWeight.Black,
                    color = onGradient,
                ),
            )
            else -> AppIcon(person, contentDescription = null, tint = onGradient, modifier = Modifier.size(size * 0.6f))
        }
    }
}

/** A two-colour gradient chosen from the palette by [seed], so the same name always gets the same colours. */
@Composable
fun avatarGradient(seed: String): Brush {
    val colors = AppThemeProvider.colors
    val hues = listOf(colors.primaryColor, colors.secondaryColor, colors.tertiaryColor, colors.accentColor)
    val hash = seed.fold(7) { acc, c -> acc * 31 + c.code }.let { if (it < 0) -it else it }
    val first = hues[hash % hues.size]
    val second = hues[(hash / hues.size + 1 + hash % hues.size) % hues.size].takeIf { it != first } ?: hues[(hash + 1) % hues.size]
    return Brush.linearGradient(listOf(first, second))
}

/** Up to two initials: first letters of the first and last words of [name]. */
fun initialsOf(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when (words.size) {
        0 -> ""
        1 -> words[0].take(1).uppercase()
        else -> (words.first().take(1) + words.last().take(1)).uppercase()
    }
}

private data class AppAvatarPreviewState(val url: String?, val name: String?, val size: Dp = 48.dp, val dark: Boolean = false)

private class AppAvatarPreviewProvider : PreviewParameterProvider<AppAvatarPreviewState> {
    override val values = sequenceOf(
        AppAvatarPreviewState(url = "https://example.com/a.jpg", name = "Alice"),
        AppAvatarPreviewState(url = null, name = "Alice Cooper"),
        AppAvatarPreviewState(url = null, name = "Bob"),
        AppAvatarPreviewState(url = null, name = null),
        AppAvatarPreviewState(url = null, name = "Alice Cooper", size = 120.dp),
        AppAvatarPreviewState(url = null, name = "Bob", dark = true),
    )
}

@Preview
@Composable
private fun AppAvatarPreview(@PreviewParameter(AppAvatarPreviewProvider::class) state: AppAvatarPreviewState) {
    AppPreview(isDarkTheme = state.dark) { AppAvatar(state.url, state.name, size = state.size) }
}

