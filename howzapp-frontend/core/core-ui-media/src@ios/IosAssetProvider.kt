import platform.AVFoundation.AVURLAsset
import platform.Foundation.NSURL

fun interface IosAssetProvider {
    fun createAsset(request: MediaRequest): AVURLAsset
}

class DefaultIosAssetProvider : IosAssetProvider {
    override fun createAsset(request: MediaRequest): AVURLAsset {
        return when (request) {
            is MediaRequest.Audio -> buildNetworkAsset(request.url, request.headers)
            is MediaRequest.Video -> buildNetworkAsset(request.url, request.headers)
            is MediaRequest.LiveStream -> buildNetworkAsset(request.hlsUrl, request.headers)
            is MediaRequest.DrmVideo -> buildNetworkAsset(request.manifestUrl, request.licenseHeaders)
            is MediaRequest.Local -> {
                val nsUrl = if (request.filePathOrUri.startsWith("file://")) {
                    NSURL.URLWithString(request.filePathOrUri)!!
                } else {
                    NSURL.fileURLWithPath(request.filePathOrUri)
                }
                AVURLAsset.URLAssetWithURL(nsUrl, options = null)
            }
        }
    }

    private fun buildNetworkAsset(url: String, headers: Map<String, String>): AVURLAsset {
        val nsUrl = NSURL.URLWithString(url)
            ?: throw IllegalArgumentException("Invalid media URL: $url")
        val options: Map<Any?, *>? = if (headers.isNotEmpty()) {
//            mapOf(AVURLAssetHTTPHeaderFieldsKey to headers)
            null // remove this , once above fixed
        } else {
            null
        }
        return AVURLAsset.URLAssetWithURL(nsUrl, options = options)
    }
}