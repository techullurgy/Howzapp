@file:Suppress("unused")

package com.techullurgy.howzapp.base.network.fileupload

import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.common.requests.CommitUploadRequest
import com.techullurgy.howzapp.common.responses.SigningUrlResponse
import com.techullurgy.howzapp.core.files.PlatformFile
import com.techullurgy.howzapp.core.network.fileupload.FileUploadClient
import com.techullurgy.howzapp.core.network.fileupload.UploadFileRequest
import com.techullurgy.howzapp.core.network.fileupload.UploadFileState
import com.techullurgy.howzapp.core.network.fileupload.UploadFileUpdate
import com.techullurgy.howzapp.core.network.fileupload.UserTriggeredCancellation
import com.techullurgy.howzapp.core.network.http.NetworkConfig
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.safeNetworkFlow
import com.techullurgy.howzapp.core.qualifiers.NonLocalNetwork
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.koin.core.annotation.Singleton

@Singleton
internal class KtorFileUploadClient(
    private val networkRequest: SafeNetworkRequest,
    @NonLocalNetwork private val nonLocalNetworkRequest: SafeNetworkRequest
) : FileUploadClient {

    private val semaphore = Semaphore(4)

    override suspend fun uploadFiles(
        requests: List<UploadFileRequest>,
        cancellationSignal: Flow<Unit>,
        onUpdate: suspend (UploadFileUpdate) -> Unit
    ) {
        supervisorScope {
            val cancellationJob = launch {
                cancellationSignal.collect {
                    this@supervisorScope.cancel(UserTriggeredCancellation())
                }
            }

            try {
                val uploadJobs = requests.map { request ->
                    launch {
                        semaphore.withPermit {
                            uploadFile(
                                request = request,
                                onUpdate = onUpdate
                            )
                        }
                    }
                }
                uploadJobs.joinAll()
            } finally {
                cancellationJob.cancel()
            }
        }
    }

    private suspend fun uploadFile(
        request: UploadFileRequest,
        onUpdate: suspend (UploadFileUpdate) -> Unit
    ) {
        onUpdate(
            UploadFileUpdate(
                uploadId = request.uploadId,
                state = UploadFileState.Initiated
            )
        )

        val contentLength = request.file.getSize()

        try {
            val signing = with(networkRequest) {
                safeNetworkFlow<SigningUrlResponse>(
                    params = request.initParams
                ).first()
            }.getOrElse { error ->
                onUpdate(UploadFileUpdate(request.uploadId, UploadFileState.Failed(error)))
                return
            }

            var lastReportedPercent = -PROGRESS_STEP_PERCENT
            val outgoingContentBody = request.file.toOutgoingContent(
                chunkSize = CHUNK_SIZE_BYTES,
                contentLength = contentLength
            ) { bytesSent, totalBytes ->
                if (totalBytes > 0) {
                    val percentage = ((bytesSent.toDouble() / totalBytes.toDouble()) * 100.0).toFloat()
                    if (percentage - lastReportedPercent >= PROGRESS_STEP_PERCENT || bytesSent >= totalBytes) {
                        lastReportedPercent = percentage
                        onUpdate(
                            UploadFileUpdate(
                                uploadId = request.uploadId,
                                state = UploadFileState.Uploading(percentage)
                            )
                        )
                    }
                }
            }

            val contentType = outgoingContentBody.contentType!!

            with(nonLocalNetworkRequest) {
                // S3 PUT returns an empty 200 OK body; publicUrl comes from /signing-url
                safeNetworkFlow<Unit>(
                    config = NetworkConfig(maxRetries = 0),
                    params = NetworkRequestParams.WithBody(
                        url = signing.presignedUrl,
                        method = NetworkRequestMethod.PUT,
                        headers = mapOf(
                            HttpHeaders.ContentType to contentType,
                            HttpHeaders.Expect to "100-Continue"
                        ),
                        body = outgoingContentBody
                    )
                ).first()
            }.getOrElse { error ->
                onUpdate(UploadFileUpdate(request.uploadId, UploadFileState.Failed(error)))
                return
            }

            with(networkRequest) {
                safeNetworkFlow<Unit>(
                    params = NetworkRequestParams.WithBody(
                        url = request.commitParams.url,
                        method = NetworkRequestMethod.POST,
                        queryParams = request.commitParams.queryParams,
                        headers = request.commitParams.headers,
                        body = HttpJson.encodeToString(CommitUploadRequest(signing.publicUrl))
                    )
                ).first()
            }.onSuccess {
                onUpdate(
                    UploadFileUpdate(
                        uploadId = request.uploadId,
                        state = UploadFileState.Completed(signing.publicUrl)
                    )
                )
            }.onFailure { error ->
                onUpdate(UploadFileUpdate(request.uploadId, UploadFileState.Failed(error)))
            }
        } catch (cancelled: UserTriggeredCancellation) {
            onUpdate(UploadFileUpdate(request.uploadId, UploadFileState.Cancelled))
            throw cancelled
        }
    }

    private fun PlatformFile.toOutgoingContent(
        chunkSize: Int,
        contentLength: Long,
        onProgress: suspend (bytesSent: Long, totalBytes: Long) -> Unit
    ): OutgoingContent = object : OutgoingContent.WriteChannelContent() {
        override val contentLength: Long = contentLength
        override val contentType: ContentType = ContentType.Application.OctetStream

        override suspend fun writeTo(channel: ByteWriteChannel) {
            var sentBytes = 0L
            val totalBytes = contentLength

            this@toOutgoingContent.readChunks(chunkSize) { buffer, bytesRead ->
                channel.writeFully(buffer, 0, bytesRead)
                sentBytes += bytesRead
                onProgress(sentBytes, totalBytes)
            }
        }
    }

    private companion object {
        const val CHUNK_SIZE_BYTES = 128 * 1024
        const val PROGRESS_STEP_PERCENT = 2f
    }
}
