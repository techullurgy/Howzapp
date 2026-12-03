package com.techullurgy.howzapp.feature.status.domain.api.tasks

/** Uploads one local file and reports its progress (0..1). */
interface StatusMediaUploadTask {
    /** @return the file's public url; throws when the upload fails or is cancelled. */
    suspend operator fun invoke(
        uploadId: String,
        identifier: String,
        onProgress: suspend (Float) -> Unit,
    ): String
}
