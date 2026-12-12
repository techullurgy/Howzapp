package com.techullurgy.howzapp.feature.status.presentation.impl

import kotlinx.coroutines.flow.update
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUserUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveUsersUseCase
import MediaPlayerWrapper
import PlaybackState
import PlaybackStatus
import PlayerCommand
import androidx.compose.runtime.mutableStateOf
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewer
import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import com.techullurgy.howzapp.feature.status.domain.api.usecases.MarkStatusAsViewedUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusFeedUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveStatusViewersUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.ObserveUserStatusesUseCase
import com.techullurgy.howzapp.feature.status.domain.api.usecases.RefreshStatusViewersUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainUserFromUserIdUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

internal val Now: Instant = Instant.fromEpochMilliseconds(10_000_000_000)

internal val FixedClock = object : Clock {
    override fun now(): Instant = Now
}

internal fun textContent(text: String = "Hi") = StatusContent.Text(text, 0xFF336699)

internal fun item(
    id: String,
    userId: String = "alice",
    hoursAgo: Int = 1,
    seen: Boolean = false,
    content: StatusContent = textContent(),
) = StatusItem(
    id = id,
    userId = userId,
    content = content,
    createdAt = Now - hoursAgo.hours,
    expiresAt = Now - hoursAgo.hours + 24.hours,
    seenByMe = seen
)

internal fun userStatuses(userId: String, vararg items: StatusItem) = UserStatuses(userId, items.toList())

internal fun user(
    id: String,
    name: String? = id.replaceFirstChar { it.uppercase() },
    type: UserExistType = UserExistType.CONTACT,
) = User(UserId(id), null, type, "+91$id", name, UserOnlineStatus.None)

internal fun videoMedia(url: String = "https://cdn/v.mp4") = StatusMedia(url, null, "video/mp4", 1_000, null, null)

/** The feed all feed-based use cases read from. */
internal class FakeStatusFeed(initial: List<UserStatuses> = emptyList()) {
    val feed = MutableStateFlow(initial)

    val observeFeed = object : ObserveStatusFeedUseCase {
        override fun invoke(): Flow<List<UserStatuses>> = feed
    }

    val observeUser = object : ObserveUserStatusesUseCase {
        override fun invoke(userId: String): Flow<UserStatuses?> =
            feed.map { list -> list.firstOrNull { it.userId == userId } }
    }
}

/** An in-memory users table for the user use cases; [store] adds or replaces a user, like a later fetch. */
internal class FakeUsers(vararg users: User) : ObserveUsersUseCase {
    private val byId = MutableStateFlow(users.associateBy { it.userId })

    fun store(user: User) = byId.update { it + (user.userId to user) }

    override fun invoke(userIds: List<UserId>): Flow<List<User>> = byId.map { users -> userIds.mapNotNull { users[it] } }

    val observeOne = object : ObserveUserUseCase {
        override fun invoke(userId: UserId): Flow<User?> = byId.map { it[userId] }
    }

    val observeOwner = object : ObserveOwnerUserUseCase {
        override fun invoke(): Flow<User?> = byId.map { users -> users.values.firstOrNull { it.userExistType == UserExistType.OWNER } }
    }

    val obtain = object : ObtainUserFromUserIdUseCase {
        override suspend fun invoke(userId: UserId): User? = byId.value[userId]
    }
}

internal class FakeStatusInteractions {
    val viewed = mutableListOf<String>()
    val refreshed = mutableListOf<String>()
    val viewers = mutableMapOf<String, MutableStateFlow<List<StatusViewer>>>()

    fun viewersOf(statusId: String) = viewers.getOrPut(statusId) { MutableStateFlow(emptyList()) }

    val markViewed = object : MarkStatusAsViewedUseCase {
        override suspend fun invoke(statusId: String) { viewed += statusId }
    }

    val observeViewers = object : ObserveStatusViewersUseCase {
        override fun invoke(statusId: String): Flow<List<StatusViewer>> = viewersOf(statusId)
    }

    val refreshViewers = object : RefreshStatusViewersUseCase {
        override suspend fun invoke(statusId: String): Result<Unit> {
            refreshed += statusId
            return Result.success(Unit)
        }
    }
}

/** Records commands and mirrors Load/Play/Pause into its playback state. */
internal class FakeMediaPlayer : MediaPlayerWrapper {
    val dispatched = mutableListOf<PlayerCommand>()
    override val playbackState = mutableStateOf(PlaybackState())
    override fun dispatch(command: PlayerCommand) {
        dispatched.add(command)
        when (command) {
            is PlayerCommand.Load -> playbackState.value = playbackState.value.copy(
                activeTrackId = command.trackId,
                status = PlaybackStatus.READY,
                isPlaying = command.autoPlay
            )
            PlayerCommand.Pause -> playbackState.value = playbackState.value.copy(isPlaying = false)
            PlayerCommand.Play -> playbackState.value = playbackState.value.copy(isPlaying = true)
            else -> Unit
        }
    }
}
