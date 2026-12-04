# Testing Decisions

Decision records `D-TEST-nn`.

## D-TEST-01: Tests sit beside the code and mirror its packages

`test/` (common, runs on every target) and `test@android/` (Robolectric-only) mirror `src/` packages. Fakes and
fixtures live in `test/` (`StatusTestSupport.kt`, `FakeStatusFeed`, `FixedClock`, `Now`, builders like
`user("alice")`, `item(…)`), never in `src/`. The default verification is `./kotlin test -m <module> -p jvm`.

## D-TEST-02: What each layer tests

| Layer | Tests | How |
|---|---|---|
| `domain-impl` | use case rules and errors, tasks (retries, FAILED), observers (start/stop on connection) | `runTest`, fake repositories, fixed clock and ids |
| `data` | route + DTO building (`RemoteStatusApiTest`), DTO ↔ domain mappers, repository delegation and mapping | Mokkery mocks of `XxxApi`/local repo, `ktor-client-mock` for clients |
| `db` / `root-database` | DAO queries, converters | JVM, in-memory database |
| `presentation-impl` VMs | state transitions, guards, saved state, error messages | `Dispatchers.setMain(UnconfinedTestDispatcher())`, `object :` use-case fakes, real `SavedStateHandle()` |
| `presentation-impl` mappers | `build…`, `to…Ui`, time formatting | plain unit tests |
| components / screens | rendering per state, clicks → callbacks, test tags | `runComposeUiTest` (v2) on the stateless content inside `AppTheme` |
| screen previews | every case renders | `ScreenPreviewsRenderTest` (D-TEST-05) |
| platform wrappers | command → state reduction, stale generations dropped | `Default*Wrapper` + `Fake*Engine` |
| scoping | Koin scope resolution, scope lifetime, saved-state separation | `ConversationScopeResolutionTest`, `ConversationComponentScopeTest` (fails without the wrapper) |

## D-TEST-03: Fakes over mocks; mocks only for narrow interactions

- Use cases are interfaces, so ViewModel tests pass `object : RetryFailedStatusUseCase { override suspend fun invoke(id: String) = …record… }`.
- Repositories and feeds that change over time are hand-written fakes backed by `MutableStateFlow`.
- Mokkery (`mock<StatusApi> { everySuspend { getStatusFeed(5_000) } returns Result.success(listOf(dto)) }`,
  `verifySuspend`) for ports where one call matters. Never mock data classes or value objects.

## D-TEST-04: Coroutines

- `runTest` everywhere; virtual time (`advanceTimeBy`, `advanceUntilIdle`, `runCurrent`), never `delay`-based sleeps.
- `Dispatchers.setMain(UnconfinedTestDispatcher())` in `@BeforeTest`, `resetMain()` in `@AfterTest` for ViewModel and UI tests.
- `WhileSubscribed` state: collect in `backgroundScope` (or read `state.value` after subscribing) so the upstream runs.
- Turbine for flow emission sequences where order matters.

## D-TEST-05: Screen preview render test per presentation module

`screenpreviews/ScreenPreviewsRenderTest` renders every `ScreenPreviewParameterProvider` case in
`LocalInspectionMode provides true`, switching cases through one `mutableStateOf` and `waitForIdle()`; it also asserts
display names are unique and both themes are present. A crash in any screen state fails the build. A copy is in
`assets/code/ScreenPreviewsRenderTest.kt`.

## D-TEST-06: UI test conventions

- Draw the stateless component/screen inside `AppTheme { … }`; record callbacks into lists (`calls.opened += it`).
- Find by `onNodeWithTag("…")` or visible text; assert visibility and callback contents.
- Android-only behaviour (Robolectric) goes to `test@android`, with the JUnit 4 runner from the `compose-uitest` template.

## D-TEST-07: Determinism

No real clock, no real network, no real platform engines, no sleeps. Inject `Clock`/ids (D-CODE-04). A bug fix comes
with a test that fails before the fix. Tests are named as backtick sentences describing behaviour.

## D-TEST-08: Architecture rules

The frontend relies on module boundaries (a module cannot import what it does not depend on) plus review of `import`s.
If a project wants an automated check, add a JVM test that scans each module's imports for forbidden packages
(`io.ktor` outside `base-network`, `androidx.room3` outside `*-db`/`root-database`/`data`, etc.).
