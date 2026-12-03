import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Desktop has no recorder yet: every recording attempt reports [RecorderError.SetupFailed]. */
private class UnsupportedRecorderEngine : NativeRecorderEngine {
    override val events: SharedFlow<NativeRecorderEvent>
        field = MutableSharedFlow<NativeRecorderEvent>(extraBufferCapacity = 16)

    override fun dispatch(command: RecorderEngineCommand) {
        if (command is RecorderEngineCommand.Start) {
            events.tryEmit(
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
