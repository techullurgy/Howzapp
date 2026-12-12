package com.techullurgy.howzapp.common.responses

import kotlinx.serialization.Serializable

/**
 * `GET /signing-url?sizeBytes=`: where to upload one file. The client sends the bytes with `PUT` [presignedUrl]
 * (exactly `sizeBytes` long, `Content-Type: application/octet-stream`, no bearer token) and then commits [publicUrl]
 * (`POST /commit`, `CommitUploadRequest`). [publicUrl] is where the file is downloaded from afterwards.
 */
@Serializable
data class SigningUrlResponse(
    val presignedUrl: String,
    val publicUrl: String,
)
