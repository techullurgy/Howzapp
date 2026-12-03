package com.techullurgy.howzapp.fakeserver.media

import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.fakeserver.FakeServer
import com.techullurgy.howzapp.fakeserver.core.ApiException
import com.techullurgy.howzapp.fakeserver.core.MediaUrls
import com.techullurgy.howzapp.fakeserver.core.badRequest
import com.techullurgy.howzapp.fakeserver.core.notFound
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.http.content.LocalPathContent
import io.ktor.server.request.contentType
import io.ktor.server.request.receiveChannel
import io.ktor.server.request.receiveText
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** What the client's `KtorFileUploadClient` expects from `GET /signing-url`. */
@Serializable
data class SigningUrlResponse(val presignedUrl: String, val publicUrl: String)

@Serializable
data class CommitRequest(val publicUrl: String)

/**
 * The upload flow without S3: `GET /signing-url?sizeBytes=` (signed in) → `PUT /upload/{uploadId}` with the raw bytes
 * (no auth, like a presigned url) → `POST /commit {"publicUrl"}` (signed in). Files are then served from
 * `/media/{uploadId}`, next to the sample media.
 */
fun Route.mediaRoutes(server: FakeServer) {
    val media = server.media

    get("/signing-url") {
        server.userId(call)
        val sizeBytes = call.request.queryParameters["sizeBytes"]?.toLongOrNull()
        if (sizeBytes != null && sizeBytes > MediaLibrary.MAX_UPLOAD_BYTES) {
            throw ApiException(HttpStatusCode.PayloadTooLarge, "Files are at most ${MediaLibrary.MAX_UPLOAD_BYTES} bytes")
        }
        val upload = media.newUpload(sizeBytes)
        val urls = server.urls(call)
        call.respond(
            SigningUrlResponse(
                presignedUrl = urls.toPublic("/upload/${upload.uploadId}"),
                publicUrl = urls.toPublic("/media/${upload.uploadId}"),
            )
        )
    }

    put("/upload/{uploadId}") {
        val uploadId = call.parameters["uploadId"]!!
        val pending = media.pendingUpload(uploadId) ?: notFound("Unknown or already used upload url")
        val target = media.uploadTarget(uploadId, call.request.contentType())
        val written = withContext(Dispatchers.IO) {
            call.receiveChannel().toInputStream().use { input ->
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING)
            }
        }
        val limit = pending.maxSizeBytes?.let { maxOf(it, 1L) * 2 } ?: MediaLibrary.MAX_UPLOAD_BYTES
        if (written > minOf(limit, MediaLibrary.MAX_UPLOAD_BYTES)) {
            Files.deleteIfExists(target)
            throw ApiException(HttpStatusCode.PayloadTooLarge, "Upload is larger than announced ($written bytes)")
        }
        media.uploadFinished(uploadId)
        call.respond(HttpStatusCode.OK)
    }

    post("/commit") {
        server.userId(call)
        val request = runCatching { HttpJson.decodeFromString<CommitRequest>(call.receiveText()) }
            .getOrElse { badRequest("Expected {\"publicUrl\": \"...\"}") }
        val uploadId = MediaUrls.toStored(request.publicUrl).substringAfterLast('/')
        if (!media.commit(uploadId)) notFound("Nothing was uploaded for ${request.publicUrl}")
        call.respond(HttpStatusCode.OK)
    }

    get("/media/{name}") {
        val name = call.parameters["name"]!!
        val file = media.resolve(name) ?: notFound("No media named $name (add it to ${MediaLibrary.SAMPLE_FOLDERS})")
        call.response.header(HttpHeaders.CacheControl, "public, max-age=3600")
        call.respond(LocalPathContent(file, media.contentTypeOf(file)))
    }
}
