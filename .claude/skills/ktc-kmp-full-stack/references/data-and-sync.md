# Data, Persistence, Network and Sync

Decision records `D-DATA-nn`.

## D-DATA-01: One Room database, entities owned by features

**Decision.** Each feature's `<f>-db` module declares its entities, DAOs, relations and `ColumnTypeConverters`
(Room 3, `androidx.room3`, KSP processor in the module). `root-database` declares the single `@Database`
(`@ConstructedBy`, all entities listed, `version`, `room.schemaLocation: ./schemas`) and exposes every DAO as a
`@Singleton` provider in a `DatabaseDaoModule`. The builder is a per-platform `PlatformModule`
(`BundledSQLiteDriver`, `setQueryCoroutineContext(Dispatchers.IO)`).

**Why.** Cross-feature transactions and a full wipe need one database; ownership of tables still sits with the feature.

- Stored models (`StatusContentStored`, `StatusOutboxStatusStored`) are DB-specific types with converters; mapping to
  domain happens in `data`.
- A schema change bumps `version` and needs a migration once the app has shipped (the reference is still at v1 with no
  migrations, which is acceptable only before release).

## D-DATA-02: Transactions and wipe through a port

```kotlin
interface Database {                                       // core-database
    suspend fun <R> withWriteTransaction(block: suspend () -> R): R
    suspend fun <R> withReadTransaction(block: suspend () -> R): R
    suspend fun clearAll()                                 // session ended: next user sees nothing
}
```

Local repositories use it for multi-table writes ("store the posted status and complete the outbox entry together",
"enqueue only if idle" in one transaction). Sign-in and sign-out call `clearAll()`.

## D-DATA-03: HTTP through `SafeNetworkRequest`

**Decision.** Feature code never sees Ktor. `core-network-http` defines `NetworkClient.execute<T>(params)`,
`NetworkRequestParams` (method, url, body, …), `NetworkConfig(maxRetries, retryDelay)`, `HttpException(status)` and
`SafeNetworkRequest`, which returns `Flow<Result<T>>` / suspend `Result<T>` and:
- retries `IOException`, HTTP 429 and 5xx with exponential back-off up to `maxRetries`; never 4xx;
- rethrows cancellation; turns everything else into `Result.failure`.

`base-network` implements it with Ktor (`KtorNetworkClient`) and provides three variants by qualifier: default
(auth-enabled: bearer tokens), `@PublicNetwork` (no auth: sign-in), `@NonLocalNetwork` (no auth, no JSON negotiation, infinite
request timeout, 30 s socket timeout: presigned S3 uploads). The server base URL is configured in one place in
`base-network` (or the request params), never in feature code.

Remote APIs (`internal class RemoteStatusApi : StatusApi`, `@Singleton(binds = [StatusApi::class])`) post contract
request DTOs to `XxxApiRoutes` constants and map responses. **Reads retry; writes do not** (`READ_CONFIG` /
`WRITE_CONFIG`): writes are retried by their outbox processor, which must see the failure.

## D-DATA-04: Route constants per feature

```kotlin
internal object StatusApiRoutes {
    /** POST StatusFeedRequest → StatusFeedResponse */
    const val STATUS_FEED = "/api/v1/status/feed"
    /** POST NewStatusRequest → NewStatusResponse */
    const val CREATE_STATUS = "/api/v1/status"
}
```

Each constant's KDoc names the method, request DTO and response DTO. Paths are relative to the client's base URL.

## D-DATA-05: Session and tokens

- `core-session`: `AuthInfo(id, accessToken, refreshToken)` + `UserSessionPreferences` (`observeAuthInfo`,
  `setAuthInfo`, profile-setup flag). `base-session` implements it with DataStore Preferences.
- Ktor `Auth { bearer { cacheTokens = false; loadTokens { …stored… }; refreshTokens { refresh() } } }`:
  tokens are read from the store on every request (switching user needs no cache clear); one refresh on 401 shared by
  concurrent requests; if the failed request carried an older token than the stored one, just retry with the stored
  pair; a refresh rejected with 401/403 ends the session (`setAuthInfo(null)`); offline/5xx keeps it.
- `SessionEndedObserver` watches signed-in → signed-out (`runningFold`) and wipes local data (`Database.clearAll()`),
  covering forced and normal sign-outs.

## D-DATA-06: Realtime through one websocket

- `core-network-websockets` defines `WebSocketManager<In, Out>` / `WebSocketConnectionStatus`; `base-network`
  implements it with Ktor WebSockets (ping 10 s) and the contract's `WebSocketJson`.
- `infra-sync-impl` connects only while signed in **and** the system network is up (`combine(session, network)`),
  retries with back-off, and exposes `SyncManager.connectionStatus` (eagerly shared) and `incomingFlow`.
- Server events are small triggers (`chat.sync_trigger`, `status.sync_trigger`, `user.updated`); the feature's sync
  observer then pulls with HTTP (`since`/`lastSeqNo` cursors) and writes to the DB.

## D-DATA-07: Incremental sync with cursors

- Conversations: handshake lists conversations; each syncs `seqNo > lastSeqNo` ascending; history pages go `seqNo <
  key` newest first; pending acks returned by the server are re-sent.
- Statuses: feed `since = latest stored createdAt`; known ones untouched (`saveNewStatuses`); expiry handled locally
  by an observer that wakes at the earliest expiry.
- Users referenced by other features are fetched on demand and **observed**, so names appear when they arrive.

## D-DATA-08: Paging

Paging 3 (`paging-common`, `room3-paging`, `paging-compose`): Room `PagingSource` + a `RemoteMediator` for history;
the ViewModel inserts separators (`insertSeparators`) and `cachedIn(viewModelScope)` before combining.

## D-DATA-09: Uploads and downloads

- Upload: get a presigned URL (`/signing-url?sizeBytes=`), `PUT` the file through the `@NonLocalNetwork` client with
  progress (`core-network-fileupload`), then `/commit`. Progress is written to the outbox row; a retry does not
  re-upload a file that already uploaded (the entry stores the public URL).
- Download: `core-download` (`FileDownloader`, `MediaStorage`, platform implementations) + a per-media download row and a
  `MediaDownloadObserver`; one `MediaDownloadViewModel` per media component.

## D-DATA-10: Mappers live at the boundary they cross

`data/mappers/XxxMappers.kt`: DTO ↔ domain (`StatusDto.toStatusItem(seenByMe)`, `StatusContent.toDto(mediaId)`) and
entity ↔ domain. Presentation has its own domain → UI mappers. DTOs never pass `data`; entities never pass `data`.
