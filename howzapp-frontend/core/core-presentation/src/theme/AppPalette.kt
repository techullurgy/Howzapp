package com.techullurgy.howzapp.core.presentation.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText

/**
 * The seed colours of a design. Every colour of [AppThemeColors] is derived from these (see `appThemeColors`), so a
 * new look is one new [AppPalette]: change a seed and the bubbles, buttons, chips, badges and mesh follow.
 *
 * @param primary the brand colour: your bubbles, buttons, the selected tab.
 * @param secondary the counterpart: other people's bubbles, links, secondary highlights.
 * @param tertiary a third hue for gradients, separators and avatars.
 * @param accent the "pop" colour: online dots, unread badges, the new-message glow.
 * @param lightBase / [darkBase] the canvas under everything in the light and dark theme.
 * @param meshLight / [meshDark] the colours the animated mesh gradient behind every screen is woven from (any count
 *   from 2 up; they are spread over the mesh's vertices).
 */
@Immutable
data class AppPalette(
    val name: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val accent: Color,
    val error: Color,
    val readTick: Color,
    val lightBase: Color,
    val darkBase: Color,
    val meshLight: List<Color>,
    val meshDark: List<Color>,
) {
    init {
        require(meshLight.size >= 2 && meshDark.size >= 2) { "A mesh needs at least two colours" }
    }

    companion object {
        /** Electric violet, cyan and hot pink on a midnight (or lilac) canvas. The default. */
        val Aurora = AppPalette(
            name = "Aurora",
            primary = Color(0xFF7C4DFF),
            secondary = Color(0xFF00B8F5),
            tertiary = Color(0xFFFF4FA3),
            accent = Color(0xFF2BE3B5),
            error = Color(0xFFFF4D6D),
            readTick = Color(0xFF39C6FF),
            lightBase = Color(0xFFF5F1FF),
            darkBase = Color(0xFF0B0820),
            meshLight = listOf(
                Color(0xFFE6DBFF), Color(0xFFFFD9EC), Color(0xFFD4F3FF),
                Color(0xFFF6EEFF), Color(0xFFCFF8EC), Color(0xFFFFE7D6),
            ),
            meshDark = listOf(
                Color(0xFF1B0F4D), Color(0xFF3A0F52), Color(0xFF062A4A),
                Color(0xFF0D0A26), Color(0xFF07332E), Color(0xFF2B0B3A),
            ),
        )

        /** Tangerine, marigold and magenta: a warm, late-evening look. */
        val Sunset = AppPalette(
            name = "Sunset",
            primary = Color(0xFFFF6B3D),
            secondary = Color(0xFFFFB627),
            tertiary = Color(0xFFE8418C),
            accent = Color(0xFF5CE1A8),
            error = Color(0xFFE5383B),
            readTick = Color(0xFF4CC9F0),
            lightBase = Color(0xFFFFF5EE),
            darkBase = Color(0xFF1A0B0B),
            meshLight = listOf(
                Color(0xFFFFE0CC), Color(0xFFFFF0C2), Color(0xFFFFD6E7),
                Color(0xFFFFF7F0), Color(0xFFFFE8D1), Color(0xFFFCD5CE),
            ),
            meshDark = listOf(
                Color(0xFF3D1308), Color(0xFF4A1530), Color(0xFF2E1A05),
                Color(0xFF1A0B0B), Color(0xFF3B0D1F), Color(0xFF41200A),
            ),
        )

        /** Teal, ocean blue and orchid: cool and calm. */
        val Lagoon = AppPalette(
            name = "Lagoon",
            primary = Color(0xFF00A6A6),
            secondary = Color(0xFF2D7FF9),
            tertiary = Color(0xFF9B5DE5),
            accent = Color(0xFFF15BB5),
            error = Color(0xFFEF476F),
            readTick = Color(0xFF00D2FF),
            lightBase = Color(0xFFEFFBFA),
            darkBase = Color(0xFF041618),
            meshLight = listOf(
                Color(0xFFCCF5F2), Color(0xFFD6E6FF), Color(0xFFEBDDFC),
                Color(0xFFF2FFFD), Color(0xFFDDF7EA), Color(0xFFDDEFFF),
            ),
            meshDark = listOf(
                Color(0xFF033B3D), Color(0xFF0A2350), Color(0xFF2A1548),
                Color(0xFF041618), Color(0xFF06302A), Color(0xFF0B1B3B),
            ),
        )

        val All: List<AppPalette> = listOf(Aurora, Sunset, Lagoon)
    }
}

private class AppPalettePreviewProvider : PreviewParameterProvider<AppPalette> {
    override val values = AppPalette.All.asSequence()
}

/** The seeds and both mesh colour sets of every preset palette. */
@Preview
@Composable
private fun AppPalettePreview(@PreviewParameter(AppPalettePreviewProvider::class) palette: AppPalette) {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppText(palette.name)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(palette.primary, palette.secondary, palette.tertiary, palette.accent, palette.error, palette.readTick)
                    .forEach { Box(Modifier.size(28.dp).background(it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                palette.meshLight.forEach { Box(Modifier.size(20.dp).background(it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                palette.meshDark.forEach { Box(Modifier.size(20.dp).background(it)) }
            }
        }
    }
}
