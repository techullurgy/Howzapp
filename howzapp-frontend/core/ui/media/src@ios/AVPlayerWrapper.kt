// iosMain/kotlin/player/AVPlayerWrapper.kt
@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlin.concurrent.atomics.ExperimentalAtomicApi::class
)

import kotlinx.cinterop.CValue
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import platform.AVFAudio.*
import platform.AVFoundation.*
import platform.CoreMedia.*
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSValue
import kotlin.concurrent.atomics.AtomicInt
import kotlin.time.Duration.Companion.milliseconds

class AVPlayerWrapper(
    private val assetProvider: IosAssetProvider,
    private val config: PlayerConfig = PlayerConfig()
) : NativePlayerEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val nativePlayer: AVPlayer = AVPlayer().apply {
        allowsExternalPlayback = config.allowsExternalPlayback
        muted = config.startMuted
    }

    private val _events = MutableSharedFlow<NativePlayerEvent>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val events: SharedFlow<NativePlayerEvent> = _events.asSharedFlow()

    override val currentPositionMs: Long
        get() = nativePlayer.currentTime().toMillis()

    override val bufferedPositionMs: Long
        get() = currentItem?.loadedTimeRanges?.lastOrNull()?.let { rangeValue ->
            (rangeValue as NSValue).CMTimeRangeValue.useContents {
                CMTimeAdd(start.readValue(), duration.readValue()).toMillis()
            }
        } ?: 0L

    private val activeGenerationId = AtomicInt(-1)
    private var currentItem: AVPlayerItem? = null
    private var desiredSpeed: Float = 1.0f
    private var isEnded: Boolean = false
    private val notificationTokens = mutableListOf<Any>()
    private var stateWatcherJob: Job? = null
    private var lastSnapshot: NativePlayerEvent.StateChanged? = null

//    init {
//        val interval = CMTimeMakeWithSeconds(0.25, preferredTimescale = 1000)
//        timeObserverToken = nativePlayer.addPeriodicTimeObserverForInterval(
//            interval = interval,
//            queue = dispatch_get_main_queue()
//        ) { _ ->
//            val gen = activeGenerationId.load()
//            if (gen >= 0) {
//                emitStateIfChanged()
//                _events.tryEmit(NativePlayerEvent.PositionChanged(gen, currentPositionMs, bufferedPositionMs))
//            }
//        }
//    }

    override fun dispatch(command: EngineCommand) {
        when (command) {
            is EngineCommand.Load -> handleLoad(command)
            EngineCommand.Play -> {
                if (isEnded) {
                    isEnded = false
                    nativePlayer.seekToTime(CMTimeMake(0, 1))
                }
                nativePlayer.playImmediatelyAtRate(desiredSpeed)
                startStateWatcher()
                emitStateIfChanged()
            }
            EngineCommand.Pause -> {
                nativePlayer.pause()
                emitStateIfChanged()
            }
            is EngineCommand.SeekTo -> {
                isEnded = false
                val target = CMTimeMakeWithSeconds(
                    seconds = command.positionMs.coerceAtLeast(0L) / 1000.0,
                    preferredTimescale = 1000
                )
                nativePlayer.seekToTime(
                    time = target,
                    toleranceBefore = CMTimeMake(0, 1),
                    toleranceAfter = CMTimeMake(0, 1)
                ) { _ ->
                    emitStateIfChanged()
                }
            }
            is EngineCommand.SetSpeed -> {
                desiredSpeed = command.speed
                if (nativePlayer.timeControlStatus == AVPlayerTimeControlStatusPlaying) {
                    nativePlayer.rate = desiredSpeed
                }
                emitStateIfChanged()
            }
            is EngineCommand.SetMuted -> {
                nativePlayer.muted = command.muted
                emitStateIfChanged()
            }
            EngineCommand.Stop -> {
                activeGenerationId.store(-1)
                stateWatcherJob?.cancel()
                lastSnapshot = null
                nativePlayer.pause()
                detachCurrentItemObservers()
                nativePlayer.replaceCurrentItemWithPlayerItem(null)
            }
            EngineCommand.Release -> {
                activeGenerationId.store(-1)
                stateWatcherJob?.cancel()
                lastSnapshot = null
                nativePlayer.pause()
                detachCurrentItemObservers()
                nativePlayer.replaceCurrentItemWithPlayerItem(null)
                scope.cancel()
            }
        }
    }

    private fun handleLoad(command: EngineCommand.Load) {
        detachCurrentItemObservers()
        isEnded = false
        lastSnapshot = null
        activeGenerationId.store(command.generationId)

        if (config.handleAudioFocus) {
            val session = AVAudioSession.sharedInstance()
            val mode = if (config.audioContentType == AudioContentType.SPEECH) {
                AVAudioSessionModeSpokenAudio
            } else {
                AVAudioSessionModeDefault
            }
            session.setCategory(AVAudioSessionCategoryPlayback, mode = mode, options = 0u, error = null)
            session.setActive(true, error = null)
        }

        val asset = runCatching { assetProvider.createAsset(command.request) }.getOrElse { throwable ->
            _events.tryEmit(
                NativePlayerEvent.Error(
                    generationId = command.generationId,
                    error = PlayerError.Unknown(throwable.message ?: "Failed to create asset")
                )
            )
            return
        }

        val item = AVPlayerItem.playerItemWithAsset(asset)
        currentItem = item

        val capturedGeneration = command.generationId
        val center = NSNotificationCenter.defaultCenter

        notificationTokens += center.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            if (activeGenerationId.load() == capturedGeneration) {
                isEnded = true
                emitStateIfChanged()
            }
        }

        notificationTokens += center.addObserverForName(
            name = AVPlayerItemFailedToPlayToEndTimeNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            if (activeGenerationId.load() == capturedGeneration) {
                emitStateIfChanged()
            }
        }

        notificationTokens += center.addObserverForName(
            name = AVPlayerItemPlaybackStalledNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            if (activeGenerationId.load() == capturedGeneration) {
                emitStateIfChanged()
            }
        }

        nativePlayer.replaceCurrentItemWithPlayerItem(item)
        if (command.autoPlay) {
            nativePlayer.playImmediatelyAtRate(desiredSpeed)
        }
        startStateWatcher()
        emitStateIfChanged()
    }

    private fun startStateWatcher() {
        if (stateWatcherJob?.isActive == true) return
        stateWatcherJob = scope.launch {
            while (isActive && activeGenerationId.load() >= 0) {
                emitStateIfChanged()
                val status = lastSnapshot?.status
                if (status == PlaybackStatus.ENDED || status == null && currentItem?.status == AVPlayerItemStatusFailed) {
                    break
                }
                delay(150.milliseconds)
            }
        }
    }

    private fun emitStateIfChanged() {
        val gen = activeGenerationId.load()
        if (gen < 0) return

        val item = currentItem
        val itemStatus = item?.status ?: AVPlayerItemStatusUnknown

        if (itemStatus == AVPlayerItemStatusFailed) {
            stateWatcherJob?.cancel()
            val msg = item?.error?.localizedDescription ?: "AVPlayer playback failed"
            _events.tryEmit(NativePlayerEvent.Error(generationId = gen, error = PlayerError.Unknown(msg)))
            return
        }

        val controlStatus = nativePlayer.timeControlStatus
        val isPlaying = controlStatus == AVPlayerTimeControlStatusPlaying
        val isBuffering = controlStatus == AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate ||
                (item?.playbackBufferEmpty == true && !isEnded)

        val status = when {
            item == null || itemStatus == AVPlayerItemStatusUnknown -> PlaybackStatus.IDLE
            isEnded -> PlaybackStatus.ENDED
            isBuffering -> PlaybackStatus.BUFFERING
            itemStatus == AVPlayerItemStatusReadyToPlay -> PlaybackStatus.READY
            else -> PlaybackStatus.IDLE
        }

        val snapshot = NativePlayerEvent.StateChanged(
            generationId = gen,
            status = status,
            isPlaying = isPlaying,
            durationMs = item?.duration?.toMillis() ?: 0L,
            playbackSpeed = desiredSpeed,
            isMuted = nativePlayer.muted
        )

        if (snapshot != lastSnapshot) {
            lastSnapshot = snapshot
            _events.tryEmit(snapshot)
        }
    }

    private fun detachCurrentItemObservers() {
        val center = NSNotificationCenter.defaultCenter
        notificationTokens.forEach { center.removeObserver(it) }
        notificationTokens.clear()
        currentItem = null
    }

    private fun CValue<CMTime>.toMillis(): Long {
        val seconds = CMTimeGetSeconds(this)
        return if (seconds.isNaN() || seconds.isInfinite() || seconds < 0.0) 0L else (seconds * 1000.0).toLong()
    }
}