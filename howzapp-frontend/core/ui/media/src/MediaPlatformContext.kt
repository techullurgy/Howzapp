import androidx.compose.runtime.Composable


expect class MediaPlatformContext

@Composable
expect fun retainMediaPlatformContext(): MediaPlatformContext