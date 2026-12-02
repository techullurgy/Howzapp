import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Desktop has no recorder yet: every recording attempt reports [RecorderError.SetupFailed]. */
private class UnsupportedRecorderEngine : NativeRecorderEngine {
    private val _events = MutableSharedFlow<NativeRecorderEvent>(extraBufferCapacity = 16)
    override val events: SharedFlow<NativeRecorderEvent> = _events.asSharedFlow()

    override fun dispatch(command: RecorderEngineCommand) {
        if (command is RecorderEngineCommand.Start) {
            _events.tryEmit(
                NativeRecorderEvent.Error(
                    sessionId = command.sessionId,
                    error = RecorderError.SetupFailed("Voice notes are not supported on desktop yet")
                )
            )
        }
    }
}

actual fun provideNativeRecorderEngine(context: RecorderPlatformContext): NativeRecorderEngine =
    UnsupportedRecorderEngine()
