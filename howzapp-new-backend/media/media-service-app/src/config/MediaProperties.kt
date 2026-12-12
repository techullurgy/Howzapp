package com.techullurgy.howzapp.server.media.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI
import java.time.Duration

/**
 * `howzapp.media.*`.
 *
 * @property bucket the bucket uploads go to (not listable; objects readable through [publicBaseUrl]).
 * @property region its region.
 * @property publicBaseUrl where files are downloaded from (a CDN in front of the bucket, or the bucket's own url);
 *   public urls are this plus the object key.
 * @property endpoint an S3-compatible endpoint instead of AWS (MinIO); also used for the presigned urls, so it must be
 *   reachable by the devices.
 * @property pathStyle path-style urls (`endpoint/bucket/key`), which MinIO needs.
 * @property accessKeyId with [secretAccessKey], static credentials; otherwise the AWS default chain (env, profile, role).
 * @property maxUploadBytes largest file.
 * @property urlValidFor how long a presigned url works.
 * @property commitGrace how long after that an uploaded file may still be committed before clean-up.
 * @property maxOpenPerUser unfinished uploads per user.
 * @property cleanupInterval how often to remove uploads that were never committed.
 */
@ConfigurationProperties(prefix = "howzapp.media")
data class MediaProperties(
    val bucket: String,
    val region: String,
    val publicBaseUrl: String,
    val endpoint: String? = null,
    val pathStyle: Boolean = false,
    val accessKeyId: String? = null,
    val secretAccessKey: String? = null,
    val maxUploadBytes: Long = 200L * 1024 * 1024,
    val urlValidFor: Duration = Duration.ofMinutes(15),
    val commitGrace: Duration = Duration.ofHours(1),
    val maxOpenPerUser: Int = 100,
    val cleanupInterval: Duration = Duration.ofMinutes(5),
) {
    init {
        require(bucket.isNotBlank() && region.isNotBlank()) { "howzapp.media.bucket and region are required" }
        require(publicBaseUrl.startsWith("https://") || publicBaseUrl.startsWith("http://")) {
            "howzapp.media.public-base-url must be an http(s) url"
        }
        require((staticAccessKeyId == null) == (staticSecretAccessKey == null)) {
            "howzapp.media.access-key-id and secret-access-key go together"
        }
    }

    // Unset environment variables arrive as empty strings: they mean "not set".

    val endpointUri: URI? get() = endpoint?.takeIf { it.isNotBlank() }?.let(URI::create)
    val staticAccessKeyId: String? get() = accessKeyId?.takeIf { it.isNotBlank() }
    val staticSecretAccessKey: String? get() = secretAccessKey?.takeIf { it.isNotBlank() }
}
