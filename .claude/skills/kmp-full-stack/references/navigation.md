# Navigation (Navigation 3 + Koin entries)

Decision records `D-NAV-nn`. Libraries: JetBrains `navigation3-ui` + `lifecycle-viewmodel-navigation3`, AndroidX
`navigation3-runtime` (in `core-navigation`), `koin-compose-navigation3`, `savedstate-compose`.

## D-NAV-01: Back stacks are app state; routes are serializable keys

**Decision.** Navigation 3: the back stack is a list of keys the app owns. Every route implements `AppNavKey : NavKey`
(`core-navigation`) and is `@Serializable`, so back stacks are saved with `rememberSerializable` + a polymorphic
`SavedStateConfiguration`. Each feature registers its sealed route type in the app shell:

```kotlin
Nav3App(startRoute = tabs.first().route, bottomTabs = tabs, installer = {
    subclassesOfSealed<ChatRoute>(); subclassesOfSealed<StatusRoute>(); subclassesOfSealed<ProfileRoute>()
})
```

## D-NAV-02: Routes live in `presentation-api`

```kotlin
@Serializable
sealed interface StatusRoute : AppNavKey {
    @Serializable data object StatusEntryListRoute : StatusRoute
    @Serializable data class StatusViewerRoute(val startUserId: String? = null) : StatusRoute
    @Serializable data class StatusCreatorRoute(val start: StatusCreatorStart = StatusCreatorStart.CAMERA) : StatusRoute
}
```

Arguments are primitives, ids and `@Serializable` enums declared next to the route, never domain models. KDoc on each
route says what the screen shows and what the arguments mean.

## D-NAV-03: Each feature binds its own entries in a Koin navigation module

```kotlin
@OptIn(KoinExperimentalAPI::class)
val statusNavigationModule = module {
    navigation<StatusRoute.StatusEntryListRoute>(metadata = TopLevelDestination.applyAsDestination()) {
        val navigator = LocalAppNavigator.current
        get<IStatusEntryListScreen>().invoke(
            onOpenStatus = { navigator.navigate(StatusRoute.StatusViewerRoute(it)) },
            onCreateStatus = { navigator.navigate(StatusRoute.StatusCreatorRoute(it)) },
        )
    }
    navigation<StatusRoute.StatusViewerRoute> { route ->
        val navigator = LocalAppNavigator.current
        get<IStatusViewerScreen>().invoke(startUserId = route.startUserId, onClose = navigator::goBack)
    }
}
```

`Nav3App` builds entries with `koinEntryProvider()`, so adding a destination never touches the root.

## D-NAV-04: The navigator is a composition local

**Decision.** `LocalAppNavigator` (`staticCompositionLocalOf<Navigator<AppNavKey>>`, errors when missing) is provided by
`Nav3App`. Navigation entries read it; screens receive lambdas. It is not injected from Koin in feature code (runtime-only
object; Koin's compile-time check, KOIN-D003, would fail).

```kotlin
interface Navigator<T : AppNavKey> { fun goBack(); fun navigate(destination: T) }
```

## D-NAV-05: One back stack per top-level tab

- `NavigationState` holds a `NavBackStack` per tab plus the current tab (all `rememberSerializable`).
- `navigate(tabRoute)` switches tab (clearing the current tab's stack back to its root); any other route is pushed on the
  current tab's stack.
- `goBack()` pops; at a tab root it returns to the start tab; on the start tab it exits.
- Top-level entries are marked with `metadata = TopLevelDestination.applyAsDestination()` (a `NavMetadataKey`) so the
  tab scene knows them.

## D-NAV-06: Scenes and decorators own the chrome

- A scene strategy shows top-level destinations in a horizontal pager.
- Scene decorators add the bottom bar / rail (`BottomNavigationSceneDecoratorStrategy`), derived keys, and the animated
  visibility scope for shared elements (`AnimatedScopeSceneDecoratorStrategy`).
- The bottom navigation is a floating glass bar on compact widths and a rail on medium+; the selected-tab indicator is
  movable content in a `LookaheadScope` animated with `animateBounds`.

## D-NAV-07: Leaving a screen from deep inside

Components that need to navigate (open a video from a message bubble) emit a request through the screen's mediator; the
screen collects it and calls its navigation lambda (`rememberUpdatedState` for the lambdas). Results back to an earlier
screen use a small shared holder (D-UDF-11).

## D-NAV-08: Root-owned destinations

Destinations without a feature yet (a placeholder tab) are a `RootNavKey` sealed type and a `rootNavigationModule` in
`root-navigation`, registered alongside the feature routes.
