package com.techullurgy.howzapp.feature.profile.data.remote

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

/** Uploads a picked image and returns its public url. */
internal interface AvatarUploader {
    suspend fun upload(fileIdentifier: String): String
}

@OptIn(ExperimentalUuidApi::class)
@Singleton(binds = [AvatarUploader::class])
internal class FileUploadAvatarUploader(
    @Provided private val fileUploadClient: FileUploadClient,
) : AvatarUploader {

    override suspend fun upload(fileIdentifier: String): String {
        val file = PlatformFileFactory.create(fileIdentifier)
        val uploadId = "avatar_" + Uuid.random().toHexString()
        val request = UploadFileRequest(
            uploadId = UploadId(uploadId),
            file = file,
            initParams = NetworkRequestParams.WithoutBody(
                method = NetworkRequestMethod.GET,
                url = ProfileApiRoutes.AVATAR_SIGNING_URL,
                queryParams = mapOf("sizeBytes" to file.getSize())
            ),
            commitParams = NetworkRequestParams.WithoutBody(
                method = NetworkRequestMethod.POST,
                url = ProfileApiRoutes.AVATAR_COMMIT,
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
                    UploadFileState.Cancelled -> error("The avatar upload was cancelled")
                    is UploadFileState.Uploading, UploadFileState.Initiated -> Unit
                }
            }
        )
        return checkNotNull(publicUrl) { "The avatar upload did not complete" }
    }
}
