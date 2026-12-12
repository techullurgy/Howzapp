package com.techullurgy.howzapp.server.media.domain.port

import java.time.Duration

/** The bucket the clients upload to and download from (S3 or compatible). */
interface ObjectStorage {
    /** A url that lets anyone holding it `PUT` exactly [sizeBytes] bytes at [key] for [validFor]. */
    fun presignUpload(key: String, sizeBytes: Long, validFor: Duration): String

    /** Where [key] is downloaded from. */
    fun publicUrl(key: String): String

    /** The key a [publicUrl] of this storage points at; null for any other url. */
    fun keyOf(publicUrl: String): String?

    /** The stored object's size, null when nothing is stored at [key]. */
    suspend fun sizeOf(key: String): Long?

    /** Deletes [key]; nothing happens when it isn't there. */
    suspend fun delete(key: String)
}
