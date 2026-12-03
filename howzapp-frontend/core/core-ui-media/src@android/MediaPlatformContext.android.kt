import android.content.Context

actual class MediaPlatformContext internal constructor(val context: Context)

/** Application-scoped, provided by [MediaContextInitializer]; one shared instance. */
private val applicationMediaPlatformContext by lazy {
    MediaPlatformContext(AndroidMediaContext.applicationContext)
}

actual fun mediaPlatformContext(): MediaPlatformContext = applicationMediaPlatformContext

