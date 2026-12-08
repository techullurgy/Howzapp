# Unidirectional Data Flow and State

Decision records `D-UDF-nn`. State flows down, events flow up:

```
Room DB ──Flow──► use case ──Flow──► ViewModel.combine(…).stateIn ──StateFlow<UiState>──► Screen ──► stateless Content
   ▲                                       │                                                    │
   └──── repository write ◄── use case ◄── on<Event>() ◄──────────── lambdas / MessageEvent ◄───┘
```

## D-UDF-01: The database is the single source of truth

**Decision.** UI state is derived from flows that read the local database. Commands write to the database (directly or
via the outbox) and the change reaches the UI through the same flows. A network response is never pushed into UI state
directly. Optimistic updates are database writes (a reaction row written before the server call).

## D-UDF-02: One immutable `UiState` per screen or component

**Decision.** Each ViewModel exposes `val state: StateFlow<XxxUiState>`. `XxxUiState` is an `@Immutable data class`
with defaults that describe the first frame (`isLoading = true`, empty lists). Nested display models (`StatusEntryUi`,
`PendingStatusUi`) are `@Immutable` too and hold display-ready values (`timeText = "5m ago"`, `progressPercent`), not
domain objects. Convenience getters are allowed (`val hasUnseen get() = segmentsSeen.any { !it }`).

Multi-step flows model the step as a sealed type inside the state (`CreatorStep.Capture(mode) | ReviewImage(path) | …`).

## D-UDF-03: State is derived with `combine` + `stateIn`

```kotlin
val state: StateFlow<StatusEntryListUiState> = combine(observeFeed(), observePending()) { feed, pending -> feed to pending }
    .flatMapLatest { (feed, pending) ->
        combine(observeOwner(), observeUsers.observeUserMap(feed.map { UserId(it.userId) })) { owner, users ->
            buildStatusEntryList(feed, users, owner, pending, now = clock.now())   // pure mapper, unit-tested
        }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatusEntryListUiState())
```

- Always `SharingStarted.WhileSubscribed(5_000)` (survives rotation, stops 5 s after the UI leaves).
- Local input state (step, flags, message) is private `MutableStateFlow`s combined into the public state.
- The mapping from domain to UI is a pure top-level function in a `XxxMappers.kt` file of the same area.
- Related data that may arrive later (a user's name fetched after the list was built) is **observed**, not read once,
  so it appears without a refresh.
- Paging: `Pager(...).flow.cachedIn(viewModelScope)` *before* combining with other flows.

When a ViewModel's state is pure input (no upstream flows), an explicit backing field
`val state: StateFlow<S> field = MutableStateFlow(S())` is enough.

## D-UDF-04: Events go up as functions; the ViewModel decides

- Screen-level: one `on<Event>()` function per user intent (`onRetry(id)`, `onModeSelected(mode)`, `onPostText()`),
  passed to the stateless content as lambdas or method references (`onRetry = viewModel::onRetry`).
- Component-level with several events: a sealed `XxxEvent` + `fun onEvent(event: XxxEvent)`
  (`MessageItemViewModel<S, E>`).
- Guards live in the ViewModel (`if (isPosting.value) return`), so double taps are harmless.
- Commands run in `viewModelScope.launch { try { … } catch (CancellationException) { throw } catch … finally { … } }`
  and turn failures into a message in state.

## D-UDF-05: One-off effects are a channel, not state

**Decision.** Navigation and "close" requests that must happen once are a `Channel` exposed as a flow:

```kotlin
private val closeChannel = Channel<Unit>(Channel.CONFLATED)
val closeEvents: Flow<Unit> = closeChannel.receiveAsFlow()
```

The screen collects them in a `LaunchedEffect` and calls the navigation lambda (read through `rememberUpdatedState`).
Messages to show (errors, hints) are **state** (`message: String?`) with an acknowledgement event (`onMessageShown()`),
so they survive rotation.

## D-UDF-06: Large screens are split into atomic components with their own ViewModels

**Decision.** A complex screen (the conversation) is composed of components, each with its own ViewModel and state:
top bar, message list, interactions, input bar, and one ViewModel per visible item that has behaviour. The screen only
creates a `ViewModelStoreProvider` and places the components; it never knows which ViewModels exist.

- Components talk to each other only through a **scoped mediator** (`@Scoped ConversationMediator`): reply target,
  selection, scroll requests, navigation requests, action errors as `StateFlow`/`SharedFlow` backing fields.
- Navigation requested from deep inside a component goes mediator → screen → navigation lambda.
- Whole-item gestures (tap, long press, double tap, swipe) are sent as a sealed `MessageEvent` to a composition local
  (`LocalMessageEvents`) handled by one interactions ViewModel. Lists never grow callback parameters per gesture.
- An item ViewModel (`XxxMessageViewModel`) exists only when the item type has behaviour. It is cleared when the item
  scrolls away, so it keeps only rebuildable state; durable state goes to the DB or a scoped holder.
- Each component runs inside `ConversationComponentScope(key)`, which wraps it in
  `rememberSaveableStateHolder().SaveableStateProvider(key)` so its `SavedStateHandle` is saved and kept separate from
  other components' (lazy list items already get one per item key).

## D-UDF-07: Text input: `TextFieldState` owned by the ViewModel

**Decision.** Text input is a `TextFieldState` created by the component's ViewModel and saved in its `SavedStateHandle`:

```kotlin
@OptIn(SavedStateHandleSaveableApi::class)
val draft: TextFieldState = savedStateHandle.saveable(key = "draft", saver = TextFieldState.Saver) { TextFieldState() }
private val hasDraftText = snapshotFlow { draft.text.isNotBlank() }      // derived UI flags
```

The stateless composable takes `draft: TextFieldState` and binds `BasicTextField(state = draft)`. The ViewModel reads
`draft.text`, clears it with `clearText()` **only after** the send succeeded, and sets it with
`setTextAndPlaceCursorAtEnd`. `rememberTextFieldState()` appears only in previews and tests.

## D-UDF-08: What survives process death

Each ViewModel's KDoc says what it saves. Rule of thumb: typed text, selected mode/tab and other cheap user choices go in
`SavedStateHandle` (with string keys in a `companion object`); review steps holding large files do not (they reopen at
capture). Navigation back stacks are saved by Navigation 3 (routes are `@Serializable`).

## D-UDF-09: Platform wrappers are command/state machines

**Decision.** Player, recorder and camera wrappers expose `val playbackState: State<PlaybackState>` and a single
`fun dispatch(command: PlayerCommand)`. Native engines emit `SharedFlow<NativeXxxEvent>` tagged with a generation id;
the common `DefaultXxxWrapper` drops events from stale generations and reduces the rest into state (a `StateStore`).
Composables and ViewModels never call engine methods directly.

## D-UDF-10: The app shell is a state switch

`App()` collects `ObserveAuthStateUseCase()` with `collectAsStateWithLifecycle(initialValue = null)` and renders a blank
frame (null), the sign-in flow, profile setup, or the tabs keyed by user id. Sign-out is a state change, not a navigation.

## D-UDF-11: Cross-screen results through a small shared holder

A result one screen hands to another (show this message when you return) is a `@Singleton` holder with a
`StateFlow<Map<key, value>>` and a `take(key)` that removes it (ref: `ConversationJumps`), collected by the target screen.
