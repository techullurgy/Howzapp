package com.techullurgy.howzapp.server.media.data.s3

import io.netty.handler.codec.http.HttpResponseStatus
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import reactor.netty.DisposableServer
import reactor.netty.http.server.HttpServer
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3AsyncClient
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import java.net.URI
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The S3 adapter against a small stand-in S3 endpoint (path-style `HEAD` / `DELETE` on `/<bucket>/<key>`), so no S3,
 * MinIO or Docker is needed. Presigning is offline (only the signature is computed).
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class S3ObjectStorageTest {
    private val objects = ConcurrentHashMap(mapOf("media/uploads/abc" to 42L))
    private val deleted = ConcurrentHashMap.newKeySet<String>()

    private val server: DisposableServer = HttpServer.create().port(0).route { routes ->
        routes.head("/{bucket}/**") { request, response ->
            val size = objects[request.path()]
            if (size == null) {
                response.status(HttpResponseStatus.NOT_FOUND).send()
            } else {
                response.header("Content-Length", size.toString()).header("Content-Type", "application/octet-stream").send()
            }
        }
        routes.delete("/{bucket}/**") { request, response ->
            deleted += request.path()
            objects.remove(request.path())
            response.status(HttpResponseStatus.NO_CONTENT).send()
        }
    }.bindNow()

    private val credentials = StaticCredentialsProvider.create(AwsBasicCredentials.create("test-key", "test-secret"))
    private val endpoint = URI("http://localhost:${server.port()}")
    private val pathStyle = S3Configuration.builder().pathStyleAccessEnabled(true).build()

    private val s3 = S3AsyncClient.builder().region(Region.EU_CENTRAL_1).credentialsProvider(credentials)
        .endpointOverride(endpoint).forcePathStyle(true).build()
    private val presigner = S3Presigner.builder().region(Region.EU_CENTRAL_1).credentialsProvider(credentials)
        .endpointOverride(endpoint).serviceConfiguration(pathStyle).build()
    private val storage = S3ObjectStorage(s3, presigner, "media", "https://cdn.howzapp.test/")

    @AfterAll
    fun close() {
        s3.close()
        presigner.close()
        server.disposeNow()
    }

    @Test
    fun `uploads are presigned for one key, the exact size and the client's content type`() {
        val url = URI(storage.presignUpload("uploads/abc", 1234, Duration.ofMinutes(15)))
        val query = url.rawQuery.split('&').associate { it.substringBefore('=') to it.substringAfter('=') }

        assertEquals("/media/uploads/abc", url.path)
        assertEquals("900", query["X-Amz-Expires"])
        assertEquals(listOf("content-length", "content-type", "host"), query["X-Amz-SignedHeaders"]?.split("%3B")?.sorted())
        assertTrue(query.containsKey("X-Amz-Signature"))
    }

    @Test
    fun `public urls map back to keys, and nothing else does`() {
        assertEquals("https://cdn.howzapp.test/uploads/abc", storage.publicUrl("uploads/abc"))
        assertEquals("uploads/abc", storage.keyOf("https://cdn.howzapp.test/uploads/abc"))
        assertNull(storage.keyOf("https://evil.test/uploads/abc"))
        assertNull(storage.keyOf("https://cdn.howzapp.test.evil.test/uploads/abc"))
        assertNull(storage.keyOf("https://cdn.howzapp.test/uploads/abc?x=1"))
        assertNull(storage.keyOf("https://cdn.howzapp.test/uploads/%2e%2e/abc"))
        assertNull(storage.keyOf("https://cdn.howzapp.test/../abc"))
    }

    @Test
    fun `sizes of stored objects, missing ones are null, deletes reach the bucket`() = runTest {
        assertEquals(42L, storage.sizeOf("uploads/abc"))
        assertNull(storage.sizeOf("uploads/missing"))

        storage.delete("uploads/abc")

        assertEquals(setOf("media/uploads/abc"), deleted, "path-style: bucket, then key")
        assertNull(storage.sizeOf("uploads/abc"))
    }
}
