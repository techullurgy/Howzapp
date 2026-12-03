import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

actual class RecorderPlatformContext {
    actual fun newCacheFilePath(): String {
        val uuid = NSUUID.UUID().UUIDString
        return "${NSTemporaryDirectory()}rec_$uuid.m4a"
    }
}

@Composable
actual fun retainRecorderPlatformContext(): RecorderPlatformContext {
    return remember { RecorderPlatformContext() }
}
