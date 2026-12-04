package com.techullurgy.howzapp.base.network.fileupload

import com.techullurgy.howzapp.common.responses.SigningUrlResponse
import com.techullurgy.howzapp.core.files.PlatformFile
import com.techullurgy.howzapp.core.network.fileupload.UploadFileRequest
import com.techullurgy.howzapp.core.network.fileupload.UploadFileState
import com.techullurgy.howzapp.core.network.fileupload.UploadFileUpdate
import com.techullurgy.howzapp.core.network.fileupload.UploadId
import com.techullurgy.howzapp.core.network.http.NetworkConfig
import com.techullurgy.howzapp.core.network.http.NetworkClient
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.discard
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class KtorFileUploadClientTest {

    private fun fakeFile(
        chunkCount: Int = 100,
        chunkSize: Int = 1024
    ): PlatformFile = mock<PlatformFile> {
        every { identifier } returns "file_1"
        everySuspend { getSize() } returns (chunkCount * chunkSize).toLong()
        everySuspend { readChunks(any(), any()) } calls { scope ->
            @Suppress("UNCHECKED_CAST")
            val onChunk = scope.args[1] as suspend (ByteArray, Int) -> Unit
            val buf = ByteArray(chunkSize)
            repeat(chunkCount) {
                onChunk(buf, chunkSize)
            }
        }
    }

    private fun uploadRequest(file: PlatformFile) = UploadFileRequest(
        uploadId = UploadId("up_1"),
        file = file,
        initParams = NetworkRequestParams.WithoutBody(
            url = "/signing-url",
            method = NetworkRequestMethod.GET
        ),
        commitParams = NetworkRequestParams.WithoutBody(
            url = "/commit",
            method = NetworkRequestMethod.POST
        )
    )

    @Test
    fun `when upload succeeds then requests signing url streams chunks with throttled progress and commits publicUrl`() = runTest {
        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams
                when (params.url) {
                    "/signing-url" -> SigningUrlResponse(
                        presignedUrl = "https://s3.example.com/presigned",
                        publicUrl = "https://cdn.example.com/file_1.jpg"
                    )
                    "/commit" -> Unit
                    else -> error("Unexpected url: ${params.url}")
                }
            }
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams.WithBody<*>
                val body = params.body as OutgoingContent.WriteChannelContent
                val channel = ByteChannel(autoFlush = true)
                val drainJob = launch {
                    channel.discard()
                }
                body.writeTo(channel)
                channel.close()
                drainJob.join()
                Unit
            }
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = listOf(uploadRequest(fakeFile(chunkCount = 100))),
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        assertTrue(updates.first().state is UploadFileState.Initiated)
        val uploadingUpdates = updates.filter { it.state is UploadFileState.Uploading }
        // 100 chunks of 1% each, throttled by 2% -> ~50 updates instead of 100
        assertTrue(uploadingUpdates.size in 45..55)
        val completed = updates.last().state
        assertEquals(UploadFileState.Completed("https://cdn.example.com/file_1.jpg"), completed)
    }

    @Test
    fun `when signing url fails then emits Failed without uploading to s3`() = runTest {
        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls {
                throw RuntimeException("Signing failed")
            }
        }
        val nonLocalClient = mock<NetworkClient>()

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = listOf(uploadRequest(fakeFile(chunkCount = 1))),
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        verifySuspend(VerifyMode.not) { nonLocalClient.execute<Any>(any(), any()) }
        assertTrue(updates.last().state is UploadFileState.Failed)
    }

    @Test
    fun `when s3 put fails then emits Failed without calling commit`() = runTest {
        val calledUrls = mutableListOf<String>()
        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams
                calledUrls.add(params.url)
                SigningUrlResponse(
                    presignedUrl = "https://s3.example.com/presigned",
                    publicUrl = "https://cdn.example.com/file_1.jpg"
                )
            }
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls {
                throw RuntimeException("S3 PUT error")
            }
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = listOf(uploadRequest(fakeFile(chunkCount = 1))),
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        assertEquals(listOf("/signing-url"), calledUrls)
        assertTrue(updates.last().state is UploadFileState.Failed)
    }

    @Test
    fun `when cancellationSignal emits then cancels upload and emits Cancelled`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } returns SigningUrlResponse(
                presignedUrl = "https://s3.example.com/presigned",
                publicUrl = "https://cdn.example.com/file_1.jpg"
            )
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls {
                gate.await()
                Unit
            }
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val cancelFlow = MutableSharedFlow<Unit>()
        val updates = mutableListOf<UploadFileUpdate>()
        val job = launch {
            client.uploadFiles(
                requests = listOf(uploadRequest(fakeFile(chunkCount = 1))),
                cancellationSignal = cancelFlow,
                onUpdate = { updates.add(it) }
            )
        }

        runCurrent()
        cancelFlow.emit(Unit)
        runCurrent()
        job.join()

        assertTrue(updates.any { it.state is UploadFileState.Cancelled })
    }

    @Test
    fun `when uploading 6 files in same batch then caps concurrency at 4 and completes each with its publicUrl`() = runTest {
        var currentActive = 0
        var maxActive = 0

        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams
                when {
                    params.url == "/signing-url" -> {
                        val idx = params.queryParams["idx"] ?: "0"
                        SigningUrlResponse(
                            presignedUrl = "https://s3.example.com/presigned/$idx",
                            publicUrl = "https://cdn.example.com/img_$idx.jpg"
                        )
                    }
                    params.url == "/commit" -> Unit
                    else -> error("Unexpected url: ${params.url}")
                }
            }
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls {
                currentActive++
                if (currentActive > maxActive) maxActive = currentActive
                kotlinx.coroutines.yield()
                currentActive--
                Unit
            }
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val requests = (1..6).map { i ->
            UploadFileRequest(
                uploadId = UploadId("up_$i"),
                file = fakeFile(chunkCount = 1),
                initParams = NetworkRequestParams.WithoutBody(
                    url = "/signing-url",
                    method = NetworkRequestMethod.GET,
                    queryParams = mapOf("idx" to "$i")
                ),
                commitParams = NetworkRequestParams.WithoutBody(
                    url = "/commit",
                    method = NetworkRequestMethod.POST
                )
            )
        }

        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = requests,
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        assertTrue(maxActive in 1..4)
        val completed = updates.filter { it.state is UploadFileState.Completed }
            .associate { it.uploadId.id to (it.state as UploadFileState.Completed).publicUrl }
        assertEquals(6, completed.size)
        (1..6).forEach { i ->
            assertEquals("https://cdn.example.com/img_$i.jpg", completed["up_$i"])
        }
    }

    @Test
    fun `when commit fails then emits Failed after s3 put`() = runTest {
        val calledUrls = mutableListOf<String>()
        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams
                calledUrls.add(params.url)
                when (params.url) {
                    "/signing-url" -> SigningUrlResponse(
                        presignedUrl = "https://s3.example.com/presigned",
                        publicUrl = "https://cdn.example.com/file_1.jpg"
                    )
                    "/commit" -> throw RuntimeException("Commit failed")
                    else -> error("Unexpected url: ${params.url}")
                }
            }
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } returns Unit
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = listOf(uploadRequest(fakeFile(chunkCount = 1))),
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        assertEquals(listOf("/signing-url", "/commit"), calledUrls)
        assertTrue(updates.last().state is UploadFileState.Failed)
        assertTrue(updates.none { it.state is UploadFileState.Completed })
    }

    @Test
    fun `when uploading file then sends PUT with expected headers and commit body`() = runTest {
        var capturedPutParams: NetworkRequestParams.WithBody<*>? = null
        var capturedCommitParams: NetworkRequestParams.WithBody<*>? = null

        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams
                when (params.url) {
                    "/signing-url" -> SigningUrlResponse(
                        presignedUrl = "https://s3.example.com/presigned",
                        publicUrl = "https://cdn.example.com/file_1.jpg"
                    )
                    "/commit" -> {
                        capturedCommitParams = params as NetworkRequestParams.WithBody<*>
                        Unit
                    }
                    else -> error("Unexpected url: ${params.url}")
                }
            }
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                capturedPutParams = scope.args[0] as NetworkRequestParams.WithBody<*>
                Unit
            }
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        client.uploadFiles(
            requests = listOf(uploadRequest(fakeFile(chunkCount = 1))),
            cancellationSignal = emptyFlow(),
            onUpdate = {}
        )

        assertEquals(NetworkRequestMethod.PUT, capturedPutParams?.method)
        assertEquals("https://s3.example.com/presigned", capturedPutParams?.url)
        assertEquals(ContentType.Application.OctetStream, capturedPutParams?.headers?.get(HttpHeaders.ContentType))
        assertEquals("100-Continue", capturedPutParams?.headers?.get(HttpHeaders.Expect))

        assertEquals(NetworkRequestMethod.POST, capturedCommitParams?.method)
        assertEquals("""{"publicUrl":"https://cdn.example.com/file_1.jpg"}""", capturedCommitParams?.body)
    }

    @Test
    fun `when s3 put throws retryable IOException then does not retry PUT`() = runTest {
        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } returns SigningUrlResponse(
                presignedUrl = "https://s3.example.com/presigned",
                publicUrl = "https://cdn.example.com/file_1.jpg"
            )
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls {
                throw IOException("Transient network error")
            }
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = listOf(uploadRequest(fakeFile(chunkCount = 1))),
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        verifySuspend(VerifyMode.exactly(1)) { nonLocalClient.execute<Any>(any(), any()) }
        assertTrue(updates.last().state is UploadFileState.Failed)
    }

    @Test
    fun `when one file in batch fails then other files still complete`() = runTest {
        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams
                when (params.url) {
                    "/signing-url" -> {
                        val idx = params.queryParams["idx"]
                        if (idx == "2") throw RuntimeException("Signing failed for 2")
                        SigningUrlResponse(
                            presignedUrl = "https://s3.example.com/presigned/$idx",
                            publicUrl = "https://cdn.example.com/img_$idx.jpg"
                        )
                    }
                    "/commit" -> Unit
                    else -> error("Unexpected url: ${params.url}")
                }
            }
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } returns Unit
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val requests = (1..3).map { i ->
            UploadFileRequest(
                uploadId = UploadId("up_$i"),
                file = fakeFile(chunkCount = 1),
                initParams = NetworkRequestParams.WithoutBody(
                    url = "/signing-url",
                    method = NetworkRequestMethod.GET,
                    queryParams = mapOf("idx" to "$i")
                ),
                commitParams = NetworkRequestParams.WithoutBody(
                    url = "/commit",
                    method = NetworkRequestMethod.POST
                )
            )
        }

        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = requests,
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        assertEquals(
            UploadFileState.Completed("https://cdn.example.com/img_1.jpg"),
            updates.last { it.uploadId.id == "up_1" }.state
        )
        assertTrue(updates.last { it.uploadId.id == "up_2" }.state is UploadFileState.Failed)
        assertEquals(
            UploadFileState.Completed("https://cdn.example.com/img_3.jpg"),
            updates.last { it.uploadId.id == "up_3" }.state
        )
    }

    @Test
    fun `when file size is zero then skips uploading progress and still completes`() = runTest {
        val localClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams
                when (params.url) {
                    "/signing-url" -> SigningUrlResponse(
                        presignedUrl = "https://s3.example.com/presigned",
                        publicUrl = "https://cdn.example.com/empty.jpg"
                    )
                    "/commit" -> Unit
                    else -> error("Unexpected url: ${params.url}")
                }
            }
        }
        val nonLocalClient = mock<NetworkClient> {
            everySuspend { execute<Any>(any(), any()) } calls { scope ->
                val params = scope.args[0] as NetworkRequestParams.WithBody<*>
                val body = params.body as OutgoingContent.WriteChannelContent
                val channel = ByteChannel(autoFlush = true)
                val drainJob = launch { channel.discard() }
                body.writeTo(channel)
                channel.close()
                drainJob.join()
                Unit
            }
        }

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val emptyFile = fakeFile(chunkCount = 0, chunkSize = 0)
        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = listOf(uploadRequest(emptyFile)),
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        assertTrue(updates.none { it.state is UploadFileState.Uploading })
        assertEquals(UploadFileState.Completed("https://cdn.example.com/empty.jpg"), updates.last().state)
    }

    @Test
    fun `when requests list is empty then completes without updates or network calls`() = runTest {
        val localClient = mock<NetworkClient>()
        val nonLocalClient = mock<NetworkClient>()

        val client = KtorFileUploadClient(
            networkRequest = SafeNetworkRequest(localClient),
            nonLocalNetworkRequest = SafeNetworkRequest(nonLocalClient)
        )

        val updates = mutableListOf<UploadFileUpdate>()
        client.uploadFiles(
            requests = emptyList(),
            cancellationSignal = emptyFlow(),
            onUpdate = { updates.add(it) }
        )

        assertTrue(updates.isEmpty())
        verifySuspend(VerifyMode.not) { localClient.execute<Any>(any(), any()) }
        verifySuspend(VerifyMode.not) { nonLocalClient.execute<Any>(any(), any()) }
    }
}
