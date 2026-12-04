package com.techullurgy.howzapp.common.requests

import kotlinx.serialization.Serializable

/**
 * `POST /commit` (after the upload to the presigned url of `GET /signing-url?sizeBytes=`): confirms that [publicUrl]
 * was uploaded. 200 without a body; the url may then be used in messages, statuses and the profile photo.
 */
@Serializable
data class CommitUploadRequest(
    val publicUrl: String,
)
