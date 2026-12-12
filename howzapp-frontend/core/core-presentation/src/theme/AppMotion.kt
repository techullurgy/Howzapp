package com.techullurgy.howzapp.core.presentation.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable

/**
 * How the app moves. Components read it through `AppThemeProvider.motion`; [Calm] or `enabled = false` tones it down
 * (e.g. for "reduce motion").
 *
 * @param enabled false turns every decorative animation into a snap (entrances, bounces, the drifting mesh).
 * @param bounciness spring damping ratio for movement: lower is bouncier (1 = no overshoot).
 * @param stiffness spring stiffness for movement: higher is snappier.
 * @param entranceMillis how long an item takes to fade/slide in.
 * @param staggerMillis the delay between two neighbouring items' entrances.
 * @param maxStaggeredItems items past this index enter without extra delay.
 * @param pressScale how far a pressed button or card shrinks.
 * @param meshCycleMillis one full loop of the mesh gradient's drift.
 * @param meshDrift how far (fraction of the screen) the mesh's inner vertices wander.
 */
@Immutable
data class AppMotion(
    val enabled: Boolean = true,
    val bounciness: Float = Spring.DampingRatioLowBouncy,
    val stiffness: Float = Spring.StiffnessMediumLow,
    val entranceMillis: Int = 460,
    val staggerMillis: Int = 45,
    val maxStaggeredItems: Int = 10,
    val pressScale: Float = 0.93f,
    val meshCycleMillis: Int = 16_000,
    val meshDrift: Float = 0.12f,
) {
    /** The spring used for movement and size changes. */
    fun <T> spatial(): FiniteAnimationSpec<T> =
        if (enabled) spring(dampingRatio = bounciness, stiffness = stiffness) else snap()

    /** A quicker spring without overshoot, for colours and fades. */
    fun <T> effects(): FiniteAnimationSpec<T> =
        if (enabled) spring(stiffness = Spring.StiffnessMedium) else snap()

    /** The tween of an item's entrance, delayed by its [index]. */
    fun <T> entrance(index: Int): FiniteAnimationSpec<T> =
        if (enabled) tween(durationMillis = entranceMillis, delayMillis = staggerMillis * index.coerceIn(0, maxStaggeredItems))
        else snap()

    companion object {
        /** Bouncy springs, staggered entrances and a drifting mesh. The default. */
        val Playful = AppMotion()

        /** No overshoot, faster entrances, a slower mesh. */
        val Calm = AppMotion(
            bounciness = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
            entranceMillis = 260,
            staggerMillis = 20,
            pressScale = 0.97f,
            meshCycleMillis = 30_000,
            meshDrift = 0.06f,
        )

        /** Nothing animates on its own; state changes snap. */
        val Reduced = AppMotion(enabled = false)
    }
}
