import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.retain.retain
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.UUID

actual class RecorderPlatformContext(internal val context: Context) {
    actual fun newCacheFilePath(): String {
        val dir = File(context.cacheDir, "voice_recordings").apply { mkdirs() }
        return File(dir, "rec_${UUID.randomUUID()}.m4a").absolutePath
    }
}

@Composable
actual fun retainRecorderPlatformContext(): RecorderPlatformContext {
    val context = LocalContext.current.applicationContext
    return retain { RecorderPlatformContext(context) }
}
