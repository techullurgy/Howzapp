import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.media3.ui.compose.ContentFrame

@Composable
actual fun VideoSurface(wrapper: MediaPlayerWrapper, modifier: Modifier) {
    val exoPlayerWrapper = (wrapper as? DefaultMediaPlayerWrapper)?.engine as? ExoPlayerWrapper ?: return

    ContentFrame(
        player = exoPlayerWrapper.nativePlayer,
        modifier = modifier,
    )
}