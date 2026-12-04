actual fun provideNativePlayerEngine(context: MediaPlatformContext, config: PlayerConfig): NativePlayerEngine {
    return AVPlayerWrapper(
        assetProvider = DefaultIosAssetProvider(),
        config = config,
    )
}