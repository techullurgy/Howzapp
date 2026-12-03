actual class MediaPlatformContext

private val sharedMediaPlatformContext = MediaPlatformContext()

actual fun mediaPlatformContext(): MediaPlatformContext = sharedMediaPlatformContext

