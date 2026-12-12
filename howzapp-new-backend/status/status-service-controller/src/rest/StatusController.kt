package com.techullurgy.howzapp.server.status.controller.rest

import com.techullurgy.howzapp.common.requests.NewStatusRequest
import com.techullurgy.howzapp.common.requests.StatusFeedRequest
import com.techullurgy.howzapp.common.requests.StatusViewRequest
import com.techullurgy.howzapp.common.requests.StatusViewersRequest
import com.techullurgy.howzapp.common.responses.NewStatusResponse
import com.techullurgy.howzapp.common.responses.StatusFeedResponse
import com.techullurgy.howzapp.common.responses.StatusViewersResponse
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.status.domain.usecase.StatusService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/** The client's `StatusApiRoutes`. Timestamps are epoch milliseconds. */
@RestController
@RequestMapping("/api/v1/status")
class StatusController(private val statuses: StatusService) {

    @PostMapping("/feed")
    suspend fun feed(actor: Actor, @RequestBody request: StatusFeedRequest): StatusFeedResponse =
        StatusFeedResponse(statuses.feed(actor, Instant.ofEpochMilli(request.sinceTimestamp.coerceAtLeast(0))).map { it.toDto() })

    @PostMapping
    suspend fun create(actor: Actor, @RequestBody request: NewStatusRequest): NewStatusResponse =
        NewStatusResponse(statuses.create(actor, request.localBatchId, request.content.toDomain()).toDto())

    /** 200 without a body. */
    @PostMapping("/views")
    suspend fun view(actor: Actor, @RequestBody request: StatusViewRequest) {
        statuses.view(actor, parseStatusId(request.statusId), UserId.parse(request.ownerId), Instant.ofEpochMilli(request.viewedAt))
    }

    @PostMapping("/viewers")
    suspend fun viewers(actor: Actor, @RequestBody request: StatusViewersRequest): StatusViewersResponse {
        val id = parseStatusId(request.statusId)
        return StatusViewersResponse(id.value, statuses.viewers(actor, id).map { it.toDto() })
    }

    @DeleteMapping("/{statusId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    suspend fun delete(actor: Actor, @PathVariable statusId: String) {
        statuses.delete(actor, parseStatusId(statusId))
    }
}
