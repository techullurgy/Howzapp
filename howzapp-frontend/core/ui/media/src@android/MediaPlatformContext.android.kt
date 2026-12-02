import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.retain.retain
import androidx.compose.ui.platform.LocalContext

actual class MediaPlatformContext(val context: Context)

@Composable
actual fun retainMediaPlatformContext(): MediaPlatformContext {
    val context = LocalContext.current.applicationContext
    return retain {
        MediaPlatformContext(context.applicationContext)
    }
}
