package com.techullurgy.howzapp.server.status.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.status.domain.InvalidStatus
import com.techullurgy.howzapp.server.status.domain.OwnerOnly
import com.techullurgy.howzapp.server.status.domain.StatusNotFound
import com.techullurgy.howzapp.server.status.domain.model.Media
import com.techullurgy.howzapp.server.status.domain.model.Status
import com.techullurgy.howzapp.server.status.domain.model.StatusContent
import com.techullurgy.howzapp.server.status.domain.model.StatusEvent
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusNotification
import com.techullurgy.howzapp.server.status.domain.model.StatusView
import com.techullurgy.howzapp.server.status.domain.port.ContactGraph
import com.techullurgy.howzapp.server.status.domain.port.StatusNotifier
import com.techullurgy.howzapp.server.status.domain.port.StatusRepository
import com.techullurgy.howzapp.server.status.domain.port.ViewRepository
import org.springframework.stereotype.Service
import java.time.Instant

/**
 * Statuses: a user's statuses are seen by their **mutual** contacts (each has the other in their contact list) and by
 * themselves, for 24 hours.
 */
@Service
class StatusService(
    private val statuses: StatusRepository,
    private val views: ViewRepository,
    private val contacts: ContactGraph,
    private val notifier: StatusNotifier,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    /** Active statuses of the actor and their mutual contacts created after [since], oldest first. */
    suspend fun feed(actor: Actor, since: Instant): List<Status> {
        val owners = contacts.mutualContactsOf(actor.userId) + actor.userId
        return statuses.feed(owners, since, clock.now(), MAX_FEED)
    }

    /** Posts a status (a retry with the same `localBatchId` returns the first one) and tells everyone who sees it. */
    suspend fun create(actor: Actor, localBatchId: String, content: StatusContent): Status {
        validateBatchId(localBatchId)
        validate(content)
        statuses.findByBatch(actor.userId, localBatchId)?.let { return it }
        val now = clock.now()
        val status = Status(
            id = StatusId(ids.newId()),
            owner = actor.userId,
            content = content,
            createdAt = now,
            expiresAt = now + Status.LIFETIME,
            localBatchId = localBatchId,
        )
        if (!statuses.insert(status)) {
            // A concurrent retry stored it first.
            return checkNotNull(statuses.findByBatch(actor.userId, localBatchId)) { "Status of a duplicate batch vanished" }
        }
        notifyAudience(actor.userId)
        return status
    }

    /**
     * The actor watched [id] (owned by [ownerId]) at [viewedAt] (device time, kept within the status's lifetime and
     * now). Only the first view counts and is pushed to the owner; the owner's own views aren't recorded. Views
     * arriving after expiry (an offline device) still count while the status is kept.
     */
    suspend fun view(actor: Actor, id: StatusId, ownerId: UserId, viewedAt: Instant) {
        val status = statuses.findById(id)?.takeIf { it.owner == ownerId } ?: throw StatusNotFound()
        if (actor.userId == status.owner) return
        if (!contacts.areMutual(actor.userId, status.owner)) throw StatusNotFound()
        val at = viewedAt.coerceIn(status.createdAt, minOf(clock.now(), status.expiresAt))
        if (views.addIfAbsent(StatusView(id, actor.userId, at))) {
            notifier.notify(listOf(StatusNotification(status.owner, StatusEvent.Viewed(id, actor.userId, at))))
        }
    }

    /** Who watched the actor's status [id], earliest first. */
    suspend fun viewers(actor: Actor, id: StatusId): List<StatusView> {
        val status = statuses.findById(id) ?: throw StatusNotFound()
        if (status.owner != actor.userId) throw OwnerOnly()
        return views.viewersOf(id)
    }

    /** The owner removes a status before it expires; viewers' devices drop it at their next feed sync. */
    suspend fun delete(actor: Actor, id: StatusId) {
        val status = statuses.findById(id) ?: throw StatusNotFound()
        if (status.owner != actor.userId) throw OwnerOnly()
        statuses.delete(id)
        notifyAudience(actor.userId)
    }

    private suspend fun notifyAudience(owner: UserId) {
        val recipients = contacts.mutualContactsOf(owner) + owner
        notifier.notify(recipients.map { StatusNotification(it, StatusEvent.SyncTrigger) })
    }

    private fun validateBatchId(localBatchId: String) {
        if (localBatchId.isBlank() || localBatchId.length > Status.MAX_BATCH_ID) {
            throw InvalidStatus("localBatchId must be 1..${Status.MAX_BATCH_ID} characters")
        }
    }

    private fun validate(content: StatusContent) {
        when (content) {
            is StatusContent.Text -> {
                if (content.text.isBlank()) throw InvalidStatus("Text must not be empty")
                if (content.text.length > Status.MAX_TEXT) throw InvalidStatus("Text is at most ${Status.MAX_TEXT} characters")
            }
            is StatusContent.Image -> {
                validate(content.media)
                validateCaption(content.caption)
            }
            is StatusContent.Video -> {
                validate(content.media)
                validateDuration(content.durationSeconds)
                validateCaption(content.caption)
            }
            is StatusContent.Audio -> {
                validate(content.media)
                validateDuration(content.durationSeconds)
            }
        }
    }

    private fun validate(media: Media) {
        if (!media.url.isHttpUrl() || media.thumbnailUrl?.isHttpUrl() == false) throw InvalidStatus("Media urls must be http(s) urls")
        if (media.id.isBlank() || media.id.length > Status.MAX_MEDIA_FIELD || media.mimeType.length > Status.MAX_MEDIA_FIELD) {
            throw InvalidStatus("Malformed media")
        }
        if (media.sizeBytes < 0 || (media.width ?: 0) < 0 || (media.height ?: 0) < 0) throw InvalidStatus("Malformed media")
    }

    private fun validateDuration(seconds: Int) {
        // 0 is allowed: some pickers don't report a duration.
        if (seconds !in 0..Status.MAX_SECONDS) throw InvalidStatus("Videos and voice statuses are at most ${Status.MAX_SECONDS} seconds")
    }

    private fun validateCaption(caption: String?) {
        if (caption != null && caption.length > Status.MAX_CAPTION) throw InvalidStatus("Captions are at most ${Status.MAX_CAPTION} characters")
    }

    private fun String.isHttpUrl() = length <= Status.MAX_URL && (startsWith("https://") || startsWith("http://"))

    private companion object {
        /** The feed isn't paged; a user sees at most this many statuses at once. */
        const val MAX_FEED = 2_000
    }
}
