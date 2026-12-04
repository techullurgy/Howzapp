package com.techullurgy.howzapp.server.media.controller.rest

import com.techullurgy.howzapp.common.requests.CommitUploadRequest
import com.techullurgy.howzapp.common.responses.SigningUrlResponse
import com.techullurgy.howzapp.server.media.domain.usecase.UploadService
import com.techullurgy.howzapp.server.platform.domain.Actor
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * The client's upload flow (`KtorFileUploadClient`, for chat media, status media and profile photos): a presigned url
 * per file, the client's `PUT` straight to storage, then a commit. The paths have no prefix, as the client calls them.
 */
@RestController
class UploadController(private val uploads: UploadService) {

    /** One presigned upload of exactly [sizeBytes]. */
    @GetMapping("/signing-url")
    suspend fun signingUrl(actor: Actor, @RequestParam(required = false) sizeBytes: Long?): SigningUrlResponse =
        uploads.start(actor, sizeBytes).let { SigningUrlResponse(presignedUrl = it.uploadUrl, publicUrl = it.publicUrl) }

    /** Confirms the upload behind `publicUrl`; 200 without a body (idempotent). */
    @PostMapping("/commit")
    suspend fun commit(actor: Actor, @RequestBody request: CommitUploadRequest) {
        uploads.commit(actor, request.publicUrl)
    }
}
