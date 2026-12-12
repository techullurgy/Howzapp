package com.techullurgy.howzapp.feature.chats.data.remote

import com.techullurgy.howzapp.core.files.PlatformFileFactory
import com.techullurgy.howzapp.core.network.fileupload.FileUploadClient
import com.techullurgy.howzapp.core.network.fileupload.UploadFileRequest
import com.techullurgy.howzapp.core.network.fileupload.UploadFileState
import com.techullurgy.howzapp.core.network.fileupload.UploadId
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Uploads a picked group photo (presigned upload + commit, as chat media) and returns its public url. */
internal interface GroupIconUploader {
    suspend fun upload(fileIdentifier: String): String
}

@OptIn(ExperimentalUuidApi::class)
@Singleton(binds = [GroupIconUploader::class])
internal class FileUploadGroupIconUploader(
    @Provided private val fileUploadClient: FileUploadClient,
) : GroupIconUploader {

    override suspend fun upload(fileIdentifier: String): String {
        val file = PlatformFileFactory.create(fileIdentifier)
        val request = UploadFileRequest(
            uploadId = UploadId("group_icon_" + Uuid.random().toHexString()),
            file = file,
            initParams = NetworkRequestParams.WithoutBody(
                method = NetworkRequestMethod.GET,
                url = ConversationApiRoutes.MEDIA_SIGNING_URL,
                queryParams = mapOf("sizeBytes" to file.getSize())
            ),
            commitParams = NetworkRequestParams.WithoutBody(
                method = NetworkRequestMethod.POST,
                url = ConversationApiRoutes.MEDIA_COMMIT,
            )
        )
        var publicUrl: String? = null
        fileUploadClient.uploadFiles(
            requests = listOf(request),
            cancellationSignal = emptyFlow(),
            onUpdate = { update ->
                when (val state = update.state) {
                    is UploadFileState.Completed -> publicUrl = state.publicUrl
                    is UploadFileState.Failed -> throw state.error
                    UploadFileState.Cancelled -> error("The group photo upload was cancelled")
                    is UploadFileState.Uploading, UploadFileState.Initiated -> Unit
                }
            }
        )
        return checkNotNull(publicUrl) { "The group photo upload did not complete" }
    }
}
