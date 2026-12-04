package com.techullurgy.howzapp.core.presentation.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider

/**
 * One state of a screen preview: [name] is what the preview pane shows for it; [wide] draws it tablet-sized
 * (see [ScreenPreview]) to check the adaptive layout.
 */
data class ScreenPreviewCase<out T>(
    val name: String,
    val state: T,
    val isDarkTheme: Boolean = false,
    val wide: Boolean = false,
)

/**
 * A [PreviewParameterProvider] for whole screens, built from the screen's named states.
 *
 * Subclasses only list the states ([cases], e.g. `"Loading" shows state`); the provider generates
 * one preview per state in the light theme and, with [includeDarkTheme], one more in the dark theme
 * ("Loading · Dark"). Each preview gets its case's name through [getDisplayName], so the preview
 * pane reads "Loading", "Loading · Dark", … instead of a parameter index.
 *
 * Draw a case with [ScreenPreview]:
 * ```
 * private class FooScreenStates : ScreenPreviewParameterProvider<FooUiState>() {
 *     override val cases = listOf("Loading" shows FooUiState(), "Loaded" shows loaded)
 * }
 *
 * @Preview @Composable
 * private fun FooScreenPreview(@PreviewParameter(FooScreenStates::class) case: ScreenPreviewCase<FooUiState>) {
 *     ScreenPreview(case) { FooScreenContent(it) }
 * }
 * ```
 */
abstract class ScreenPreviewParameterProvider<T>(
    private val includeDarkTheme: Boolean = true,
) : PreviewParameterProvider<ScreenPreviewCase<T>> {

    /** The screen's states, in the order they should appear, each with its display name. */
    protected abstract val cases: List<Pair<String, T>>

    /**
     * States to draw once more tablet-sized ("Name · Wide"), for screens that rearrange themselves on large screens.
     * Light theme only.
     */
    protected open val wideCases: List<Pair<String, T>> = emptyList()

    /** `"Name" shows state` — one entry of [cases]. */
    protected infix fun String.shows(state: T): Pair<String, T> = this to state

    private val expanded: List<ScreenPreviewCase<T>> by lazy {
        cases.flatMap { (name, state) ->
            buildList {
                add(ScreenPreviewCase(name, state, isDarkTheme = false))
                if (includeDarkTheme) add(ScreenPreviewCase("$name · Dark", state, isDarkTheme = true))
            }
        } + wideCases.map { (name, state) -> ScreenPreviewCase("$name · Wide", state, wide = true) }
    }

    override val values: Sequence<ScreenPreviewCase<T>> get() = expanded.asSequence()

    override val count: Int get() = expanded.size

    override fun getDisplayName(index: Int): String? = expanded.getOrNull(index)?.name
}
