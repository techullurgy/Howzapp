# Design system (`core/core-presentation`) — frontend knowledge base

All colours, shapes, motion and type come from one `AppDesign` that `AppTheme` provides, so changing one value changes
the whole app.

## 1. Configuring the look

```kotlin
App(design = AppDesigns.Sunset)                       // a preset: Aurora (default), Sunset, Lagoon
App(design = AppDesigns.Aurora.copy(                  // or mix and match
    palette = AppPalette.Lagoon,
    shapes = AppShapes.Geometric,
    motion = AppMotion.Calm,
    mesh = AppMeshStyle(rows = 4, columns = 4, animated = false),
))
```

`AppDesigns.Default` is what `App()` (in `shared`) and `AppPreview` use when none is given.

| Piece | File (`theme/`) | What it holds | Presets |
|---|---|---|---|
| `AppPalette` | `AppPalette.kt` | brand colours (primary, secondary, tertiary, accent, error, read tick), light/dark canvas, mesh colours for light and dark | `Aurora`, `Sunset`, `Lagoon` |
| `AppShapes` | `AppShapes.kt` | avatar, card, button, chip, field, fab shapes; bubble corners (`bubble(mine, tail)`), `cutCorners` | `Organic` (leaf avatars), `Rounded`, `Geometric` |
| `AppMotion` | `AppMotion.kt` | `enabled`, spring bounciness/stiffness (`spatial()`, `effects()`), entrance duration and stagger (`entrance(index)`), press scale, mesh cycle and drift | `Playful`, `Calm`, `Reduced` (no motion) |
| `AppTypography` | `AppTypography.kt` | `display`, `headline`, `title`, `body`, `label`, `caption`, font family | — |
| `AppMeshStyle` | `AppDesign.kt` | mesh grid size, scrim, animated | — |

Read them in composables through `AppThemeProvider` (`colors`, `design`, `shapes`, `motion`, `typography`, `mesh`).
`AppThemeColors` keeps the old tokens and adds `isDark`, `primaryColor`…`accentColor`, `onPrimaryColor`, `surfaceColor`,
`surfaceBorderColor`, `mutedContentColor`, `meshColors`.

## 2. Building blocks

- `effects/AppMeshBackground` — the mesh gradient (`MeshGradientPainter`) whose inner vertices drift on an infinite
  transition; only drawing is animated. `AppScaffold(backdrop = AppBackdrop.Mesh)` (default) and `AppPreview` draw it.
- `effects/Glass` — `Modifier.glass(shape, fill)` (translucent surface + hairline border) and `brandGradient()`.
- `animation/StaggeredEntrance` — `Modifier.staggeredEntrance(index)`: rise + fade once per item (`MutableTransitionState`).
- `animation/BouncyClickable` — `Modifier.bouncyClickable { }`: click with an `Animatable` press scale.
- `animation/SharedElements` — `LocalSharedTransitionScope` (set by `Nav3App`'s `SharedTransitionLayout`),
  `LocalNavAnimatedVisibilityScope` (set per scene by `root-navigation`'s `AnimatedScopeSceneDecoratorStrategy`),
  `SharedElementKeys`, `Modifier.sharedElementOrSelf(key)` / `sharedBoundsOrSelf(key)` (no-ops without the scopes, e.g.
  in previews and tests).
- `adaptive/AdaptiveWidth` — `WidthClass` (Compact < 600dp ≤ Medium < 840dp ≤ Expanded) and `AdaptiveBox { width -> }`.
- Components: `AppTopBar` (floating glass pill), `AppButton` (gradient, animated loading), `AppTextField` (glass, gradient
  focus border, shake on error), `AppChip`, `AppFab` (rotating gradient, collapsible label), `AppAvatar`
  (`avatarGradient(seed)`), `AppListRow`.

## 3. Navigation shell (`root/root-navigation`)

- `Nav3App` wraps `NavDisplay` in `SharedTransitionLayout`, passes it as `sharedTransitionScope`, and uses scale + fade
  transitions (push, pop and predictive pop).
- `HowzappBottomNavigationScene`: a floating glass tab bar at the bottom on compact windows, a rail at the start on
  medium and wider ones. The selected tab's gradient blob is movable content in a `LookaheadScope` that glides between
  tabs (`animateBounds`); labels expand with `AnimatedVisibility`.

## 4. Rules

- Animations stand still when `motion.enabled` is false or in inspection mode (previews, render tests), because
  infinite transitions never settle in tests.
- Screen previews may add wide cases (`ScreenPreviewParameterProvider.wideCases`, drawn at 1024 × 720) for adaptive layouts.
- New components read colours/shapes/motion from `AppThemeProvider`, never hard-coded values.
