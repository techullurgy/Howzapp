package com.techullurgy.howzapp.core.presentation.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText

/** The app's colours, derived from an [AppPalette] for the light or dark theme (see [appThemeColors]). */
interface AppThemeColors {
    val isDark: Boolean
    val backgroundColor: Color
    val contentColor: Color
    /** Secondary text (subtitles, hints). */
    val mutedContentColor: Color
    val primaryColor: Color
    val secondaryColor: Color
    val tertiaryColor: Color
    val accentColor: Color
    /** Text and icons on [primaryColor] / gradient fills. */
    val onPrimaryColor: Color
    /** Translucent fill of glass surfaces (cards, bars, fields) laid over the mesh. */
    val surfaceColor: Color
    /** The hairline around glass surfaces. */
    val surfaceBorderColor: Color
    val onlineIndicatorColor: Color
    /** Bars and filled controls; a glass surface in this design. */
    val topBarBackgroundColor: Color
    val messageCardYouColor: Color
    val messageCardYouTintContentColor: Color
    val messageCardYouMutedContentColor: Color
    val messageCardOtherColor: Color
    val messageCardOtherTintContentColor: Color
    val messageCardOtherMutedContentColor: Color
    val readTickColor: Color
    val separatorBackgroundColor: Color
    val separatorTextColor: Color
    val systemMessageBackgroundColor: Color
    val systemMessageTextColor: Color
    /** Error messages (wrong code, failed save). */
    val errorColor: Color
    /** The colours the background mesh is woven from. */
    val meshColors: List<Color>
}

@Immutable
private data class PaletteThemeColors(
    override val isDark: Boolean,
    override val backgroundColor: Color,
    override val contentColor: Color,
    override val mutedContentColor: Color,
    override val primaryColor: Color,
    override val secondaryColor: Color,
    override val tertiaryColor: Color,
    override val accentColor: Color,
    override val onPrimaryColor: Color,
    override val surfaceColor: Color,
    override val surfaceBorderColor: Color,
    override val onlineIndicatorColor: Color,
    override val topBarBackgroundColor: Color,
    override val messageCardYouColor: Color,
    override val messageCardYouTintContentColor: Color,
    override val messageCardYouMutedContentColor: Color,
    override val messageCardOtherColor: Color,
    override val messageCardOtherTintContentColor: Color,
    override val messageCardOtherMutedContentColor: Color,
    override val readTickColor: Color,
    override val separatorBackgroundColor: Color,
    override val separatorTextColor: Color,
    override val systemMessageBackgroundColor: Color,
    override val systemMessageTextColor: Color,
    override val errorColor: Color,
    override val meshColors: List<Color>,
) : AppThemeColors

/** Every colour of the app for [palette] in the dark or light theme. */
fun appThemeColors(palette: AppPalette, isDark: Boolean): AppThemeColors = with(palette) {
    if (isDark) {
        val content = Color(0xFFF4F1FF)
        PaletteThemeColors(
            isDark = true,
            backgroundColor = darkBase,
            contentColor = content,
            mutedContentColor = content.copy(alpha = 0.62f),
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            accentColor = accent,
            onPrimaryColor = Color.White,
            surfaceColor = lerp(darkBase, Color.White, 0.10f).copy(alpha = 0.62f),
            surfaceBorderColor = Color.White.copy(alpha = 0.14f),
            onlineIndicatorColor = accent,
            topBarBackgroundColor = lerp(darkBase, primary, 0.18f).copy(alpha = 0.72f),
            messageCardYouColor = lerp(darkBase, primary, 0.62f),
            messageCardYouTintContentColor = lerp(primary, Color.White, 0.62f),
            messageCardYouMutedContentColor = content.copy(alpha = 0.62f),
            messageCardOtherColor = lerp(darkBase, secondary, 0.24f).copy(alpha = 0.92f),
            messageCardOtherTintContentColor = lerp(secondary, Color.White, 0.45f),
            messageCardOtherMutedContentColor = content.copy(alpha = 0.55f),
            readTickColor = readTick,
            separatorBackgroundColor = lerp(darkBase, tertiary, 0.35f),
            separatorTextColor = lerp(tertiary, Color.White, 0.6f),
            systemMessageBackgroundColor = lerp(darkBase, accent, 0.25f),
            systemMessageTextColor = lerp(accent, Color.White, 0.5f),
            errorColor = lerp(error, Color.White, 0.25f),
            meshColors = meshDark,
        )
    } else {
        val content = Color(0xFF16112B)
        PaletteThemeColors(
            isDark = false,
            backgroundColor = lightBase,
            contentColor = content,
            mutedContentColor = content.copy(alpha = 0.58f),
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            accentColor = accent,
            onPrimaryColor = Color.White,
            surfaceColor = Color.White.copy(alpha = 0.66f),
            surfaceBorderColor = Color.White.copy(alpha = 0.85f),
            onlineIndicatorColor = lerp(accent, Color.Black, 0.12f),
            topBarBackgroundColor = Color.White.copy(alpha = 0.72f),
            messageCardYouColor = lerp(lightBase, primary, 0.30f),
            messageCardYouTintContentColor = lerp(primary, Color.Black, 0.30f),
            messageCardYouMutedContentColor = content.copy(alpha = 0.55f),
            messageCardOtherColor = Color.White.copy(alpha = 0.88f),
            messageCardOtherTintContentColor = lerp(secondary, Color.Black, 0.30f),
            messageCardOtherMutedContentColor = content.copy(alpha = 0.5f),
            readTickColor = lerp(readTick, Color.Black, 0.15f),
            separatorBackgroundColor = lerp(lightBase, tertiary, 0.22f),
            separatorTextColor = lerp(tertiary, Color.Black, 0.35f),
            systemMessageBackgroundColor = lerp(lightBase, accent, 0.30f),
            systemMessageTextColor = lerp(accent, Color.Black, 0.55f),
            errorColor = lerp(error, Color.Black, 0.12f),
            meshColors = meshLight,
        )
    }
}

/** Reads the current design: `AppThemeProvider.colors.primaryColor`, `AppThemeProvider.shapes.card`, … */
object AppThemeProvider {
    val colors: AppThemeColors
        @Composable get() = LocalAppThemeColors.current

    val design: AppDesign
        @Composable get() = LocalAppDesign.current

    val shapes: AppShapes
        @Composable get() = LocalAppDesign.current.shapes

    val motion: AppMotion
        @Composable get() = LocalAppDesign.current.motion

    val typography: AppTypography
        @Composable get() = LocalAppTypography.current

    val mesh: AppMeshStyle
        @Composable get() = LocalAppDesign.current.mesh
}

private val LocalAppDesign = staticCompositionLocalOf { AppDesigns.Default }
private val LocalAppThemeColors = staticCompositionLocalOf { appThemeColors(AppDesigns.Default.palette, isDark = false) }
private val LocalAppTypography = staticCompositionLocalOf { AppDesigns.Default.typography.resolved() }

/**
 * The app's theme: the [design] (colours, shapes, motion, type, mesh) in the light or dark variant. Material 3
 * components inside (dialogs, menus, progress indicators) get a matching colour scheme.
 */
@Composable
fun AppTheme(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    design: AppDesign = AppDesigns.Default,
    content: @Composable () -> Unit
) {
    val colors = remember(design.palette, isDarkTheme) { appThemeColors(design.palette, isDarkTheme) }
    val typography = remember(design.typography) { design.typography.resolved() }
    val materialColors = remember(colors) {
        if (colors.isDark) {
            darkColorScheme(
                primary = colors.primaryColor,
                onPrimary = colors.onPrimaryColor,
                secondary = colors.secondaryColor,
                tertiary = colors.tertiaryColor,
                background = colors.backgroundColor,
                onBackground = colors.contentColor,
                surface = lerp(colors.backgroundColor, colors.primaryColor, 0.10f),
                onSurface = colors.contentColor,
                surfaceContainer = lerp(colors.backgroundColor, colors.primaryColor, 0.14f),
                surfaceContainerHigh = lerp(colors.backgroundColor, colors.primaryColor, 0.18f),
                surfaceContainerHighest = lerp(colors.backgroundColor, colors.primaryColor, 0.22f),
                outline = colors.surfaceBorderColor,
                outlineVariant = colors.surfaceBorderColor,
                error = colors.errorColor,
            )
        } else {
            lightColorScheme(
                primary = colors.primaryColor,
                onPrimary = colors.onPrimaryColor,
                secondary = colors.secondaryColor,
                tertiary = colors.tertiaryColor,
                background = colors.backgroundColor,
                onBackground = colors.contentColor,
                surface = lerp(colors.backgroundColor, Color.White, 0.6f),
                onSurface = colors.contentColor,
                surfaceContainer = lerp(colors.backgroundColor, Color.White, 0.5f),
                surfaceContainerHigh = lerp(colors.backgroundColor, Color.White, 0.7f),
                surfaceContainerHighest = Color.White,
                outline = colors.contentColor.copy(alpha = 0.2f),
                outlineVariant = colors.contentColor.copy(alpha = 0.12f),
                error = colors.errorColor,
            )
        }
    }
    CompositionLocalProvider(
        LocalAppDesign provides design,
        LocalAppThemeColors provides colors,
        LocalAppTypography provides typography,
    ) {
        MaterialTheme(colorScheme = materialColors) {
            CompositionLocalProvider(LocalContentColor provides colors.contentColor, content = content)
        }
    }
}

private class AppThemePreviewProvider : PreviewParameterProvider<Pair<AppDesign, Boolean>> {
    // Every preset, light and dark.
    override val values = AppDesigns.All.asSequence().flatMap { sequenceOf(it to false, it to true) }
}

/** Every colour of the theme, named, for checking a palette change at a glance. */
@Preview
@Composable
private fun AppThemeColorsPreview(@PreviewParameter(AppThemePreviewProvider::class) state: Pair<AppDesign, Boolean>) {
    AppPreview(isDarkTheme = state.second, design = state.first) {
        val colors = AppThemeProvider.colors
        val swatches = listOf(
            "background" to colors.backgroundColor,
            "content" to colors.contentColor,
            "mutedContent" to colors.mutedContentColor,
            "primary" to colors.primaryColor,
            "secondary" to colors.secondaryColor,
            "tertiary" to colors.tertiaryColor,
            "accent" to colors.accentColor,
            "surface" to colors.surfaceColor,
            "surfaceBorder" to colors.surfaceBorderColor,
            "topBarBackground" to colors.topBarBackgroundColor,
            "messageCardYou" to colors.messageCardYouColor,
            "messageCardYouTint" to colors.messageCardYouTintContentColor,
            "messageCardYouMuted" to colors.messageCardYouMutedContentColor,
            "messageCardOther" to colors.messageCardOtherColor,
            "messageCardOtherTint" to colors.messageCardOtherTintContentColor,
            "messageCardOtherMuted" to colors.messageCardOtherMutedContentColor,
            "readTick" to colors.readTickColor,
            "onlineIndicator" to colors.onlineIndicatorColor,
            "separatorBackground" to colors.separatorBackgroundColor,
            "separatorText" to colors.separatorTextColor,
            "systemMessageBackground" to colors.systemMessageBackgroundColor,
            "systemMessageText" to colors.systemMessageTextColor,
            "error" to colors.errorColor,
        )
        Column {
            AppText("${state.first.palette.name} · ${if (state.second) "Dark" else "Light"}", style = AppThemeProvider.typography.title)
            swatches.forEach { (name, color) ->
                Row {
                    Box(Modifier.size(24.dp).background(color))
                    AppText(name, style = TextStyle(), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
