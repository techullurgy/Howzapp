package com.techullurgy.howzapp.fakeserver.status

import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.dto.StatusViewerDto
import com.techullurgy.howzapp.common.requests.NewStatusRequest
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.fakeserver.core.Clock
import com.techullurgy.howzapp.fakeserver.core.DAY_MILLIS
import com.techullurgy.howzapp.fakeserver.core.Ids
import com.techullurgy.howzapp.fakeserver.core.MediaUrls
import com.techullurgy.howzapp.fakeserver.core.badRequest
import com.techullurgy.howzapp.fakeserver.core.forbidden
import com.techullurgy.howzapp.fakeserver.core.notFound
import com.techullurgy.howzapp.fakeserver.realtime.ConnectionHub
import com.techullurgy.howzapp.fakeserver.realtime.Delivery
import com.techullurgy.howzapp.fakeserver.store.FakeStore
import com.techullurgy.howzapp.fakeserver.store.StatusRecord
import com.techullurgy.howzapp.fakeserver.store.StoreData

fun interface StatusPostedListener {
    /** [audience]: the users who can see [statusId] of [ownerId]. */
    fun onStatusPosted(ownerId: String, statusId: String, audience: Set<String>)
}

/** 24-hour statuses (status-service). A status is seen by its owner and by mutual contacts. */
class StatusService(
    private val store: FakeStore,
    private val hub: ConnectionHub,
    private val clock: Clock,
) {
    private val listeners = mutableListOf<StatusPostedListener>()

    fun addListener(listener: StatusPostedListener) {
        listeners += listener
    }

    fun feed(userId: String, sinceTimestamp: Long, urls: MediaUrls): List<StatusDto> = store.tx {
        val now = clock.now()
        statuses.values
            .filter { !it.deleted && it.expiresAt > now && it.createdAt > sinceTimestamp }
            .filter { it.userId == userId || userId in statusAudience(it.userId) }
            .sortedBy { it.createdAt }
            .map { it.toDto() }
    }.map { it.public(urls) }

    fun create(userId: String, request: NewStatusRequest, urls: MediaUrls): StatusDto {
        validate(request.content)
        var posted: Pair<String, Set<String>>? = null
        val (dto, deliveries) = store.tx {
            statuses.values.firstOrNull { it.userId == userId && it.localBatchId == request.localBatchId }?.let {
                return@tx it.toDto() to emptyList<Delivery>()
            }
            val now = clock.now()
            val status = StatusRecord(
                statusId = Ids.new("s"),
                userId = userId,
                content = MediaUrls.stored(request.content),
                createdAt = now,
                expiresAt = now + DAY_MILLIS,
                localBatchId = request.localBatchId,
            )
            addStatus(status)
            val audience = statusAudience(userId)
            posted = status.statusId to audience
            status.toDto() to (audience + userId).map { Delivery(it, StatusServerEvents.SyncTrigger) }
        }
        hub.dispatch(deliveries)
        posted?.let { (statusId, audience) -> listeners.forEach { it.onStatusPosted(userId, statusId, audience) } }
        return dto.public(urls)
    }

    /** Idempotent: only the first view is recorded and reported to the owner. */
    fun view(viewerId: String, statusId: String, ownerId: String, viewedAt: Long) {
        val deliveries = store.tx {
            val status = statuses[statusId]?.takeIf { !it.deleted } ?: notFound("Unknown status $statusId")
            if (status.userId != ownerId) badRequest("Status $statusId does not belong to $ownerId")
            if (viewerId == ownerId || viewerId in status.viewers) return@tx emptyList<Delivery>()
            if (viewerId !in statusAudience(ownerId)) forbidden("You can't see this status")
            status.viewers[viewerId] = viewedAt
            listOf(Delivery(ownerId, StatusServerEvents.StatusViewed(statusId, viewerId, viewedAt)))
        }
        hub.dispatch(deliveries)
    }

    fun viewers(userId: String, statusId: String): List<StatusViewerDto> = store.tx {
        val status = statuses[statusId] ?: notFound("Unknown status $statusId")
        if (status.userId != userId) forbidden("Only the owner sees who viewed a status")
        status.viewers.map { (viewerId, at) -> StatusViewerDto(viewerId, at) }
    }

    /** Fake-only: the owner removes a status; viewers' feeds drop it at their next sync. */
    fun delete(userId: String, statusId: String) {
        val deliveries = store.tx {
            val status = statuses[statusId] ?: notFound("Unknown status $statusId")
            if (status.userId != userId) forbidden("Only the owner can delete a status")
            status.deleted = true
            (statusAudience(userId) + userId).map { Delivery(it, StatusServerEvents.SyncTrigger) }
        }
        hub.dispatch(deliveries)
    }

    private fun validate(content: StatusContentDto) {
        when (content) {
            is StatusContentDto.TextStatusDto -> {
                if (content.text.isBlank()) badRequest("Text must not be empty")
                if (content.text.length > MAX_TEXT) badRequest("Text statuses are at most $MAX_TEXT characters")
            }
            is StatusContentDto.VideoStatusDto ->
                if (content.durationSeconds > MAX_SECONDS) badRequest("Videos are at most $MAX_SECONDS seconds")
            is StatusContentDto.AudioStatusDto ->
                if (content.durationSeconds > MAX_SECONDS) badRequest("Voice statuses are at most $MAX_SECONDS seconds")
            is StatusContentDto.ImageStatusDto -> Unit
        }
    }

    private fun StatusRecord.toDto() = StatusDto(statusId, userId, content, createdAt, expiresAt)
    private fun StatusDto.public(urls: MediaUrls) = copy(content = urls.content(content))

    companion object {
        const val MAX_TEXT = 700
        const val MAX_SECONDS = 30
    }
}

/** Who sees [ownerId]'s statuses: mutual contacts. */
fun StoreData.statusAudience(ownerId: String): Set<String> {
    val owner = users[ownerId] ?: return emptySet()
    return owner.contacts.filter { users[it]?.contacts?.contains(ownerId) == true }.toSet()
}
