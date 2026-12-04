package com.techullurgy.howzapp.fakeserver.media

import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.fakeserver.core.Ids
import io.ktor.http.ContentType
import io.ktor.http.defaultForFileExtension
import io.ktor.http.fileExtensions
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension

/**
 * The server's "S3": sample files the developer drops into `test-images`, `test-videos` and `test-audios`
 * (named `message_pic_1`, `status_video_2`, `profile_pic_3`, ... with any extension) and files uploaded by clients,
 * written to `uploaded/<uploadId>.<ext>`. Both are served at `/media/<name>`.
 */
class MediaLibrary(home: Path) {
    private val log = LoggerFactory.getLogger(MediaLibrary::class.java)

    val sampleDirs: List<Path> = SAMPLE_FOLDERS.map { home.resolve(it) }
    val uploadDir: Path = home.resolve(UPLOAD_FOLDER).also { Files.createDirectories(it) }

    /** Generated files for kinds without a sample folder (the document messages); samples with the same name win. */
    private val builtInDir: Path = Files.createTempDirectory("howzapp-fake-media").also { dir ->
        dir.toFile().deleteOnExit()
        Files.writeString(dir.resolve("$SAMPLE_DOCUMENT.txt"), SAMPLE_DOCUMENT_TEXT).toFile().deleteOnExit()
    }

    private val pendingUploads = ConcurrentHashMap<String, PendingUpload>()
    private val committed: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val reportedMissing: MutableSet<String> = ConcurrentHashMap.newKeySet()

    class PendingUpload(val uploadId: String, val maxSizeBytes: Long?)

    // ---- Lookup ---------------------------------------------------------------------------------------------------

    /** The file served at `/media/<name>`: an upload, or a sample matched by file name or by name without extension. */
    fun resolve(name: String): Path? {
        if (name.contains('/') || name.contains('\\') || name.startsWith(".")) return null
        return findIn(uploadDir, name)
            ?: sampleDirs.firstNotNullOfOrNull { findIn(it, name) }
            ?: findIn(builtInDir, name)
    }

    private fun findIn(dir: Path, name: String): Path? {
        if (!Files.isDirectory(dir)) return null
        val exact = dir.resolve(name)
        if (exact.isRegularFile()) return exact
        return dir.listDirectoryEntries()
            .filter { it.isRegularFile() && !it.name.startsWith(".") }
            .sortedBy { it.name }
            .firstOrNull { it.nameWithoutExtension == name }
    }

    fun contentTypeOf(file: Path): ContentType =
        file.extension.takeIf { it.isNotEmpty() }?.let { ContentType.defaultForFileExtension(it) }
            ?: ContentType.Application.OctetStream

    /** Every sample file found, by folder. */
    fun samples(): Map<String, List<String>> = sampleDirs.associate { dir ->
        dir.name to if (Files.isDirectory(dir)) {
            dir.listDirectoryEntries().filter { it.isRegularFile() && !it.name.startsWith(".") }.map { it.name }.sorted()
        } else emptyList()
    }

    /**
     * A [MediaDto] for sample [name] with a relative url. A missing file still gets a url (it answers 404) so the
     * seed stays complete; the mime type then falls back to [fallbackMimeType].
     */
    fun sampleMedia(name: String, fallbackMimeType: String): MediaDto {
        val file = resolve(name)
        if (file == null && reportedMissing.add(name)) {
            log.warn("Sample media '{}' not found in {} (its url answers 404)", name, sampleDirs.map { it.name })
        }
        val mimeType = file?.let { contentTypeOf(it).withoutParameters().toString() } ?: fallbackMimeType
        val size = file?.let { Files.size(it) } ?: 0L
        val (width, height) = file?.takeIf { mimeType.startsWith("image/") }?.let(::imageSize) ?: (null to null)
        return MediaDto(
            id = "media-$name",
            url = "/media/$name",
            thumbnailUrl = if (mimeType.startsWith("image/")) "/media/$name" else null,
            mimeType = mimeType,
            sizeBytes = size,
            width = width,
            height = height,
        )
    }

    private fun imageSize(file: Path): Pair<Int?, Int?> = runCatching {
        ImageIO.createImageInputStream(file.toFile()).use { input ->
            val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: return null to null
            try {
                reader.input = input
                reader.getWidth(0) to reader.getHeight(0)
            } finally {
                reader.dispose()
            }
        }
    }.getOrDefault(null to null)

    // ---- Uploads (signing-url → PUT → commit) ----------------------------------------------------------------------

    fun newUpload(maxSizeBytes: Long?): PendingUpload =
        PendingUpload(Ids.new("upload"), maxSizeBytes).also { pendingUploads[it.uploadId] = it }

    fun pendingUpload(uploadId: String): PendingUpload? = pendingUploads[uploadId]

    /** Where the bytes of [uploadId] go; the extension comes from the request's content type. */
    fun uploadTarget(uploadId: String, contentType: ContentType?): Path {
        val ext = contentType?.takeUnless { it.match(ContentType.Application.OctetStream) }
            ?.withoutParameters()?.fileExtensions()?.firstOrNull()
            ?: "bin"
        return uploadDir.resolve("$uploadId.$ext")
    }

    fun uploadFinished(uploadId: String) {
        pendingUploads.remove(uploadId)
    }

    /** `POST /commit`: true when [uploadId] was uploaded (its file exists). */
    fun commit(uploadId: String): Boolean {
        val exists = findIn(uploadDir, uploadId) != null
        if (exists) committed += uploadId
        return exists
    }

    fun isCommitted(uploadId: String) = uploadId in committed

    companion object {
        val SAMPLE_FOLDERS = listOf("test-images", "test-videos", "test-audios")
        const val UPLOAD_FOLDER = "uploaded"
        const val MAX_UPLOAD_BYTES: Long = 200L * 1024 * 1024
        const val SAMPLE_DOCUMENT = "sample_document_1"
        private val SAMPLE_DOCUMENT_TEXT = """
            |Howzapp fake server: sample document
            |
            |Day 1  Train to Lausanne (07:40), hike to the lake, cabin check-in
            |Day 2  Sunrise run, climbing, dinner in the old town
            |Day 3  Brunch and the train home
            |""".trimMargin()
    }
}
