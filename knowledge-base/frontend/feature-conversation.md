# Feature: Conversation (chats) — frontend knowledge base

> **Maintenance rule:** whenever you work on this feature (code, DTOs, DI, tests, dependencies),
> update this file in the same change if anything described here becomes wrong or incomplete.
> Keep `todos/todo-conversation.md` (open work) in step with it. Siblings: [feature-status.md](feature-status.md), [feature-users.md](feature-users.md), [feature-auth.md](feature-auth.md).

State: client side implemented and tested (JVM; common tests of data/domain/users/presentation also ran
on the iOS simulator). Backend, app shell wiring and known gaps: see `todos/todo-conversation.md`.

## 1. Module map

All under `howzapp-frontend/features/chats/` (module folder names must be unique across the repo).

| Layer | Module (path in `project.yaml`) | Role |
|---|---|---|
| DB | `chats-db` | Room3 entities, DAOs, relations, type converters |
| Domain API | `chats-domain-api` | models, `ConversationRepository`, use case / task / observer interfaces, `ChatSyncManager` |
| Domain impl | `chats-domain-impl` | `Default*` use cases, tasks, observers (`@Factory` / `@Singleton`) |
| Data | `chats-data` | `RemoteConversationApi`, repositories, mappers, paging mediator, sync manager, upload task |
| Presentation API | `chats-presentation-api` | `ChatRoute`, `IConversationScreen`, `IConversationListScreen`, `IVideoMessagePlayerScreen`, group screens (`INewGroupScreen`, `IGroupInfoScreen`, `IAddGroupMembersScreen`) |
| Presentation impl | `chats-presentation-impl` | screen, ViewModels, components, UI models |
| DI | `chats-di` | `chatFeatureConfiguration` (Koin); also provides `MediaStorage` and `FileDownloader` |
| Shared | `core/core-download` (`howzapp-frontend/core/core-download`) | platform-abstracted file downloads + private media storage (see 2.4) |

Dependency direction: presentation-impl → domain-api ← domain-impl; data → domain-api + db; `chats-di`
includes all of them plus the **users** feature (senders, presence). Registered in `root-database`
(`HowzappRoomDatabase`, schema still v1, no migrations) and started from `root-di` (`SyncCoordinator`).

## 2. Layers

### 2.1 UI (presentation)

### Package layout of `chats-presentation-impl` (`src/`, mirrored in `test/`)

One folder (= one package) per screen/area; inside it the screen wiring, ViewModels, mappers and UI state sit next to the composables they serve;
`.../components` and `.../item` hold stateless composables with their previews. Nothing is grouped by file type across areas.

| Package (under `...chats.presentation.impl`) | Contents |
|---|---|
| `conversationlist` | `ConversationListScreenImpl`, stateless `ConversationListScreenContent` (scaffold + list), `ConversationListViewModel`, `ConversationListMappers`, `ConversationListItemUi` (UI models, `ConversationFilter` All / Unread) |
| `conversationlist.components` | `ConversationListContent`, `ConversationListHeader` (title + filter chips), `ConversationListItem`, `ConversationCardSkeleton`, `ConversationListEmpty`, `ConversationAvatar`, `UnreadCountBadge` |
| `conversation` | screen + scope: `ConversationScreenImpl`, stateless `ConversationScreenContent` (scaffold with top bar / messages / composer slots), `ConversationScopeHolder`, `ConversationViewModelStore`, `ConversationMediator`, `ConversationAudioCoordinator` |
| `conversation.messages` | message list: `ConversationMessages` (ViewModel-bound) + stateless `MessagesList`, `MessageGrouping` (bubble anchor, lazy content types), `ChatContentViewModel`, `MessageEvent` + `LocalMessageEvents` + `MessageInteractionsViewModel` (whole-message events), `ConversationUiMappers`, `SelectableMessage`, `SwipeToReply`, pending rows, `ReportSeenIncomingMessages` |
| `conversation.messages.item` | `MessageItemViewModel` contract + `rememberMessageItemViewModel`; the bubble chrome: `MessageContainer`, `PersonMessageItem`, `PersonMessageRow` (side + avatar), `ReplyQuote`, status icon, system banner/message, profile marker |
| `conversation.messages.item.content` | one file per message type (`TextMessageUiItem`, `ImageMessageUiItem`, …) and their parts (`ImageTile`, `WavePattern`); for types with behaviour also `XxxMessageViewModel` + binding `XxxMessageItem` (voice, audio, video; `PlayableAudioItemViewModel` shared by voice/audio) |
| `conversation.messages.separator` | date / unread / combined separators |
| `conversation.input` | `ConversationInputBar` (ViewModel-bound) + stateless `ChatInputBar`, `WaveformDownsample`, `ChatInputViewModel`, `VoiceRecorderRow`, `ReplyPreview`, action buttons |
| `conversation.topbar` | `ConversationTopBar` (ViewModel-bound) + stateless `ChatTopAppBar`, `ChatTopBarViewModel`, `SelectionTopBar`, `HeaderProfilePicture` |
| `conversation.media` | `MediaDownloadViewModel`, `RememberMediaDownload` (`rememberMediaDownload`, `MediaDownloadBinding`, `LocalMediaDownloads`), `MediaDownloadButton`, `MediaDownloadStatusUi` (`needsAction`, `actionIcon`, `progressText`, …), `ProgressRing`, `FormatFileSize` |
| `conversation.videoplayer` | video player: `VideoMessagePlayerScreenImpl`, `VideoMessagePlayerViewModel`, stateless `VideoMessagePlayerContent` (+ `VideoPlayerTopBar`, `VideoPlayerControls`, `VideoSeekBar`), `VideoSource` (`resolveVideoSource`) |
| `conversation.common` | helpers used across areas: `MessagePreviewText` (`previewText`, `senderName`, call/system labels), `OwnerMetadataColors` (`tint`, `muted`), `DurationFormat` (`formatDuration`), `TimeFormat` (`instantFormatToString`, `formatLastSeen`, `toLocalDateTime`) |
| `common.memberpicker` | the contact picker shared by new group and add members: `PickableContactUi` (+ `pickableContacts`), `MemberPicker` (`MemberPickerUiState`: search field, picked strip, list, loading / no contacts / no match), `ContactPickRow`, `SelectedMembersRow` |
| `common.group` | `GroupPhotoPicker` (photo + camera badge, upload spinner, read-only for non-admins), `GroupError.toMessage()` |
| `newgroup` | `NewGroupViewModel`, `NewGroupUiState` + `NewGroupStep` (Members → Details), `NewGroupScreen` (photo picker), `INewGroupScreenImpl`, `NewGroupScreenContent`; `components/NewGroupDetails` |
| `groupinfo` | `GroupInfoViewModel`, `GroupInfoUiState` + `GroupMemberUi` + `GroupInfoDialog`, `GroupInfoScreen`, `IGroupInfoScreenImpl`, `GroupInfoScreenContent` (+ `GroupInfoActions`); `components/` `GroupInfoHeader`, `GroupMemberRow`, `RenameGroupDialog`, `MemberActionsDialog`, `ConfirmGroupChangeDialog` |
| `starred` | `StarredMessagesViewModel`, `StarredMessagesUiState` + `StarredMessageUi`, `StarredMessagesScreen`, `IStarredMessagesScreenImpl`, `StarredMessagesScreenContent`; `components/StarredMessageRow` |
| `createpoll` | `CreatePollViewModel`, `CreatePollUiState`, `CreatePollScreen`, `ICreatePollScreenImpl`, `CreatePollScreenContent`; `components/PollOptionField` |
| `addmembers` | `AddGroupMembersViewModel`, `AddGroupMembersUiState`, `AddGroupMembersScreen`, `IAddGroupMembersScreenImpl`, `AddGroupMembersScreenContent` |
| `common` | helpers shared by the list and the conversation screen: `ObserveUserMap` (`ObserveUsersUseCase.observeUserMap(ids)`: stored users by id, re-emitted when one is stored or changes) |
| `conversation.model` | UI models: `ConversationUiItem`, `ListItem`, `MessageUiItem`, `OwnerMetadata`, … |
| `di`, `preview` | Koin modules (`@ComponentScan` covers all sub-packages), preview fixtures (`ChatPreview`) |
| `screenpreviews` | screen-level previews: `ConversationListScreenPreview`, `ConversationScreenPreview`, `VideoMessagePlayerScreenPreview` (see §6) |

Put a new file in the package of the area it belongs to; a new area gets a new package.

- **Look & motion** (design system: [`design-system.md`](design-system.md)): bubbles take their shape from
  `AppThemeProvider.shapes.bubble(mine, tail)` (your messages get the brand gradient); message rows enter with
  `animateItem` + `staggeredEntrance`; `SwipeToReply` drives a `SeekableTransitionState` with the drag fraction (the reply
  icon scales, turns and fills as you pull, then settles); `ChatTopAppBar` is a floating glass pill whose subtitle
  (typing / online / last seen) swaps with `AnimatedContent` and whose avatar has a pulsing ring when online;
  `ChatInputBar` is a glass pill whose attach menu (`FlexBox`) appears with `AnimatedVisibility` and whose
  send / mic / save button morphs with `AnimatedContent`.

- **Entry:** `IConversationScreen(conversationId)` (impl `IConversationScreenImpl`, `@Factory`). Navigation:
  `ChatRoute.ConversationRoute(conversationId)` is bound in `chatNavigationModule` (Nav3 `navigation<>`). Its entries navigate with `LocalAppNavigator.current` (`core-navigation`, provided by `Nav3App`), never `koinInject<Navigator>()`: the navigator exists only at runtime, so Koin's compile-time check (KOIN-D003) would fail.
  `ChatRoute.ConversationListRoute` is bound to the conversations list (below); tapping a row navigates to `ConversationRoute`.
- **Conversations list** (`IConversationListScreen(onOpenConversation, onNewGroup)`, impl `IConversationListScreenImpl`;
  a "New group" floating button opens `ChatRoute.NewGroupRoute`):
  `ConversationListScreen` (wires `ConversationListViewModel`) → stateless `ConversationListContent`: a `LazyVerticalGrid`
  (`GridCells.Adaptive(340.dp)`: one column on phones, more on wide windows) whose full-span first item is
  `ConversationListHeader` (gradient "Chats" title, `FlexBox` of filter chips "All · n" / "Unread · n", tags
  `filter_all` / `filter_unread`); then six shimmering `ConversationCardSkeleton`s while loading, `ConversationListEmpty`
  ("No conversations yet", or "All caught up" under the Unread filter) or the cards (`animateItem` + `staggeredEntrance`)
  → `ConversationListItem` = glass card (accent border when unread) with `ConversationAvatar` (picture or first letter) + title + last-message line + time + `UnreadCountBadge` ("99+" above 99, the count rolls and pops when it changes).
  The filter lives in the ViewModel (`onFilterChange`, not saved); `ConversationListUiState` carries `filter`, `totalCount` and `unreadCount`.
  The "New group" `AppFab` (tag `new_group`) shows its label only while the grid is at the top.
  The card, its avatar and title are shared elements (`SharedElementKeys.conversationCard/Avatar/Title(id)`): opening a chat grows
  the card into the conversation screen (`sharedBoundsOrSelf` on `ConversationScreenContent`) and flies avatar and title into `ChatTopAppBar`.
  `ConversationListViewModel` observes the signed-in user (`ObserveOwnerUserUseCase`) and the users it needs (`ObserveUsersUseCase`,
  so a name stored after the list was built shows up at once),
  then `ConversationSummary.toListItemUi` (`screens/ConversationListMappers.kt`) builds `ConversationListItemUi`:
  title/avatar = peer (direct) or group; preview = `content.previewText()`, prefixed by **"You: "** when I sent it (direct and group),
  by the **sender's name** in a group, nothing for the peer in a direct chat or for system events; deleted → "This message was deleted";
  no message → "No messages yet". Time label = `HH:mm` today, "Yesterday", "3 Dec", "3 Dec 2023" (`formatListTimestamp`).
- **Screen scoping** (`ConversationScreenImpl.kt`): one `ViewModelStoreProvider` per conversation
  (`rememberViewModelStoreProvider(key = conversationId)`); every component takes its own
  `ViewModelStoreOwner` from it inside `ConversationComponentScope(key)` (`"top_bar"`, `"content"`,
  `"interactions"`, `"input"`), so the screen never knows which ViewModels exist. The scope also wraps the
  component in `SaveableStateProvider(key)` of the screen's `rememberSaveableStateHolder()`
  (`LocalConversationSaveableStateHolder`), which gives it its own `LocalSavedStateRegistryOwner`: without it all
  components shared the screen's registry, where `SavedStateHandle`s are filed by ViewModel key only, so the input
  draft was lost on process death (or restored into another component). Covered by `ConversationComponentScopeTest`
  (fails without the wrapper). Message item ViewModels already get a registry per item from `LazyColumn`. A Koin `ConversationScope` is held by `ConversationScopeHolder` (a
  ViewModel in the same provider) so it survives configuration changes and closes only when the screen
  leaves. Scaffold = `ConversationTopBar` + `ConversationMessages` + `ConversationInputBar`.
- **Atomic UI:** each part has its own ViewModel (`@KoinViewModel`, `@Scope(ConversationScope::class)`,
  `@InjectedParam conversationId`):
  - `ChatContentViewModel` — the list's data only: paged messages + date/unread separators
    (`insertSeparators`), pending (outbox) messages, marks messages read, scroll-to-first-unread /
    to-message offsets (it follows the mediator's scroll requests). Senders come from the conversation's members,
    observed (`ObserveConversationUseCase` + `ObserveUsersUseCase`), so names fetched later appear; you and former
    members are read once from the store. The paged flow is `cachedIn` before it is combined with the other flows.
  - `ChatInputViewModel` — draft text, reply target, sends text / images / document / voice via
    `SendMessageUseCase`; clears draft only after the enqueue succeeded. The draft is a `TextFieldState`
    (`draft`) saved in the ViewModel's `SavedStateHandle` (key `draft`, `TextFieldState.Saver`), so it survives
    rotation and process death; `ChatInputBar`'s `BasicTextField(state = draft)` edits it directly and
    `ChatInputUiState.hasDraftText` is derived with `snapshotFlow`.
  - `ChatTopBarViewModel` — conversation header (direct peer with live presence, or group), selection
    mode with its actions (`SelectionActions` / `selectionActions(...)`: reply one; edit your one text message;
    star or unstar — unstar when all are starred —; delete your messages for everyone after `DeleteMessagesDialog`),
    and the overflow menu ("Group info" for groups, "Starred messages"). Star and delete go through
    `StarMessagesUseCase` / `DeleteMessagesUseCase`; a failure is put on the mediator's `actionError`, shown in the
    composer's error line. The peer / members are observed (`ObserveUsersUseCase`); a user not stored yet shows
    as `unknownUser(id)` until the lookup stores them.
  - `MessageInteractionsViewModel` — handles `MessageEvent`s, the gestures/actions every message shares
    (see "Message events" below).
  - Item ViewModels (`VoiceMessageViewModel`, `AudioMessageViewModel`, `VideoMessageViewModel`) — one per
    visible item of that type (see "Message events").
- **`ConversationMediator`** (`@Scoped` in `ConversationScope`): the only channel between the
  component ViewModels — reply target, selected messages, scroll-to-message events, and navigation
  requests (`ConversationNavigationRequest.OpenVideo`) that the screen turns into `onOpenVideo`.
- **Message events (how a message's events reach a ViewModel):**
  - *Whole-message* events — `MessageEvent.Tapped / LongPressed / DoubleTapped / SwipedToReply / ReplyQuoteClicked /
    RetryPendingClicked / DeletePendingClicked` — are sent to `LocalMessageEvents`, provided by
    `ConversationMessages` with `MessageInteractionsViewModel::onEvent`. It decides what they mean (long-press
    selects, a tap toggles selection only while something is selected, double tap toggles the user's ❤️ like —
    or acts as a tap while selecting, and does nothing on unsent (`outbox_…`) or deleted messages — swipe sets the
    reply target, quote asks the list to jump, retry/delete call the outbox use cases), keeping cross-message
    state in the mediator. Because `SelectableMessage` listens for double taps, a single tap on the bubble fires
    only after the double-tap timeout (content taps such as play or open video are unaffected).
  - **Reactions display:** `MessageReactionsBadge` under the bubble (`PersonMessageItem`): reactions grouped by
    emoji (`toReactionCounts`, most used first), up to 3 emojis plus the total when more than one person reacted.
    The like appears at once because the use case writes the message row first (optimistic).
    `MessagesList` therefore takes no event callbacks (only `onIncomingMessagesSeen`, which is list-level).
    A new gesture on every message (e.g. double-tap to like) = one `MessageEvent` case + its handling.
  - *Content* events go to the item's own ViewModel: each type with behaviour has `XxxMessageUiState`,
    sealed `XxxMessageEvent`, `XxxMessageViewModel : MessageItemViewModel<S, E>` (`@Scope(ConversationScope)`,
    `@InjectedParam messageId`), stateless `XxxMessageUiItem` and a binding `XxxMessageItem(message, content)`
    that creates the ViewModel with `rememberMessageItemViewModel(messageId)` (tied to the item's composition;
    null outside a conversation screen, so previews/component tests render from the message alone).
    Voice/audio: `TogglePlayback(localPath) / Play / Pause / SeekTo` through the audio coordinator; video: `Open`
    (refused for unsent `outbox_…` messages) → mediator navigation request.
  - Types without behaviour (text, image, GIF, sticker, document, location, contact, poll, call, system,
    separators) have no ViewModel yet; downloads stay in the per-media `MediaDownloadViewModel` (an image has
    one per photo), and the binding routes the download action there. An item ViewModel is cleared when its
    item scrolls away, so it keeps only state that can be rebuilt (durable state goes in the DB or a
    conversation-scoped holder like the audio coordinator).
- **`ConversationAudioCoordinator`**: owns the conversation's single `MediaPlayerWrapper` (created on
  demand, released on stop/end and when the scope closes via `conversationScopeModule`'s `onClose`).
- **Components** (packages below `conversation.*`): `MessagesList` (reverse layout, paging), `PersonMessageItem`,
  `TextMessageUiItem`, `ImageMessageUiItem`, `VoiceMessageUiItem`, one file per other content type (`Video/Gif/Sticker/Audio/Document/Location/Contact/Poll/CallMessageUiItem`; shared `MessageFileRow`, `MessageCardText`, `FormatFileSize`), `MessageContainer`, `ReplyQuote`, `SwipeToReply`, `ChatInputBar` (text, image/document pickers, voice recorder),
  `ChatTopAppBar`, separators (`DateSeparatorItem`, `UnreadMessagesSeparatorItem`, `CombinedSeparatorItem`),
  system banners/messages, `ProfileMarkerItem`.
- **UI models:** `ListItem` (message or separator), `MessageUiItem`, `PendingMessageUiItem`,
  `ConversationUiItem` (Direct/Group), `OwnerMetadata` (You vs Other + read status), `OnlineStatus`
  (`Typing` / `RecordingAudio` have no data source yet).
- **Behaviour notes:** list is newest-first with `reverseLayout`; the paging key is `initialOffset`
  (first unread, else newest); unread separator is inserted where unread meets read; pending messages
  render below sent ones; swipe on a message sets the reply target.

- **Media components & downloads (one ViewModel per component):** every media-bearing component creates its
  own `MediaDownloadViewModel(conversationId, media)` (`@KoinViewModel`, tied to its composition via
  `rememberViewModelStoreOwner()`; image grid: one per tile via `key(media.id)`). Components obtain it through
  `rememberMediaDownload(conversationId, media)`, which reads `LocalMediaDownloads` (default = Koin ViewModel; tests
  supply a Koin-free version). `MediaDownloadViewModel.status` is a `MediaDownloadStatus`; `onAction()` downloads
  (NotDownloaded/Failed), cancels (Queued/Downloading) or does nothing.
  - `ImageMessageUiItem` (per-tile `ImageTile`): Downloaded → local file (`asFileUrl`); Unsupported (desktop) → remote
    url; otherwise thumbnail or grey placeholder + `MediaDownloadButton` (nothing else is fetched before download).
  - `VideoMessageUiItem`: thumbnail + play icon + duration, **always playable**: tapping calls `onOpen` (→ `VideoMessageViewModel` → mediator navigation request → screen's `onOpenVideo` → `VideoMessagePlayerRoute`); while the video is not on the device a small download chip (corner) only starts/cancels the download and never opens the player. A message still being sent (`outbox_…`) is not clickable.
  - Voice / Audio (`PersonMessageItem`): play button becomes download / progress / retry until the file is on the
    device; once it is, the button sends `TogglePlayback(localPath)` to the item's `VoiceMessageViewModel` /
    `AudioMessageViewModel`; the `ConversationAudioCoordinator` plays `MediaRequest.Local` only.
  - `DocumentMessageUiItem`: file icon becomes the download action, subtitle shows "Downloading n%".
  - `MediaDownloadButton` (round overlay: download + size, progress ring + cancel, retry) is a ViewModel-free composable.
  - Components default `conversationId = null` (previews/tests): no gating, media shown from its url.
  - GIFs and stickers are never downloaded (rendered from their url).

### 2.1d Changing sent messages: edit, delete, star, polls

Only sent (`isStored`: not `outbox_…`) messages can be changed. Two kinds of change:
- **Online** (asked of the server, then the stored message is fetched again with `refreshMessage`): edit, delete for
  everyone, close poll, edit poll. They need the connection; a failure says why (`MessageActionError` NoConnection /
  NotAllowed — not yours, too late, closed, deleted — / Rejected / Unknown → `MessageActionError.toMessage()`).
- **Queued** (personal; shown at once and kept in `PendingMessageActionEntity` until the server has them): star /
  unstar, poll votes, delete for me. One unsent change per message and kind (`PendingMessageAction.key`: a newer star
  replaces an older unstar, a newer vote an older vote). `PendingMessageActionsUpstreamObserver` (started by
  `SyncCoordinator`) sends them oldest first while connected; a lost connection or server trouble leaves the rest
  for the next time it is up; a refusal (not allowed, poll closed) drops the change and fetches the message again,
  which undoes what was shown.

Time limits (`MessageTimeLimits`, the same as `howzapp-common` `MessageLimits` and the server): editing a text
message or a poll within 15 minutes, deleting for everyone within 2 days; deleting for yourself always. The selection
bar hides what is too late (`selectionActions(selected, count, now)`).

- **Edit text:** select your one recent text message → edit → `ConversationMediator.selectEditTarget` → the composer
  (`ChatInputViewModel`) takes it as `EditingMessage` (id, seqNo, original text — kept in the `SavedStateHandle` with
  the draft, so an edit interrupted by process death comes back as an edit), fills the draft and shows `EditPreview`;
  attach and mic are hidden, send becomes "Save edit" (`EditMessageUseCase`). Unchanged text just stops editing;
  choosing a reply ends the edit.
- **Delete:** the selection's delete button opens `DeleteMessagesDialog`: "Delete for everyone" (only your recent
  messages, `DeleteMessagesUseCase`, then "This message was deleted") and "Delete for me" (any sent messages, deleted
  ones too: `DeleteMessagesForMeUseCase` removes them here at once and queues a Hide). A message hidden for you that
  arrives again (`MessageDto.hiddenForMe`) removes the stored copy instead of being saved
  (`ConversationLocalRepositoryImpl.saveMessages`), so your other devices drop it on their next sync.
- **Star:** select sent messages → star / unstar (`StarMessagesUseCase`: stored star set at once, queued). A starred
  message shows a small star in its bubble. **Starred messages** (`ChatRoute.StarredMessagesRoute`, from the chat's ⋮
  menu): newest first, each with a star to unstar it; tapping one goes back to the chat and scrolls to it
  (`ConversationJumps` — the starred screen asks, the conversation screen takes the request when shown again and
  sends it to the mediator's `requestScrollToMessage`).
- **Polls** (`PollMessageItem` + `PollMessageViewModel`): tap an option to vote (one answer: it becomes your vote,
  tapping it again removes it; several: toggles) — `VotePollUseCase` stores your choice in the poll at once and
  queues it. "View votes" opens `PollVotesDialog`. The sender gets "Close poll" (asked first, `ClosePollUseCase`):
  a closed poll says "Poll closed", keeps its votes and takes no more. **Create poll** (`ChatRoute.CreatePollRoute`,
  attach menu "Poll"): question, 2..12 option fields, "Allow multiple answers"; "Send" queues `MessageDraft.Poll`.
  **Edit poll** (select your recent open poll → edit → `ConversationNavigationRequest.OpenEditPoll` →
  `CreatePollRoute(conversationId, editMessageId)`): the composer starts from the poll once (`FindMessageUseCase`),
  remembers each option's id (`poll_option_ids` in the saved state, "" for new ones) so kept options keep their votes,
  can't change one / several answers, and "Save" sends `EditPollUseCase`; a closed or missing poll says it can't be
  edited.

### 2.1c Groups (create, info, members)

- **Routes / API:** `ChatRoute.NewGroupRoute`, `ChatRoute.GroupInfoRoute(conversationId)`,
  `ChatRoute.AddGroupMembersRoute(conversationId)` (all bound in `chatNavigationModule`). Entry points: the list's
  "New group" button; tapping a group's photo or name in the chat header (`ChatTopAppBar(onHeaderClick)` →
  `ChatTopBarViewModel.openGroupInfo()` → `ConversationNavigationRequest.OpenGroupInfo` → `IConversationScreen(onOpenGroupInfo)`);
  "Add members" in group info. After creating, the new-group screen is popped and the group opens.
- **New group** (`NewGroupViewModel`): step Members — searchable contacts (`ObserveContactsUseCase`), picked ones in a
  strip that stays when the search filters them out, "Next" once one is picked; step Details — photo (system image
  picker, uploaded on "Create"), name (1..100, counter), "Create" → `CreateGroupUseCase`; on success `createdEvents`
  emits the conversation id; a failure shows `GroupError.toMessage()` and keeps everything. Search, name, picks, step
  and photo are kept in the `SavedStateHandle`. The top-bar back arrow goes from Details back to Members (system back
  closes the screen, as elsewhere: no back handler yet).
- **Group info** (`GroupInfoViewModel(conversationId)`): header (photo, name, "Group · N members"), "Add members"
  (admins), members (you first, then admins, then by name; names observed, so they fill in), "Leave group". Admins:
  tap the photo to change it, the name to rename (`RenameGroupDialog`, text in the `SavedStateHandle`, "Save" only when
  changed and valid), another member for `MemberActionsDialog` (make / dismiss admin, remove → `ConfirmGroupChangeDialog`).
  One change at a time (`isWorking`); a failure shows its message on the screen. After leaving (or being removed) the
  screen shows "You're no longer a member" and only the group.
- **Add members** (`AddGroupMembersViewModel(conversationId)`): the same picker; current members are listed greyed out
  ("Already in the group") and can't be picked; "Add" → `ManageGroupMembersUseCase.add`, closes on success.
- **Layout:** group info is adaptive (`AdaptiveBox`): compact windows use one `LazyColumn`; medium and wider a two-column
  `Grid` (profile card at 38 %, members list beside it; tracks are `MinMax(0.dp, 1.fr)` so the grid never asks the lazy
  list for intrinsic sizes). `SelectedMembersRow` is a wrapping `FlexBox` inside a `LookaheadScope`: chips glide to their
  new place (`animateBounds`) when one is added or removed.

### 2.1b Video message player

- **Route/API:** `ChatRoute.VideoMessagePlayerRoute(conversationId, messageId)` (ids only: serializable, survives process death), `IVideoMessagePlayerScreen(conversationId, messageId, onClose)`;
  `IConversationScreen(conversationId, onOpenVideo)` gets the navigation callback from `chatNavigationModule`; the screen collects the mediator's `navigationRequests` and calls it (items never see navigation).
- **Source:** `ObtainVideoMessageUseCase` loads the video content (null when unknown / deleted / not a video). `resolveVideoSource(media, status)`: `Downloaded` → `MediaRequest.Local(file)`, every other state → `MediaRequest.Video(url)`.
  Chosen **once** when the screen opens; a download finishing or being cancelled while watching never restarts the video. If the downloaded file cannot be played it falls back to the url once.
  Downloading is optional; the player starts playing immediately.
- **Player ownership:** the `MediaPlayerWrapper` is created and released by `VideoMessagePlayerViewModel` (per route entry), not by `remember`, so the screen can change size/host (Nav3 minimize, see `todos/todo-conversation.md` §3b) without restarting.
  `VideoMessagePlayerContent` fills whatever size it gets and takes the video surface as a slot.
- **Download state = single source of truth:** the player's top bar uses `rememberMediaDownload(conversationId, media)` — the same database-backed state (`MediaDownloadEntity`, keyed by media id) the bubble uses. Neither side holds state of its own, so progress ("4%…") shows on both and a download started or cancelled on one side shows on the other
  (cancel deletes the record, state → `NotDownloaded`). Keep it that way: never give the player its own download state.
- **Where playback is missing** (desktop/JVM `NativePlayerEngine` is a `TODO()`): the screen shows "Video playback is not supported here" and keeps the download control.

### 2.2 Domain

Conversations list: `ConversationSummary(conversation, lastMessage?, unreadCount)`, `ObserveConversationSummariesUseCase`
(`DefaultObserveConversationSummariesUseCase`: newest activity first, conversations without messages last, ties by seqNo then id).

Models (`chats-domain-api/models`): `Conversation` (`Direct(to)` / `Group(title, avatarUrl, participants…)`),
`ConversationMessage` (+ `MessageContent` sealed: Text, Image, Video, Voice, Audio, Document, Gif, Sticker,
Location, Contact, Poll, Call, System), `MessageDraft` (Text/Images/Video/Document/Voice, each with
`replyTo`), `MessageOutboxEntry`, `OutboxMessage`, `MessageUpload(+Status)`, `PendingMessageAcks`,
`PendingMessageReaction` (emoji null = removed, `createdAt` orders sending), `MessageReaction` + `MessageReactionEmojis.LIKE` (❤️),
`MessageAcks` (`DeliveryReceipt`, `ReadReceipt`), `MessageDeliveryStatus` (SENT/DELIVERED/READ).
Sent-message changes: `MessageActions.kt` (`MessageActionError`, `MessageActionException`, `MessageActionResult`,
`MessageRef(conversationId, messageId, seqNo)`, `PollLimits`, `MessageTimeLimits`, `PollOptionEdit`,
`PendingMessageAction` + `PendingMessageActionKind` Star / Unstar / Vote / Hide), `MessageActionsRepository`, use
cases `EditMessageUseCase` (trims, refuses blank), `DeleteMessagesUseCase` (one by one, stops at the first failure),
`DeleteMessagesForMeUseCase`, `StarMessagesUseCase`, `VotePollUseCase` (these three: stored at once and queued),
`ClosePollUseCase`, `EditPollUseCase` (trims, checks 2..12 distinct options), `FindMessageUseCase`,
`ObserveStarredMessagesUseCase`; observer `PendingMessageActionsUpstreamObserver`; `PollMessage.closed`,
`ConversationMessage.hiddenForMe`; `MessageDraft.Poll(question, options,
multipleAnswers)` (validated and numbered by `DefaultSendMessageUseCase`).
Groups: `GroupErrors.kt` (`GroupError` NoConnection / NotAllowed / GroupFull / Rejected / UploadFailed / Unknown,
`GroupException`, `GroupResult`, `CreateGroupResult`, `GroupLimits` name ≤ 100, ≤ 255 other members),
`GroupRepository` (server calls only), use cases `CreateGroupUseCase`, `EditGroupUseCase` (rename, changeIcon),
`ManageGroupMembersUseCase` (add — stops at the first failure —, remove, setAdmin, leave). Their `Default*` impls store
what the server returns through `StoreConversationTask` (members first; a group whose members can't all be stored is
left for the sync, the change itself is done); member changes fetch the group again (`refresh`); leaving drops you
from the stored group, as the server no longer shows it to you. `StoreConversationTask` is shared with
`ConversationsSyncWithServerTask`.
`ConversationUsers.kt`: `Conversation.memberIds` (direct peer / group members), `ConversationMessage.referencedUserIds()`
(sender, reactions, poll voters, the user of a group event) and `changesConversation` (a system message: the stored
group details are out of date).

**Use cases (user-initiated)** — interface in api, `Default*` in impl:

| Use case | Purpose |
|---|---|
| `SendMessageUseCase` | draft → PENDING outbox entry + one upload per attached file (upload id == media id); returns outbox id; throws on empty draft |
| `ObserveForPagedMessagesUseCase` | `Flow<PagingData<ConversationMessage>>` from `initialOffset` |
| `ObserveConversationUseCase`, `ObserveConversationOutboxMessagesUseCase`, `ObserveUnreadMessagesCountUseCase` | reactive reads |
| `GetFirstUnreadOffsetUseCase`, `ResolveMessageOffsetUseCase` | scroll anchors |
| `MarkMessagesAsReadUseCase` | marks incoming messages read up to a seqNo and queues one `ReadReceipt` per newly read message |
| `ToggleMessageReactionUseCase(conversationId, messageId, emoji)` | one reaction per user: adds `emoji` (replacing the user's other reaction) or removes it if it is already theirs; writes the message's reactions locally first, then queues a `PendingMessageReaction`; returns the user's reaction afterwards, null when removed or not possible (unknown/deleted message, signed-in user not stored — needs the users `OWNER` row via `ObtainOwnerUserUseCase`) |
| `RetryFailedOutboxMessageUseCase`, `DeleteFailedOutboxMessageUseCase` | only for FAILED/CANCELLED entries; return false otherwise |
| `DownloadMediaUseCase(conversationId, media)` | queues a received media (also the retry); false when the platform cannot download or the url is not http(s); relative path `<conversation>/<mediaId>.<ext>` (`MediaFiles`) |
| `CancelMediaDownloadUseCase`, `ObserveMediaDownloadUseCase` | cancel/forget; `Flow<MediaDownloadStatus>` (NotDownloaded, Unsupported, Queued, Downloading, Downloaded(absolute local path, only while the file exists), Failed) |
| `ObserveMediaDownloadModeUseCase`, `SetMediaDownloadModeUseCase` | `MediaDownloadMode` AUTOMATIC (default) / MANUAL (no UI yet) |

**Tasks (system-initiated, plain classes)**: `ConversationsSyncWithServerTask` (handshake → per conversation: new
messages from the last seqNo; a conversation this device doesn't know, or a group after a group event, is fetched
with `GET /api/v1/conversations/{id}`; its members are stored first through `ResolveUsersUseCase` — a group is only
saved once **every** member is stored, because `GroupConversationParticipantsCrossRef` references `UserEntity`, else it
is retried on the next sync; a refresh that fails keeps the stored group; the users the messages name are looked up
before they are saved, best effort; a new conversation is saved even without messages; nothing is stored when a step
fails, so the next sync starts from the same seqNo), `MessageUpdatesHandlerTask` (re-fetch a known message),
`MessageReceiptsRequiredHandlerTask` (decide whether a server "receipt required" becomes a pending ack),
`PendingToReadyOutboxConverterTask` (upload files, swap local file → public url, PENDING → READY, else FAILED),
`NewMessageUpstreamTask` (send + store the server message), `AutoDownloadIncomingMediaTask` (after synced messages are stored: in AUTOMATIC mode downloads images, video, voice, audio, documents; skipped in MANUAL mode and where downloads are unsupported), `MediaDownloadUpdatesTask` (platform download update → stored state; Cancelled deletes the row), plus `SaveMessagesToLocalDatabaseTask` /
`MessageFileUploadTask` (interfaces, implemented in data).

**Observers (started by `SyncCoordinator`)**
- `ConversationSyncTriggerObserver`: consumes `ChatSyncManager.events` (sync trigger, message updated,
  delivery/read receipt required) and runs a full sync on every transition to `Connected`.
- `MessageOutboxUpstreamObserver`: only when connected; per conversation only the oldest unsent entry
  ("head") is processed — a FAILED/CANCELLED head blocks later entries until deleted or retried;
  conversations run in parallel; up to 3 send retries with exponential backoff (1s, 2s…); upload failure marks
  the whole batch FAILED.
- `MediaDownloadObserver`: subscribes to `FileDownloader.updates` (progress written only per 2 % step), then `reconcile()`s outcomes that happened while the app was not running; active rows the downloader no longer knows become FAILED.
- `PendingMessageAcksUpstreamObserver`: sends pending acks (`bufferUniqueSequential` by id) when connected,
  marks done on success.
- `PendingMessageReactionsUpstreamObserver`: same for reaction changes — oldest first (`createdAt`), one by one,
  marked done on success; every toggle is its own row so the server ends with the latest state.

### 2.3 Data

Conversations list: `ConversationDao.observeConversationSummaries()` returns `ConversationSummaryRelation` rows (conversation id, newest
message id, `COUNT(isRead = 0)` as unread count, `@Relation` to `ConversationRelation` and the last `ConversationMessageEntity`), ordered by newest
message; one Room flow re-emits on any change of conversations/messages. `ConversationRepository.observeConversationSummaries()` maps it with `toConversationSummary()`.

- **Repository:** `ConversationRepositoryImpl` (implements `ConversationRepository`) over
  `ConversationLocalRepository(Impl)` (Room, `Database.withWriteTransaction`) and `ConversationApi`.
- **Remote:** `ConversationApi` ← `RemoteConversationApi` over the authenticated `SafeNetworkRequest`.
  Reads retry transient failures (IO, 429, 5xx); writes (send message, acks) do **not** retry (callers do,
  and the outbox needs to see the failure). `syncConversationFromServer` pages until a short page.
  `fetchConversation` (`GET /api/v1/conversations/{id}` → `ConversationDto.toConversation()`: admins → `ADMIN`, the
  others `MEMBER`; every member's `joinedAt` is the group's `createdAt`, the DTO has no join times).
- **Sent-message changes:** `MessageActionsRepositoryImpl` over `ConversationApi` (`editMessage`, `deleteMessage`,
  `starMessage`, `votePoll`, `closePoll`, `editPoll`, then `ConversationRepository.refreshMessage`;
  `deleteMessageForMe` without a refetch; writes, not retried by the client — the queue retries);
  the queue: `PendingMessageActionEntity` / `PendingMessageActionDao` (upsert by key, `deleteIfUnchanged`),
  `ConversationMessageDao.updateStarred` / `deleteMessages`; errors →
  `toMessageActionException` (403 / 404 / 422 → NotAllowed, other 4xx → Rejected, IO → NoConnection).
  `ConversationRepository.observeStarredMessages` (DAO `observeStarred`, newest first).
- **Groups:** `GroupRepositoryImpl` (implements `GroupRepository`) over `ConversationApi` (`createGroup`, `updateGroup`,
  `addParticipant`, `removeParticipant`, `setAdmin`; writes, not retried) and `GroupIconUploader`
  (`FileUploadGroupIconUploader`: `/signing-url` + presigned PUT + `/commit`, like chat media). Errors →
  `GroupException` (`toGroupException`: 403 / 404 → NotAllowed, 422 with `group_full` → GroupFull, other 4xx →
  Rejected, IO → NoConnection; a failed photo upload → UploadFailed and nothing is sent).
- **Saving a group** (`ConversationLocalRepositoryImpl.saveConversation`) upserts it and its members and deletes members
  no longer listed (`ConversationDao.deleteGroupParticipantsNotIn`), so leaving / removal is reflected.
- **Paging:** `ConversationRemoteMediator` — REFRESH loads the newest page (`keySeqNo = Long.MAX_VALUE`),
  APPEND loads older than the last item's seqNo, PREPEND is a no-op (new messages arrive via websocket/sync).
  End reached when the page is empty or contains `seqNo == 1`. Skips the initial refresh when messages exist.
  Each loaded page's users (`referencedUserIds`) are looked up through `ResolveUsersUseCase` before it is stored.
- **Mappers:** `ConversationMappers`, `MessageMappers` (DTO ↔ domain ↔ entity), `OutboxMappers`,
  `ChatEventMappers` (websocket DTO ↔ `ChatEvent`, epoch ms ↔ `Instant`).
- **Sync:** `ChatSyncManagerImpl` adapts the infra `SyncManager<ServerToClient, ClientToServer>` to
  `ChatSyncManager` (filters `ChatBasedServerToClient`).
- **Uploads:** `DefaultMessageFileUploadTask` builds `UploadFileRequest`s for the batch's not-yet-completed
  uploads and writes each progress/complete/fail/cancel update into `MessageUploadsEntity`; cancellation
  signal = the batch's outbox row turning CANCELLED.
- **Media downloads:** `MediaDownloadRepositoryImpl` / `MediaDownloadSettingsRepositoryImpl` over Room (`MediaDownloadDao`,
  `MediaDownloadSettingsDao`); `DefaultSaveMessagesToLocalDatabaseTask` calls `AutoDownloadIncomingMediaTask` after its
  transaction (history paging via the remote mediator does **not** auto-download).
- **DB (`chats-db`):**
  - `ConversationEntity` (+ `DirectConversationEntity`, `GroupConversationEntity`,
    `GroupConversationParticipantsCrossRef` → `UserEntity`), relations `ConversationRelation`/`GroupConversationRelation`.
  - `ConversationMessageEntity` (FK → conversation cascade; unique `(conversation, seqNo)`; JSON-stored content,
    reactions, delivery status).
  - `ConversationMessageOutboxEntity` (unique `batchId`; status PENDING/READY/FAILED/CANCELLED; `replyTo`),
    `MessageUploadsEntity` (FK cascade to outbox by `batchId` and to conversation),
    `MediaDownloadEntity` (mediaId PK, status QUEUED/DOWNLOADING/DOWNLOADED/FAILED, progress, **relative** path; FK cascade to conversation; no row = not downloaded), `MediaDownloadSettingsEntity` (single row, no row = AUTOMATIC),
    `PendingMessageAcksEntity` (`isDone`), `PendingMessageReactionEntity` (id, conversationId, messageId, nullable
    `emoji`, `createdAt` epoch ms, `isDone`; index `(isDone, createdAt)`).
  - DAOs: `ConversationDao`, `ConversationMessageDao` (PagingSource, `updateReactions`), `ConversationMessageOutboxDao`,
    `MessageUploadsDao`, `PendingMessageAcksDao`, `PendingMessageReactionDao`, `MediaDownloadDao`, `MediaDownloadSettingsDao`. Converters: `ConversationColumnTypeConverters`.

### 2.4 Media downloads & `core/core-download`

Received media is downloaded into the app's private storage and **players/viewers use only local files**.

- **`core/core-download` (common API):** `FileDownloader` (`isSupported`, `updates: Flow<DownloadUpdate>` hot/no replay,
  `enqueue(DownloadRequest(id, url, relativePath, headers, wifiOnly))`, `cancel(id)`, `reconcile()`), `DownloadState`
  (Queued, Running(progress?), Completed(relativePath), Failed(reason, message), Cancelled), `MediaStorage`
  (`resolve/exists/delete` on relative paths; `MediaPaths.requireValid` rejects absolute/`..` paths),
  `createMediaStorage()` / `createFileDownloader(storage)` (expect/actual), `UnsupportedFileDownloader`,
  `testing.FakeFileDownloader` (in main sources, used by tests of dependants). Collect `updates` **before** `reconcile()`.
- **Android** (`DownloadManagerFileDownloader`): system `DownloadManager` (survives process death), destination
  `getExternalFilesDir("media")` (fallback `filesDir`; app-private, no permission), no notification
  (`DOWNLOAD_WITHOUT_NOTIFICATION` + `INTERNET` in the module manifest), progress by polling every 500 ms while active +
  `ACTION_DOWNLOAD_COMPLETE` receiver, `DownloadRegistry` (SharedPreferences) maps our id ↔ DownloadManager id for `reconcile()`.
  Context comes from an androidx.startup `DownloadContextInitializer`.
- **iOS** (`UrlSessionFileDownloader`): background `NSURLSession` (id `com.techullurgy.howzapp.downloads`), our id + path in
  `taskDescription`, file moved from the temp location into Application Support/media (excluded from backup); non-2xx
  responses fail as Http; outcomes with no collector are saved in `NSUserDefaults` and returned once by `reconcile()`.
  **The app delegate must forward `handleEventsForBackgroundURLSession` to `BackgroundDownloads.handleEvents(identifier, completion)`** (not wired yet, see todo).
- **JVM:** `UnsupportedFileDownloader`; status `Unsupported`, UI shows remote images and no download option.
- **Storage rule:** only relative paths are persisted (the iOS container path changes between installs/updates); resolve
  with `MediaStorage.resolve` when opening.
- **Not yet covered:** media of messages you sent from this device (they show the download action like received ones),
  settings UI, Wi-Fi-only, thumbnails (never generated), opening documents (see `todos/todo-conversation.md`).

## 3. API design

DTOs live in `howzapp-common` (`dto/`, `requests/`, `responses/`, `websocket/`); the client follows them.
Timestamps are epoch milliseconds. Route constants: `features/chats/chats-data/src/remote/ConversationApiRoutes.kt`
(served by the new backend's conversation service, `knowledge-base/backend.md`, and by `howzapp-fake-server`).

### HTTP

| Route | Request → Response | Notes |
|---|---|---|
| `POST /api/v1/conversations/messages/history` | `MessageHistoryRequest(conversationId, keySeqNo, loadSize)` → `MessageHistoryResponse(history)` | older than `keySeqNo`, newest first; `Long.MAX_VALUE` = newest page |
| `POST /api/v1/conversations/messages` | `NewMessageRequest(conversationId, localBatchId, messageContent, replyTo?)` → `NewMessageResponse(originalMessage, localBatchId)` | server must de-duplicate on `localBatchId` |
| `POST /api/v1/conversations/messages/acks` | `MessageAckRequest(conversationId, messageId, type DELIVERED/READ)` → empty | |
| `POST /api/v1/conversations/messages/reactions` | `MessageReactionRequest(conversationId, messageId, emoji?)` → empty | sets the caller's single reaction; `emoji` null removes it. |
| `POST /api/v1/sync/handshake` | none → `SyncHandshakeResponse(conversations)` | ids that have something to sync |
| `POST /api/v1/sync/conversation` | `SyncConversationRequest(conversationId, lastSeqNo, loadSize)` → `SyncConversationResponse(messages, pendingSyncDto)` | client pages until short page; `pendingSyncDto` (incoming messages fetched but not acked) ignored |
| `GET /api/v1/conversations[/{id}]` | → `ConversationsResponse` / `ConversationDto` | conversation details (type, peer, title, participants, admins, unread count); the client fetches `/{id}` for conversations it doesn't know and after group events (`RemoteConversationApi.fetchConversation`). Group, edit, delete, star and poll-vote routes below |
| `PATCH /api/v1/conversations/messages` | `EditMessageRequest(conversationId, messageId, text)` → empty | your own text messages |
| `POST /api/v1/conversations/messages/delete` | `DeleteMessageRequest(conversationId, messageId)` → empty | your own, for everyone |
| `POST /api/v1/conversations/messages/star` | `StarMessageRequest(conversationId, messageId, starred)` → empty | for yourself |
| `POST /api/v1/conversations/messages/poll-vote` | `PollVoteRequest(conversationId, messageId, optionIds)` → empty | replaces your votes; empty removes them; not on closed polls |
| `POST /api/v1/conversations/messages/delete-for-me` | `DeleteMessageRequest` → empty | hides it from you on all your devices (`MessageDto.hiddenForMe`) |
| `POST /api/v1/conversations/messages/poll-close` | `ClosePollRequest(conversationId, messageId)` → empty | your poll; `PollMessageDto.closed` |
| `PATCH /api/v1/conversations/messages/poll` | `EditPollRequest(conversationId, messageId, question, options: PollOptionEditDto(id?, title))` → empty | your open poll, within 15 minutes |
| `POST /api/v1/conversations/group` | `CreateGroupRequest(title, participantIds, avatarUrl?)` → 201 `ConversationDto` | the caller is added as admin |
| `PATCH /api/v1/conversations/{id}` | `UpdateGroupRequest(title?, avatarUrl?)` → `ConversationDto` | admins; adds a system message |
| `POST /api/v1/conversations/{id}/participants`, `DELETE …/participants/{userId}` | `AddParticipantRequest(userId)` / — → empty | admins add / remove; removing yourself is leaving |
| `POST` / `DELETE /api/v1/conversations/{id}/admins/{userId}` | — → empty | admins promote / demote |
| `GET /signing-url?sizeBytes=` | → `SigningUrlResponse(presignedUrl, publicUrl)` | then S3 `PUT` (via `KtorFileUploadClient`); media service |
| `POST /commit` | `CommitUploadRequest(publicUrl)` | confirms the upload |
| `POST /presence/query` | `PresenceQueryRequest(targetUserIds)` → `PresenceQueryResponse` | users feature, `PresenceApi` |

`MessageDto` = messageId, conversationId, seqNo, senderId, `MessageContentDto` (sealed, one case per content
type), timestamp, reactions, replyTo, forwarded/edited/starred/deleted, status, isRead.

### WebSocket (server → client, discriminator `type`)

`chat.sync_trigger`, `chat.message_updated(conversationId, messageId)`,
`chat.delivery_receipt_required(conversationId, messageId, timestamp)`,
`chat.read_receipt_required(…)`, and `presence.changed(userId, state ONLINE/OFFLINE/UNKNOWN, lastSeen?)`.
Events are hints; data is fetched over HTTP.

### Message send flow (end to end)

`SendMessageUseCase` → outbox row (PENDING) + uploads → `MessageOutboxUpstreamObserver` picks the conversation
head → `PendingToReadyOutboxConverterTask` (upload → public urls → READY) → `NewMessageUpstreamTask`
(`POST messages`, store returned message) → `markOutboxEntryAsComplete`. UI shows PENDING/READY/FAILED
entries as pending messages; failed ones offer retry/delete.

## 4. External dependencies overview

Versions: `libs.versions.toml` (repo root); references `$libs.<alias>`.

| Dependency | Used for | Where |
|---|---|---|
| Kotlin 2.4.21, Kotlin Toolchain (YAML, `kotlin build/test -m <module> -p jvm`) | build | all modules |
| Compose Multiplatform + Material3 | UI | presentation-impl (`cmp` template) |
| Koin 4.2.2 + koin-compiler-plugin 1.2.3 (`@Factory`, `@Singleton`, `@Scoped`, `@KoinViewModel`, `@InjectedParam`, `@Provided`, `@ComponentScan`) | DI; `koin-compose`, `-viewmodel`, `-navigation3` | all layers |
| Room3 3.0.3 + KSP, `room3-paging`, `sqlite-bundled` | local DB, PagingSource | chats-db, root-database |
| AndroidX Paging 3.5.0 (`paging-common`, `paging-compose`) | message paging + RemoteMediator | domain, data, presentation |
| Navigation3 (JetBrains 1.2.0) | routes (`AppNavKey`) | presentation-api/impl |
| Lifecycle ViewModel (2.11.0) | ViewModels, ViewModelStoreProvider | presentation-impl |
| kotlinx-coroutines 1.11.0, kotlinx-serialization 1.12.0-RC, kotlinx-datetime 0.8.0 | async, JSON, time | all |
| Ktor (inside `base/base-network`) | HTTP + websocket, via `core/core-network-http`, `core-network-fileupload`, `core-network-websockets` | data (not directly) |
| Coil 3.6.3 | image loading (`AppAsyncImage`) | `core/core-presentation` |
| Media3 1.11.1 | Android audio/video behind `core/core-ui-media` (`MediaPlayerWrapper`) | voice notes |
| Android `DownloadManager`, iOS `NSURLSession` (background), `androidx.startup` + `androidx.core` (ktx) | platform downloads, Android context init, receiver registration | `core/core-download` |
| Internal: `core/core-download` (`FileDownloader`, `MediaStorage`), `core/core-ui-filepicker`, `core/core-ui-voicerecorder`, `core/core-ui-permissions`, `core/core-files` (`PlatformFile`), `core/core-utils` (`bufferUniqueSequential`), `core/core-domain` (`AppConnectionState`), `infra/infra-sync-api` | platform capabilities | presentation / data |
| `core/core-ui-voicerecorder` `RecorderConfig.timeoutMs`: optional limit on recorded time (pauses excluded), enforced by `DefaultVoiceRecorderWrapper`; reaching it stops and keeps the file like `Stop`. Chats sets none, so voice notes run until the user stops them | voice-note length | presentation |
| App permissions: Android `RECORD_AUDIO` (`app/androidApp` manifest), iOS `NSMicrophoneUsageDescription` (`app/iosApp/src/Info.plist`) | voice-note recording (runtime request via `core/core-ui-permissions`) | app modules |
| Other features: **users** (`users-domain-api`; its modules come from `usersFeatureConfiguration`, included by `RootDiModule`) | sender info, owner (`OWNER` row), presence | chats-domain-api (exported) |
| Test: kotlinx-coroutines-test, Mokkery (`mokkery` template), compose-uitest, Robolectric 4.18.1 (DAO tests, JVM only) | tests | `test/` dirs |

## 5. Tests

Common `test` source sets (run on JVM/desktop; some also on iOS simulator): `core/core-download` (paths, fake/unsupported downloader), domain-impl (`DefaultObtainVideoMessageUseCaseTest`, `DefaultObserveConversationSummariesUseCaseTest`; media files, download use cases, observer reconcile/progress, auto download; sync, observers,
ordered outbox send, converter, mark-read, send use case), data (`ConversationSummaryMappersTest`; API, mediator, mappers/local repo, upload task,
sync manager, event mappers), presentation (`VideoMessagePlayerViewModelTest`, `VideoSourceTest`, `VideoDownloadSourceOfTruthTest`, `VideoMessageUiTest`; `ConversationListMappersTest`, `ConversationListViewModelTest`, `ConversationListUiTest`; `MediaDownloadViewModelTest`, `MediaDownloadUiTest` per media component and state, `MessageInteractionsViewModelTest`, `MessageItemViewModelsTest` (video open/outbox, voice+audio sharing the player), `MessageEventsUiTest` (gestures incl. double tap leave the list as events; reaction badge), double-tap handling in `MessageInteractionsViewModelTest`; domain `DefaultToggleMessageReactionUseCaseTest`, `DefaultPendingMessageReactionsUpstreamObserverTest`; data `MessageReactionDataTest`; DAO `MessageReactionsDaoTest`, ViewModels, mediator, scope holder/resolution, UI tests for
messages list, image item, swipe + presence, whole feature). Users and conversations from the server: `ConversationsSyncWithServerTaskTest` (unknown direct chat fetched and
saved without messages, unknown group saved once every member is stored and skipped otherwise or when the fetch fails,
a group event refreshes the group with a fallback to the stored one, message users looked up before saving; fakes
`FakeUserLookup`), `RemoteConversationApiTest` (`GET /api/v1/conversations/{id}`, admins/members, direct peer),
`ConversationRemoteMediatorTest` (a history page's users looked up first), `DataMappersAndLocalRepositoryTest` (members
who left are removed), `ConversationListViewModelTest` (a name stored later shows without a new summary; `FakeObserveUsers`).
Sent-message changes: `MessageActionUseCasesTest`, `DefaultSendMessageUseCaseTest` (poll drafts),
`MessageActionsRepositoryImplTest` (refetch only after success, status → error), `RemoteConversationApiTest`
(routes and bodies), `SelectionActionsTest`, `ChatTopBarActionsTest` (star / unstar, delete asks first, others'
messages can't be deleted, failure to the composer, edit), `ChatInputEditTest`, `PollMessageViewModelTest` (one
answer / several, removing a vote, failure, voter names), `StarredMessagesViewModelTest`, `CreatePollViewModelTest`
(fakes in `MessageActionsTestSupport.kt`); queue: `PendingMessageActionsUpstreamObserverTest` (order, refusal drops and refetches, a lost connection stops), `MessageActionUseCasesTest` (stars / votes / delete for me stored at once and queued, closed polls refuse, poll edits trimmed and checked); `DataMappersAndLocalRepositoryTest` (hidden messages removed instead of saved, closed polls and hidden flags mapped, pending changes round-trip, the limits equal `MessageLimits`); `SelectionActionsTest` (time windows, delete for me, poll edit), `ChatInputEditTest` (edit restored after process death), `CreatePollViewModelTest` (edit mode keeps option ids), `StarredMessagesViewModelTest` (tap asks the chat to show it); `ScreenPreviewsRenderTest` renders the starred and create-poll screens and
the new conversation states (selecting your message, editing, action failed).
Groups: `GroupUseCasesTest` (create trims and de-duplicates, refuses bad input without calling the server, a group
whose members can't be stored is left for the sync; rename / photo; add stops at the first failure and refreshes;
leave drops you), `GroupRepositoryImplTest` (photo uploaded first, failed upload sends nothing, status → `GroupError`),
`RemoteConversationApiTest` (group routes and bodies), `NewGroupViewModelTest`, `GroupInfoViewModelTest`,
`AddGroupMembersViewModelTest` (fakes in `GroupTestSupport.kt`; `settle()` flushes `TextFieldState` writes), and
`ScreenPreviewsRenderTest` renders every state of the three group screens. DAO tests: `root-database/test@jvm/test/outbox/*` and `root-database/test/test/media/MediaDownloadDaoTest.kt`. The Android `DownloadManager` and iOS `URLSession` actuals only compile in CI here and need manual verification (download, cancel, kill app mid-download then relaunch, 404, airplane mode).
Koin tip: don't use `KoinIsolatedContext` / `koinApplication` in new presentation tests of this module: the compiler plugin then validates scoped lookups of the existing tests and fails; use `LocalMediaDownloads` (see `MediaDownloadTestSupport.kt`).
Run e.g. `kotlin test -m chats-domain-impl -p jvm`.

## 6. Previews

Every previewable component has private `@Preview`s in **its own file** (one previewable component per file), driven by a
private `PreviewParameterProvider` that lists its unique states (owner You/Other, delivery statuses, download states, pending
send states, selection, light/dark, empty/long content…). Shared pieces:

- `AppPreview(isDarkTheme)` (`core/core-presentation`): theme + background + Coil placeholder for every image (no network in previews).
- `preview/ChatPreviewFixtures.kt`: `ChatPreview` sample users/media/messages, `ChatPreview.downloadStatuses`,
  `WithPreviewMediaDownload(status)` (feeds `LocalMediaDownloads`, no ViewModel/Koin), `PreviewBubble(owner)` (message bubble around a content component).
- Not previewed because they only wire ViewModels: `ConversationInputBar`, `ConversationTopBar`, `ConversationMessages`, `ConversationScreen`;
  `ReportSeenIncomingMessages` has no UI. `VoiceRecorderRow` needs the platform recorder (works on device/emulator previews).
- Convention: when you add or change a component, add/update its preview states in the same file.
- **Screen previews** (`screenpreviews/`, convention in `CLAUDE.md`): whole screens in every state, light and dark, named via
  `ScreenPreviewParameterProvider` (`core/core-presentation/preview`):
  - `ConversationListScreenPreview` → `ConversationListScreenContent`: loading, no conversations, conversations, all read, media/long previews.
  - `ConversationScreenPreview` → `ConversationScreenContent` with `ChatTopAppBar`/`SelectionTopBar`, `MessagesList`, `ChatInputBar`:
    loading, new conversation, chat (online), unread + last seen, group media not downloaded / downloading / downloaded / failed,
    selecting one / several, messages waiting to send (failed, waiting, uploading, sending), typing, replying, sending, could not send.
  - `VideoMessagePlayerScreenPreview` → `VideoMessagePlayerContent`: loading, not found, opening, buffering, streaming, paused, muted,
    streaming while downloading, download failed, playing from device, ended, no caption, network error, not supported.
  - `ConversationListScreenPreview` also has the Unread filter (with and without unread chats); it and `GroupInfoScreenPreview`
    add "· Wide" cases (`wideCases`, drawn at 1024 × 720) for the adaptive layouts.
  - `test/screenpreviews/ScreenPreviewsRenderTest` renders every case (sets `Dispatchers.Main` for `LazyPagingItems`).
