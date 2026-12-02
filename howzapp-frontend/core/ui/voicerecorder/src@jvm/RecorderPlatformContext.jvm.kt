import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File
import java.util.UUID

actual class RecorderPlatformContext {
    actual fun newCacheFilePath(): String {
        val dir = File(System.getProperty("java.io.tmpdir"), "voice_recordings").apply { mkdirs() }
        return File(dir, "rec_${UUID.randomUUID()}.m4a").absolutePath
    }
}

@Composable
actual fun retainRecorderPlatformContext(): RecorderPlatformContext = remember { RecorderPlatformContext() }
