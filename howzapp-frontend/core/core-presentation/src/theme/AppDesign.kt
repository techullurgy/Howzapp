package com.techullurgy.howzapp.core.presentation.theme

import androidx.compose.runtime.Immutable

/**
 * The mesh gradient drawn behind every screen (`AppMeshBackground`).
 *
 * @param rows / [columns] the number of patches; more patches give more colour spots (each side gets one more
 *   vertex than patches).
 * @param scrim how much of the canvas colour is laid over the mesh to keep text readable (0 = none, 1 = mesh hidden).
 * @param animated false keeps the mesh still.
 */
@Immutable
data class AppMeshStyle(
    val rows: Int = 3,
    val columns: Int = 3,
    val scrim: Float = 0.12f,
    val animated: Boolean = true,
) {
    init {
        require(rows >= 1 && columns >= 1) { "A mesh needs at least one row and one column" }
    }
}

/**
 * The complete look of the app: colours ([palette]), [shapes], [motion], [typography] and the [mesh] background.
 * Pass one to `AppTheme(design = …)`, pick a preset from [AppDesigns], or `copy` one and change what you like:
 * ```
 * AppTheme(design = AppDesigns.Aurora.copy(shapes = AppShapes.Rounded, motion = AppMotion.Calm)) { … }
 * ```
 */
@Immutable
data class AppDesign(
    val palette: AppPalette = AppPalette.Plum,
    val shapes: AppShapes = AppShapes.Organic,
    val motion: AppMotion = AppMotion.Playful,
    val typography: AppTypography = AppTypography(),
    val mesh: AppMeshStyle = AppMeshStyle(),
)

/** Ready-made designs. [Default] is what `AppTheme` uses unless told otherwise. */
object AppDesigns {
    /** The brand design from the app icon: plum, pink, gold and coral, organic shapes, playful motion. */
    val Plum = AppDesign()

    /** Violet/cyan/pink aurora, organic shapes, playful motion. */
    val Aurora = AppDesign(palette = AppPalette.Aurora)

    /** Warm sunset colours with geometric cut corners. */
    val Sunset = AppDesign(palette = AppPalette.Sunset, shapes = AppShapes.Geometric)

    /** Cool lagoon colours, classic round shapes, calm motion and a 2×2 mesh. */
    val Lagoon = AppDesign(
        palette = AppPalette.Lagoon,
        shapes = AppShapes.Rounded,
        motion = AppMotion.Calm,
        mesh = AppMeshStyle(rows = 2, columns = 2),
    )

    /** The design the app starts with: change this line to restyle the whole app. */
    val Default: AppDesign = Plum

    val All: List<AppDesign> = listOf(Plum, Aurora, Sunset, Lagoon)
}
