package com.techullurgy.howzapp.core.ui.camera

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

actual fun provideNativeCameraEngine(context: CameraPlatformContext): NativeCameraEngine = UnsupportedCameraEngine()

/** Desktop has no camera support: opening reports [CameraError.Unsupported]; everything else is ignored. */
internal class UnsupportedCameraEngine : NativeCameraEngine {
    override val events: SharedFlow<NativeCameraEvent>
        field = MutableSharedFlow<NativeCameraEvent>(extraBufferCapacity = 16)

    override fun dispatch(command: CameraEngineCommand) {
        if (command is CameraEngineCommand.Open) {
            events.tryEmit(NativeCameraEvent.Error(null, CameraError.Unsupported("The camera is not supported on desktop")))
        }
    }
}
