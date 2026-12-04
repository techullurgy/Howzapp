@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.data.tasks

import com.techullurgy.howzapp.core.files.PlatformFileFactory
import com.techullurgy.howzapp.core.network.fileupload.FileUploadClient
import com.techullurgy.howzapp.core.network.fileupload.UploadFileRequest
import com.techullurgy.howzapp.core.network.fileupload.UploadFileState
import com.techullurgy.howzapp.core.network.fileupload.UploadId
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.feature.status.data.remote.StatusApiRoutes
import com.techullurgy.howzapp.feature.status.domain.api.tasks.StatusMediaUploadTask
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory(binds = [StatusMediaUploadTask::class])
internal class DefaultStatusMediaUploadTask(
    @Provided private val fileUploadClient: FileUploadClient,
) : StatusMediaUploadTask {

    override suspend fun invoke(
        uploadId: String,
        identifier: String,
        onProgress: suspend (Float) -> Unit,
    ): String {
        val platformFile = PlatformFileFactory.create(identifier)

        val request = UploadFileRequest(
            uploadId = UploadId(uploadId),
            file = platformFile,
            // The size goes in the query: a GET has no body for a Content-Length to describe.
            initParams = NetworkRequestParams.WithoutBody(
                method = NetworkRequestMethod.GET,
                url = StatusApiRoutes.MEDIA_SIGNING_URL,
                queryParams = mapOf("sizeBytes" to platformFile.getSize())
            ),
            // FileUploadClient POSTs the public url to this endpoint.
            commitParams = NetworkRequestParams.WithoutBody(
                method = NetworkRequestMethod.POST,
                url = StatusApiRoutes.MEDIA_COMMIT,
            )
        )

        var publicUrl: String? = null
        fileUploadClient.uploadFiles(
            requests = listOf(request),
            // A status upload is cancelled only by discarding it, which is not possible while it posts.
            cancellationSignal = emptyFlow(),
            onUpdate = { update ->
                when (val state = update.state) {
                    // The client reports percent (0..100); the domain uses a fraction.
                    is UploadFileState.Uploading -> onProgress((state.progress / 100f).coerceIn(0f, 1f))
                    is UploadFileState.Completed -> publicUrl = state.publicUrl
                    is UploadFileState.Failed -> throw state.error
                    UploadFileState.Cancelled -> error("The upload of status media $uploadId was cancelled")
                    UploadFileState.Initiated -> Unit
                }
            }
        )

        return checkNotNull(publicUrl) { "The upload of status media $uploadId did not complete" }
    }
}
