
actual fun provideNativePlayerEngine(context: MediaPlatformContext, config: PlayerConfig): NativePlayerEngine {
    return ExoPlayerWrapper(
        context = context.context.applicationContext,
        config = config,
        mediaSourceProvider = DefaultMediaSourceProvider(
            context = context.context.applicationContext,
        )
    )
}