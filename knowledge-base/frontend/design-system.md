# Design system (`core/core-presentation`) — frontend knowledge base

All colours, shapes, motion and type come from one `AppDesign` that `AppTheme` provides, so changing one value changes
the whole app.

## 1. Configuring the look

```kotlin
App(design = AppDesigns.Sunset)                       // a preset: Plum (default), Aurora, Sunset, Lagoon
App(design = AppDesigns.Plum.copy(                    // or mix and match
    palette = AppPalette.Lagoon,
    shapes = AppShapes.Geometric,
    motion = AppMotion.Calm,
    mesh = AppMeshStyle(rows = 4, columns = 4, animated = false),
))
```

`AppDesigns.Default` is what `App()` (in `shared`) and `AppPreview` use when none is given.

| Piece | File (`theme/`) | What it holds | Presets |
|---|---|---|---|
| `AppPalette` | `AppPalette.kt` | brand colours (primary, optional `darkPrimary`, secondary, tertiary, accent, error, read tick), light/dark canvas, optional `messageYouLight`, mesh colours for light and dark | `Plum` (default), `Aurora`, `Sunset`, `Lagoon` |
| `AppShapes` | `AppShapes.kt` | avatar, card, button, chip, field, fab shapes; bubble corners (`bubble(mine, tail)`), `cutCorners` | `Organic` (leaf avatars), `Rounded`, `Geometric` |
| `AppMotion` | `AppMotion.kt` | `enabled`, spring bounciness/stiffness (`spatial()`, `effects()`), entrance duration and stagger (`entrance(index)`), press scale, mesh cycle and drift | `Playful`, `Calm`, `Reduced` (no motion) |
| `AppTypography` | `AppTypography.kt` | `display`, `headline`, `title`, `body`, `label`, `caption`, font family | — |
| `AppMeshStyle` | `AppDesign.kt` | mesh grid size, scrim, animated | — |

Read them in composables through `AppThemeProvider` (`colors`, `design`, `shapes`, `motion`, `typography`, `mesh`).
`AppThemeColors` keeps the old tokens and adds `isDark`, `primaryColor`…`accentColor`, `onPrimaryColor`, `surfaceColor`,
`surfaceBorderColor`, `mutedContentColor`, `meshColors`.

## 1a. The brand palette (`Plum`)

Derived from the app icon (`#3D0B37` plum background, pink/gold gradient mark, coral badge):

| Seed | Light | Dark |
|---|---|---|
| `primary` | `#3D0B37` (brand plum: buttons, selected chip, links) | `darkPrimary` `#A64D9B` (a lighter plum; the brand colour itself is too dark to read on the canvas) |
| `secondary` | `#E23E7A` pink (other people's bubbles, status ring) | same |
| `tertiary` | `#FFB703` gold (separators, placeholders, gradient end) | same |
| `accent` | `#FF7A59` coral (online dot, unread badge, system messages) | same |
| canvas | `#FBF3F8` blush | `#1A0518` near-black plum; the first mesh colour is the brand `#3D0B37` |
| your bubble | `messageYouLight` `#EBCDE5` (a tint of plum mixed with the default formula gave a muddy grey) | derived from `darkPrimary` |

`AppPalette.darkPrimary` (default = `primary`) and `AppPalette.messageYouLight` (default = a 30 % tint of `primary`) exist so a
very dark brand colour stays readable in both themes; the other presets do not set them. The no-picture avatar fallback and the
status ring (`ProfileMarkerItem`) use `tertiaryColor` / `primaryColor` / `secondaryColor`, not fixed colours. White/black over
photos, video and the camera is intentional and stays fixed.

## 1b. App icon

The launcher icons come from the design hand-off (`HowzappAssets`): Android adaptive icon (`androidApp/res/mipmap-*`,
`mipmap-anydpi-v26`, background colour `@color/ic_launcher_background` = `#3D0B37`), the Play Store icon
(`androidApp/playstore/ic_launcher-512.png`) and the iOS App Store icon (`iosApp/src/Assets.xcassets/AppIcon.appiconset`,
used for the light and dark slots). If the badge colour or mark changes, regenerate them from the design source.

## 1c. Splash screens

All three show the icon's mark on the brand colour `#3D0B37`:

| Platform | How | Files |
|---|---|---|
| Android | AndroidX SplashScreen (`core-splashscreen`): theme `Theme.Howzapp.Splash` (background `@color/ic_launcher_background`, icon `@mipmap/ic_launcher_foreground`, `postSplashScreenTheme` = `Theme.Howzapp`); `MainActivity` calls `installSplashScreen()` first. On Android 12+ it is the system splash; older versions get the backport. | `androidApp/res/values/themes.xml`, `AndroidManifest.xml`, `MainActivity.kt` |
| iOS | `UILaunchScreen` in `Info.plist` with `UIColorName` `LaunchBackground` and `UIImageName` `LaunchLogo` (144 pt mark at 1x/2x/3x). | `iosApp/src/Info.plist`, `Assets.xcassets/LaunchBackground.colorset`, `LaunchLogo.imageset` |
| Desktop | `SplashWindow`: an undecorated, centred 420 dp window with the mark on the brand colour, shown for at least 1.4 s while the main window is composed (hidden) and then replaced by it. The main window also gets the app icon. | `desktopApp/src/SplashWindow.kt`, `main.kt`, `resources/splash_logo.png`, `app_icon.png` |

If the icon changes, replace the mark (`mipmap-*/ic_launcher_foreground.png`, `LaunchLogo.imageset`, `desktopApp/resources`).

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
