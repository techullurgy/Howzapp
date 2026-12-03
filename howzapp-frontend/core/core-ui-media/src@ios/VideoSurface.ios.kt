@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.readValue
import platform.AVFoundation.AVLayerVideoGravityResizeAspect
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerLayer
import platform.CoreGraphics.CGRectZero
import platform.UIKit.UIView

@Composable
actual fun VideoSurface(
    wrapper: MediaPlayerWrapper,
    modifier: Modifier
) {
    val avWrapper = (wrapper as? DefaultMediaPlayerWrapper)?.engine as? AVPlayerWrapper ?: return

    UIKitView(
        modifier = modifier,
        factory = { PlayerContainerView(avWrapper.nativePlayer) },
        update = { view ->
            if (view.playerLayer.player !== avWrapper.nativePlayer) {
                view.playerLayer.player = avWrapper.nativePlayer
            }
        },
        onRelease = { view ->
            view.playerLayer.player = null
        }
    )
}

private class PlayerContainerView(player: AVPlayer) : UIView(frame = CGRectZero.readValue()) {
    val playerLayer = AVPlayerLayer.playerLayerWithPlayer(player).apply {
        videoGravity = AVLayerVideoGravityResizeAspect
    }

    init {
        layer.addSublayer(playerLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        playerLayer.frame = bounds
    }
}