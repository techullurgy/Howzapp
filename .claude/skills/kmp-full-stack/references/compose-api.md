# Compose API Decisions

Decision records `D-UI-nn`. Compose Multiplatform (Material 3 used only underneath the custom design system).

## D-UI-01: Screen = entry impl → VM-bound screen → stateless content

```kotlin
@Factory
internal class IStatusEntryListScreenImpl : IStatusEntryListScreen {
    @Composable override operator fun invoke(onOpenStatus: (String) -> Unit, onCreateStatus: (StatusCreatorStart) -> Unit) {
        StatusEntryListScreen(onOpenStatus, onCreateStatus)
    }
}

@Composable
internal fun StatusEntryListScreen(
    onOpenStatus: (userId: String) -> Unit,
    onCreateStatus: (StatusCreatorStart) -> Unit,
    viewModel: StatusEntryListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StatusEntryListScreenContent(state = state, onOpenStatus = onOpenStatus, onCreateStatus = onCreateStatus,
        onRetry = viewModel::onRetry, onDiscard = viewModel::onDiscard)
}
```

- `XxxScreenContent(state, on…)` draws the **whole** screen (scaffold, bars) and is what previews and UI tests use.
- Parts that own their own ViewModels or platform wrappers are passed in as **slots**
  (`ConversationScreenContent(topBar = { … }, messages = { modifier -> … }, inputBar = { … })`).
- Navigation leaves the screen as lambdas; screens never touch the navigator.

## D-UI-02: Collect with lifecycle

Always `collectAsStateWithLifecycle()` (never `collectAsState()`); for flows without an initial value pass
`initialValue`. Remember a flow you create in composition (`remember(useCase) { useCase() }`).

## D-UI-03: Stability

- UI state and UI models are `@Immutable data class`es; lists inside them are treated as immutable by convention.
- Lambdas passed down are method references or stable lambdas; long-lived callbacks used inside effects go through
  `rememberUpdatedState`.
- Derive cheap flags with `derivedStateOf` only when they change less often than their inputs; otherwise compute inline.

## D-UI-04: Effects

- `LaunchedEffect(key)` to collect one-off events and mediator requests; keys are the objects whose replacement must
  restart the effect.
- `snapshotFlow { … }` inside `LaunchedEffect` to turn Compose state (drag offset, settled anchor) into a flow.
- `DisposableEffect` to release platform resources owned by a composable.
- `SideEffect` to push composition values into non-Compose objects (`state.updateAnchors(anchors)`).

## D-UI-05: The design system is the only source of look

**Decision.** All colours, shapes, motion and type come from one `AppDesign` provided by `AppTheme(design = …)` and read
through `AppThemeProvider` (`colors`, `shapes`, `motion`, `typography`, `mesh`, `design`). Components never hard-code a
colour, shape or duration.

- `AppDesign(palette, shapes, motion, typography, mesh)` is an `@Immutable data class` with presets in `AppDesigns`
  (`Default` = one line to restyle the app) and `copy` for mixing.
- `AppThemeColors` is an interface of semantic tokens derived from the palette for light/dark
  (`surfaceColor`, `mutedContentColor`, `onPrimaryColor`, domain tokens like `messageCardYouColor`).
- Locals are `staticCompositionLocalOf` (they change rarely). `MaterialTheme` gets a matching colour scheme so M3
  dialogs, menus and progress indicators fit, but screens use the app's components.
- Components live in `core-presentation/components` with an `App` prefix (`AppScaffold`, `AppTopBar`, `AppButton`,
  `AppTextField`, `AppChip`, `AppFab`, `AppAvatar`, `AppListRow`, `AppText`, `AppIcon`, `AppAsyncImage`).
- Effects in `effects/` (`AppMeshBackground`, `Modifier.glass(shape, fill)`, `brandGradient()`), motion helpers in
  `animation/`, adaptive helpers in `adaptive/`.
- Icons are `ImageVector`s built in code (`theme/icons/`), exposed `by lazy`.

## D-UI-06: Adaptive layout by width class

- `WidthClass` = Compact (< 600dp) / Medium (< 840dp) / Expanded; `AdaptiveBox { width -> … }` for components.
- Lists that should grow columns on wide windows use `LazyVerticalGrid(GridCells.Adaptive(340.dp))` with full-span
  headers instead of a separate tablet layout.
- Wrapping rows of chips/actions use `FlexBox`.
- Navigation: floating bottom bar on compact, a rail on medium and wider (decided in the navigation scene).
- Screen previews add `wideCases` drawn at 1024 × 720 for screens that rearrange.

## D-UI-07: Lists

- Stable keys (`key = { it.id }`) and `contentType` for heterogeneous lists (message types, separators).
- `Modifier.animateItem()` on items, plus `staggeredEntrance(index)` for first appearance.
- Chat-style lists: `reverseLayout = true`, newest first; scroll requests arrive as events from the ViewModel.
- Paging: `collectAsLazyPagingItems()` on a flow that was `cachedIn` in the ViewModel.
- Loading: shimmering skeleton items; empty states are their own components.

## D-UI-08: Composition locals for cross-cutting context only

Used for: theme (`AppThemeProvider`), navigator (`LocalAppNavigator`), shared-transition scopes, the screen's
`ViewModelStoreProvider` and `SaveableStateHolder`, and event sinks (`LocalMessageEvents`, `LocalMediaDownloads`). A
local whose absence is legal (previews) has a `null` default and callers degrade gracefully; a required one errors
with a clear message (`error("No Navigator provided: use inside Nav3App")`).

## D-UI-09: Testability hooks

- `Modifier.testTag("snake_case_name")` on interactive and state-bearing nodes (`filter_all`, `new_group`).
- Components that would create a ViewModel check for their scope and return `null` when outside it
  (`rememberMessageItemViewModel` → null outside a conversation), so they render from parameters in previews/tests.
- `LocalInspectionMode.current` switches off infinite animations and platform engines in previews and render tests.

## D-UI-10: Previews

- Every previewable composable has private `@Preview`s in the **same file**, one previewable component per file.
  Imports from `androidx.compose.ui.tooling.preview.*`.
- A private `PreviewParameterProvider` covers each distinct state of the component; content is wrapped in
  `AppPreview { … }` (theme, mesh background, image placeholder handler for Coil, padding).
- Shared sample data lives in the presentation module's `preview/` package (`StatusPreviewFixtures`).
- **Screen-level previews** (the exception to "same file"): `screenpreviews/XxxScreenPreview.kt` draws the screen's
  stateless `XxxScreenContent` for every state the screen can be in:

```kotlin
internal class StatusEntryListScreenStates : ScreenPreviewParameterProvider<StatusEntryListUiState>() {
    override val cases = listOf(
        "Loading" shows StatusEntryListUiState(),
        "Empty" shows StatusEntryListUiState(isLoading = false),
        "Recent and viewed" shows sampleState,
    )
    override val wideCases = listOf("Recent and viewed" shows sampleState)   // optional, adaptive screens
}

@Composable
internal fun StatusEntryListScreenPreviewBody(case: ScreenPreviewCase<StatusEntryListUiState>) =
    ScreenPreview(case) { StatusEntryListScreenContent(state = it, onOpenStatus = {}, onCreateStatus = {}, onRetry = {}, onDiscard = {}) }

@Preview
@Composable
private fun StatusEntryListScreenPreview(@PreviewParameter(StatusEntryListScreenStates::class) case: ScreenPreviewCase<StatusEntryListUiState>) =
    StatusEntryListScreenPreviewBody(case)
```

`ScreenPreviewParameterProvider` generates a light and a dark preview per case and names them through
`getDisplayName` ("Loading", "Loading · Dark", "… · Wide"). `ScreenPreview(case)` draws phone-sized (360 × 760), no
padding. `screenpreviews/ScreenPreviewsRenderTest` renders every case on JVM in inspection mode; add each new screen
there, and add a case whenever a screen gains a state. Copies of both helpers are in `assets/code/`.

## D-UI-11: Presentation package layout

In `*-presentation-impl`, group by **screen/area**, not by file type: `entrylist`, `entrylist.components`, `viewer`,
`viewer.item`, `creator.camera`, `conversation.input`, `conversation.messages.item.content`. A screen's wiring,
ViewModel, mappers and UI models sit in its area package; stateless composables go in `components`/`item`; shared
pieces in `common`/`model`; Koin modules in `di`; fixtures in `preview`; screen previews in `screenpreviews`. Tests
mirror the packages. Keep the package table in the feature's knowledge-base file current.

## D-UI-12: Images and resources

- Remote images through Coil 3 (`AppAsyncImage`); previews get a grey `ColorImage` via `LocalAsyncImagePreviewHandler`.
- Compose resources use one package (`cmp` template `resources.packageName`) with `exposedAccessors: true`.
- User-visible strings are currently inline English literals in presentation code; if a project localises, move them to
  Compose resources in one change rather than mixing styles.
