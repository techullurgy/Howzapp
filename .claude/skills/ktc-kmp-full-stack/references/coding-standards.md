# Kotlin Coding Standards

Decision records `D-CODE-nn`. MUST = every change. SHOULD = default; deviate only with a comment saying why.

## D-CODE-01: Kotlin 2.4 explicit backing fields; never `_name`

**MUST.** Expose mutable state through an explicit backing field:

```kotlin
@Scope(ConversationScope::class)
@Scoped
internal class ConversationMediator {
    val replyToMessage: StateFlow<MessageUiItem?>
        field = MutableStateFlow<MessageUiItem?>(null)

    val navigationRequests: SharedFlow<ConversationNavigationRequest>
        field = MutableSharedFlow<ConversationNavigationRequest>(extraBufferCapacity = 16)

    fun clearReplyTarget() { replyToMessage.value = null }       // inside: the MutableStateFlow
}
```

Inside the class the property is the field type (`state.value = …`, `state.update { … }`, `events.tryEmit(…)`); outside
it is the declared read-only type. Works for `override val`. Locals or lambda parameters with the same name hide the
property, so rename them.

When the field type is not a subtype of the exposed type (a `Channel` exposed as `receiveAsFlow()`), keep a separate
`private val` with a descriptive name (`closeChannel`, `eventsChannel`), never `_events`.

Derived state that is *computed* from flows is not a backing field: use `combine(…).stateIn(…)` (see `udf-and-state.md`).
Lazily built values use `by lazy`.

## D-CODE-02: `internal` by default

**MUST.** Implementations, ViewModels, UI models, mappers, Koin modules other than the feature's public configuration are
`internal`. `public` only for what other modules consume: `*-api` interfaces/models, `core-*` APIs, the feature's
`xxxFeatureConfiguration`, and Koin `@Module` classes another module `includes`.

## D-CODE-03: One concern per file; packages mirror folders

- A ViewModel file holds only the ViewModel. Its `remember…`/composition-local glue sits beside it
  (`RememberMediaDownload.kt`).
- A ViewModel-bound composable and its stateless counterpart are separate files (`ConversationInputBar` /
  `ChatInputBar`).
- One previewable component per file (see `compose-api.md`).
- Small top-level helpers that serve the file's class may stay (`mimeTypeOf`, `Long.toWholeSeconds` next to
  `StatusCreatorViewModel`). A helper used by more than one area moves to `common`.
- The package path equals the folder path under the module's root package.

## D-CODE-04: Inject time and identity

**MUST.** Code a test must control takes `clock: Clock = Clock.System` (`kotlin.time.Clock`/`Instant`) and
`newId: () -> String = { Uuid.random().toString() }` (`kotlin.uuid.Uuid`) as trailing constructor parameters with
production defaults. Never call `Clock.System.now()` or `Uuid.random()` inline in domain or ViewModel code.

```kotlin
@Factory
internal class DefaultCreateStatusUseCase(
    @Provided private val statusRepository: StatusRepository,
    private val clock: Clock = Clock.System,
    private val newId: () -> String = { Uuid.random().toString() },
) : CreateStatusUseCase
```

The same trick injects platform functions into ViewModels: `resolveFile: (String) -> PlatformFile = PlatformFileFactory::create`.
Koin's compiler plugin uses the default when a parameter has one.

## D-CODE-05: Errors and results

- **MUST** rethrow `CancellationException` from every `catch (e: Exception)` / `runCatching` around suspend code:
  ```kotlin
  try { … } catch (e: CancellationException) { throw e } catch (e: IllegalArgumentException) { … }
  ```
- **MUST** report expected failures at the data boundary as `Result<T>`; APIs and `fetch*` never throw for "offline" or
  "server said no". Map transport errors (`IOException`, `HttpException`) in `data`; they never reach presentation raw.
- **SHOULD** use a sealed result when callers behave differently per outcome (`CreateStatusResult`,
  `MessageActionResult`), and a small typed error (`MessageActionError.NoConnection | NotAllowed(reason) | Rejected |
  Unknown`) with a `toMessage()` mapper in presentation.
- `require(...)` for broken invariants, with the rule in the message. The ViewModel catches
  `IllegalArgumentException` and shows `e.message`.
- `core-domain` has `DomainResult`/`ErrorCode`, used in few places. Prefer `Result` + sealed results for new code; do not
  add a third style.

## D-CODE-06: Coroutines

- Observation is `Flow`; one-shot work is `suspend`.
- Never `GlobalScope`, never `runBlocking` in production code. Background work runs on the app `CoroutineScope`
  (`@Singleton fun provideCoroutineScope() = CoroutineScope(SupervisorJob())` in `root-di`), injected with `@Provided`.
- `flatMapLatest` when a new upstream value must cancel the previous dependent work (connection state → pending entries).
- `mapLatest` for "process the newest item, cancel the old one".
- `distinctUntilChangedBy { it.id to it.status }` before expensive work so progress updates do not restart it.
- Retries: exponential back-off (`(1L shl attempt).seconds`), bounded attempts, then a terminal state (FAILED).

## D-CODE-07: Types

- Value classes for identifiers that cross features (`UserId`). Route and UI ids stay `String`.
- `kotlin.time.Duration` for limits (`StatusRules.MaxVideoDuration = 30.seconds`), `Instant` for times; epoch millis only
  in DTOs.
- Domain models are immutable `data class`es and `sealed interface` hierarchies (`StatusContent.Text | Image | Video | Audio`,
  `StatusDraft.*`). Exhaustive `when` without `else` on sealed types.

## D-CODE-08: Naming

| Thing | Convention | Example |
|---|---|---|
| Use case | `<Verb><Noun>UseCase` / `Default<…>` | `ObserveStatusFeedUseCase` / `DefaultObserveStatusFeedUseCase` |
| Observer | `<Noun><Purpose>Observer` / `Default<…>` | `StatusOutboxUpstreamObserver` |
| Task | `<Noun><Action>Task` | `StatusOutboxProcessTask`, `StatusMediaUploadTask` |
| Repository | `<Noun>Repository` / `<Noun>RepositoryImpl`, `<Noun>LocalRepository` | `StatusRepositoryImpl` |
| Remote API | `<Noun>Api` / `Remote<Noun>Api`, routes `<Noun>ApiRoutes` | `RemoteStatusApi`, `StatusApiRoutes` |
| Screen entry | `I<Name>Screen` / `I<Name>ScreenImpl` | `IStatusViewerScreen` |
| Screens | `<Name>Screen` (VM-bound), `<Name>ScreenContent` (stateless, whole screen) | `StatusEntryListScreenContent` |
| UI state / model | `<Name>UiState`, `<Thing>Ui` | `StatusEntryListUiState`, `StatusEntryUi` |
| Mappers | `toDomain()`, `toDto()`, `toEntity()`, `to<Thing>Ui()`, `build<Name>()` | `buildStatusEntryList(…)` |
| ViewModel handlers | `on<Event>()` | `onRetry`, `onPostText`, `onMessageShown` |
| Tests | backtick sentences | `` `before the first emission the list is loading` `` |

## D-CODE-09: Comments and KDoc

- KDoc on every public contract (ports, use cases, routes, screen interfaces) and on ViewModels: what it owns, what it
  saves, what survives process death.
- Comments explain *why* and business rules (`// First: a forced sign-out must wipe the data before anything else syncs it again.`).
  They do not narrate code.
- Cross-module rules go into the feature's knowledge-base file too, not only into a comment.

## D-CODE-10: Text fields use `TextFieldState`

**MUST.** `BasicTextField(state = …)` / `TextField(state = …)` only; never `value`/`onValueChange`. Ownership and saving:
see `udf-and-state.md` (D-UDF-07).
