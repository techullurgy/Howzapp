
import android.content.Context
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.drm.DefaultDrmSessionManagerProvider
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource

fun interface MediaSourceProvider {
    fun create(request: MediaRequest): MediaSource
}

@OptIn(UnstableApi::class)
class DefaultMediaSourceProvider(
    context: Context,
    private val userAgent: String = "KmpMediaPlayer/1.0"
) : MediaSourceProvider {

    private val appContext = context.applicationContext

    override fun create(request: MediaRequest): MediaSource {
        return when (request) {
            is MediaRequest.Audio -> buildProgressiveOrAdaptiveSource(request.url, request.headers)
            is MediaRequest.Video -> buildProgressiveOrAdaptiveSource(request.url, request.headers)
            is MediaRequest.LiveStream -> {
                val httpFactory = createHttpFactory(request.headers)
                HlsMediaSource.Factory(httpFactory)
                    .setAllowChunklessPreparation(true)
                    .createMediaSource(MediaItem.fromUri(request.hlsUrl))
            }
            is MediaRequest.DrmVideo -> {
                val httpFactory = createHttpFactory(emptyMap())
                val drmProvider = DefaultDrmSessionManagerProvider().apply {
                    setDrmHttpDataSourceFactory(createHttpFactory(request.licenseHeaders))
                }
                val mediaItem = MediaItem.Builder()
                    .setUri(request.manifestUrl)
                    .setDrmConfiguration(
                        MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                            .setLicenseUri(request.licenseUrl)
                            .setLicenseRequestHeaders(request.licenseHeaders)
                            .build()
                    )
                    .build()

                DefaultMediaSourceFactory(DefaultDataSource.Factory(appContext, httpFactory))
                    .setDrmSessionManagerProvider(drmProvider)
                    .createMediaSource(mediaItem)
            }
            is MediaRequest.Local -> {
                val uri = if (request.filePathOrUri.startsWith("/")) {
                    "file://${request.filePathOrUri}".toUri()
                } else {
                    request.filePathOrUri.toUri()
                }
                DefaultMediaSourceFactory(DefaultDataSource.Factory(appContext))
                    .createMediaSource(MediaItem.fromUri(uri))
            }
        }
    }

    private fun buildProgressiveOrAdaptiveSource(
        url: String,
        headers: Map<String, String>
    ): MediaSource {
        val dataSourceFactory = DefaultDataSource.Factory(appContext, createHttpFactory(headers))
        return DefaultMediaSourceFactory(dataSourceFactory)
            .createMediaSource(MediaItem.fromUri(url))
    }

    private fun createHttpFactory(headers: Map<String, String>): DefaultHttpDataSource.Factory {
        return DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setAllowCrossProtocolRedirects(true)
            .apply {
                if (headers.isNotEmpty()) {
                    setDefaultRequestProperties(headers)
                }
            }
    }
}