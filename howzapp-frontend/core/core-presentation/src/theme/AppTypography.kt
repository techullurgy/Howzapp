package com.techullurgy.howzapp.core.presentation.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText

/**
 * The app's type scale; set [fontFamily] (e.g. a bundled font from compose resources) to change every text at once.
 * Colours are left unspecified so texts take the surrounding content colour.
 */
@Immutable
data class AppTypography(
    val fontFamily: FontFamily = FontFamily.Default,
    /** Huge screen titles ("Chats"). */
    val display: TextStyle = TextStyle(fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.2).sp, lineHeight = 42.sp),
    /** Top bar titles and section headers. */
    val headline: TextStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
    /** Row titles. */
    val title: TextStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
    val body: TextStyle = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
    /** Buttons, chips, tabs. */
    val label: TextStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    /** Times, counts, hints. */
    val caption: TextStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
) {
    /** This scale with [fontFamily] applied to every style. */
    fun resolved(): AppTypography = copy(
        display = display.copy(fontFamily = fontFamily),
        headline = headline.copy(fontFamily = fontFamily),
        title = title.copy(fontFamily = fontFamily),
        body = body.copy(fontFamily = fontFamily),
        label = label.copy(fontFamily = fontFamily),
        caption = caption.copy(fontFamily = fontFamily),
    )
}

/** Every style of the scale. */
@Preview
@Composable
private fun AppTypographyPreview() {
    AppPreview {
        val type = AppThemeProvider.typography
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AppText("Display", style = type.display)
            AppText("Headline", style = type.headline)
            AppText("Title", style = type.title)
            AppText("Body text of a message", style = type.body)
            AppText("LABEL", style = type.label)
            AppText("10:45 · caption", style = type.caption)
        }
    }
}
