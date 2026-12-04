package com.techullurgy.howzapp.root.navigation.scenedecorators

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.scene.SceneDecoratorStrategyScope
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.techullurgy.howzapp.core.navigation.AppNavKey
import com.techullurgy.howzapp.core.presentation.animation.LocalNavAnimatedVisibilityScope

/**
 * Hands every scene's `AnimatedContent` scope to the features as `LocalNavAnimatedVisibilityScope` (core-presentation),
 * so their `sharedElementOrSelf` / `sharedBoundsOrSelf` modifiers can fly elements between screens without depending
 * on navigation3-ui.
 */
internal class AnimatedScopeSceneDecoratorStrategy<T : AppNavKey> : SceneDecoratorStrategy<T> {
    override fun SceneDecoratorStrategyScope<T>.decorateScene(scene: Scene<T>): Scene<T> = AnimatedScopeScene(scene)
}

private class AnimatedScopeScene<T : AppNavKey>(private val scene: Scene<T>) : Scene<T> by scene {
    override val content: @Composable () -> Unit = {
        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current) {
            scene.content()
        }
    }
}
