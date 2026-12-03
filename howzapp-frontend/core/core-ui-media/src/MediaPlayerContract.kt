import androidx.compose.runtime.State

enum class PlaybackStatus {
    IDLE, BUFFERING, READY, ENDED
}

enum class AudioContentType {
    SPEECH, MUSIC, MOVIE
}

enum class VideoScalingMode {
    FIT, CROP
}

data class PlayerConfig(
    val audioContentType: AudioContentType = AudioContentType.MUSIC,
    val handleAudioFocus: Boolean = true,
    val keepScreenOrCpuAwake: Boolean = false,
    val videoScalingMode: VideoScalingMode = VideoScalingMode.FIT,
    val startMuted: Boolean = false,
    val allowsExternalPlayback: Boolean = true
)

sealed interface MediaRequest {
    data class Audio(val url: String, val headers: Map<String, String> = emptyMap()) : MediaRequest
    data class Video(val url: String, val headers: Map<String, String> = emptyMap()) : MediaRequest
    data class LiveStream(val hlsUrl: String, val headers: Map<String, String> = emptyMap()) : MediaRequest
    data class DrmVideo(
        val manifestUrl: String,
        val licenseUrl: String,
        val licenseHeaders: Map<String, String> = emptyMap()
    ) : MediaRequest
    data class Local(val filePathOrUri: String, val isAudioOnly: Boolean = false) : MediaRequest
}

sealed interface PlayerError {
    val message: String
    val isRetryable: Boolean

    data class Network(override val message: String) : PlayerError { override val isRetryable = true }
    data class Drm(override val message: String) : PlayerError { override val isRetryable = false }
    data class UnsupportedOrCorrupt(override val message: String) : PlayerError { override val isRetryable = false }
    data class Unknown(override val message: String) : PlayerError { override val isRetryable = true }
}

data class PlaybackState(
    val activeTrackId: String? = null,
    val isPlaying: Boolean = false,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isMuted: Boolean = false,
    val error: PlayerError? = null
)

sealed interface PlayerCommand {
    data class Load(
        val trackId: String,
        val request: MediaRequest,
        val autoPlay: Boolean = true
    ) : PlayerCommand

    data object Play : PlayerCommand
    data object Pause : PlayerCommand
    data class SeekTo(val positionMs: Long) : PlayerCommand
    data class SetSpeed(val speed: Float) : PlayerCommand
    data class SetMuted(val muted: Boolean) : PlayerCommand
    data object Stop : PlayerCommand
    data object Release : PlayerCommand
}

interface MediaPlayerWrapper {
    val playbackState: State<PlaybackState>
    fun dispatch(command: PlayerCommand)
}