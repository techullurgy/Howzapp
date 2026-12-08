# Animation Decisions

Decision records `D-ANIM-nn`.

## D-ANIM-01: Motion is a design token (`AppMotion`)

**Decision.** Every animation spec comes from `AppThemeProvider.motion`, never a literal in a component:

```kotlin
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
    fun <T> spatial(): FiniteAnimationSpec<T> = if (enabled) spring(bounciness, stiffness) else snap()   // movement, size
    fun <T> effects(): FiniteAnimationSpec<T> = if (enabled) spring(stiffness = Spring.StiffnessMedium) else snap()  // colour, fade
    fun <T> entrance(index: Int): FiniteAnimationSpec<T> =
        if (enabled) tween(entranceMillis, delayMillis = staggerMillis * index.coerceIn(0, maxStaggeredItems)) else snap()
    companion object { val Playful = AppMotion(); val Calm = AppMotion(/* no overshoot, faster */); val Reduced = AppMotion(enabled = false) }
}
```

**Why.** One switch (`Reduced`) honours "reduce motion"; one preset change re-tunes the whole app.

- `spatial()` = springs for position/size/scale (may overshoot); `effects()` = critically damped spring for colour and alpha.
- Hand-tuned `keyframes`/`tween` are allowed for choreographed details (the swipe-to-reply icon), still gated by `enabled`.

## D-ANIM-02: Animations stand still in previews and tests

**Decision.** Every decorative or infinite animation checks `!motion.enabled || LocalInspectionMode.current` and
renders its end state. Infinite transitions (mesh drift, pulsing rings, shimmer) never run in inspection mode, because
they never settle and would hang `waitForIdle()` in render tests.

## D-ANIM-03: Animate in the draw/layer phase

Animated values are read inside `graphicsLayer { }` (alpha, scale, translation, rotation) or draw lambdas, never used to
change layout parameters, so animations do not trigger recomposition or relayout. Example: `staggeredEntrance` changes
only `alpha`, `translationY`, `scaleX/Y`; the mesh animates only its drawing.

## D-ANIM-04: Choose the API by the kind of change

| Need | API | Reference usage |
|---|---|---|
| Show/hide a piece | `AnimatedVisibility` | attach menu, nav labels |
| Swap one content for another | `AnimatedContent` | send/mic/save button morph, top-bar subtitle (typing / online / last seen) |
| One value follows state | `animate*AsState(motion.spatial())` | badge pop, colour changes |
| Several values from one state | `rememberTransition(state)` + `transition.animateFloat {}` | staggered entrance, swipe reveal |
| Run once on first composition | `MutableTransitionState(false).apply { targetState = true }` | `staggeredEntrance` |
| Drive by a gesture fraction | `SeekableTransitionState` + `seekTo(fraction)` / `snapTo` | `SwipeToReply` (icon scales, turns, fills as you drag) |
| Gesture with snap points | `AnchoredDraggableState` + `DraggableAnchors` | swipe to reply |
| Imperative, interruptible | `Animatable` + `animateTo` in a coroutine | `bouncyClickable` press scale |
| Endless ambient | `rememberInfiniteTransition` | mesh background, online ring, shimmer skeletons |
| Element moves between parents/places | `LookaheadScope` + `Modifier.animateBounds` + `movableContentOf` | selected-tab blob gliding between tabs |
| List insert/remove/reorder | `Modifier.animateItem()` | message rows, conversation cards |
| Element flies between screens | shared elements (D-ANIM-06) | conversation avatar/title/card |

## D-ANIM-05: Reusable motion modifiers live in `core-presentation/animation`

- `Modifier.staggeredEntrance(index, rise = 28.dp)`: fade + rise + un-shrink once per item, delayed by its index.
  "Already entered" is `rememberSaveable`, so items scrolled back into view (and restored screens) do not animate again.
- `Modifier.bouncyClickable(onClick)`: `clickable` with an `Animatable` press scale driven by the
  `MutableInteractionSource`'s `PressInteraction`s (squish with `effects()`, spring back with `spatial()`).
- New reusable motion goes here with a `@Preview`, reading `AppThemeProvider.motion`.

## D-ANIM-06: Shared elements degrade to no-ops

**Decision.** `Nav3App` wraps `NavDisplay` in one `SharedTransitionLayout` and provides it as
`LocalSharedTransitionScope`; a scene decorator provides each entry's `AnimatedVisibilityScope` as
`LocalNavAnimatedVisibilityScope`. Features use only:

```kotlin
Modifier.sharedElementOrSelf(SharedElementKeys.conversationAvatar(id))   // same content on both screens
Modifier.sharedBoundsOrSelf(SharedElementKeys.conversationCard(id))      // container transform, contents cross-fade
```

Both return `this` when either scope is missing (previews, tests, single components) or motion is disabled. Keys are
built by functions in one `SharedElementKeys` object so both screens use the same key. Bounds use a low-bouncy spring.

## D-ANIM-07: Screen transitions follow the motion token

`NavDisplay` gets `transitionSpec`, `popTransitionSpec` and `predictivePopTransitionSpec` built from
`fadeIn/Out(motion.effects())` + `scaleIn/Out(motion.spatial(), …)`: forward zooms up from 0.92 while the old screen
grows to 1.04 and fades; back is the reverse; predictive back shrinks the leaving screen to 0.85.

## D-ANIM-08: Feedback animations carry meaning

Animations confirm state changes: unread count rolls and pops when it changes; the text field shakes on error; the FAB
collapses its label when the list scrolls; a pulsing ring marks "online". Do not add motion that carries no state.
