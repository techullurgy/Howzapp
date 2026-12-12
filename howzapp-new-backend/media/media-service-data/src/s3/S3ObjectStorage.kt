package com.techullurgy.howzapp.server.media.data.s3

import com.techullurgy.howzapp.server.media.domain.port.ObjectStorage
import kotlinx.coroutines.future.await
import software.amazon.awssdk.services.s3.S3AsyncClient
import software.amazon.awssdk.services.s3.model.NoSuchKeyException
import software.amazon.awssdk.services.s3.model.S3Exception
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import java.net.URI
import java.time.Duration
import java.util.concurrent.CompletionException

/**
 * [ObjectStorage] on S3 (or a compatible store). Uploads are presigned `PUT`s with the content length signed, so S3
 * itself refuses any other size. Files are downloaded from [publicBaseUrl] (a CDN or the bucket's public endpoint)
 * followed by the key; keys are unguessable, the bucket must not be listable.
 */
class S3ObjectStorage(
    private val s3: S3AsyncClient,
    private val presigner: S3Presigner,
    private val bucket: String,
    publicBaseUrl: String,
) : ObjectStorage {
    private val publicBase = publicBaseUrl.trimEnd('/')

    override fun presignUpload(key: String, sizeBytes: Long, validFor: Duration): String =
        presigner.presignPutObject { presign ->
            presign.signatureDuration(validFor).putObjectRequest { put ->
                put.bucket(bucket).key(key).contentLength(sizeBytes).contentType(CONTENT_TYPE)
            }
        }.url().toString()

    override fun publicUrl(key: String): String = "$publicBase/$key"

    override fun keyOf(publicUrl: String): String? {
        val key = publicUrl.removePrefix("$publicBase/").takeIf { publicUrl.startsWith("$publicBase/") } ?: return null
        // Only plain keys: no query, fragment, encoding tricks or path segments that could point elsewhere.
        return key.takeIf { KEY.matches(it) && runCatching { URI(publicUrl) }.isSuccess }
    }

    override suspend fun sizeOf(key: String): Long? = try {
        s3.headObject { it.bucket(bucket).key(key) }.await().contentLength()
    } catch (e: CompletionException) {
        if (e.cause.isMissing()) null else throw e.cause ?: e
    } catch (e: S3Exception) {
        if (e.isMissing()) null else throw e
    }

    override suspend fun delete(key: String) {
        s3.deleteObject { it.bucket(bucket).key(key) }.await()
    }

    private fun Throwable?.isMissing() = this is NoSuchKeyException || (this is S3Exception && statusCode() == NOT_FOUND)

    private companion object {
        /** What the client sends (`KtorFileUploadClient`); it is part of the signature. */
        const val CONTENT_TYPE = "application/octet-stream"
        const val NOT_FOUND = 404
        val KEY = Regex("[A-Za-z0-9/_-]+")
    }
}
