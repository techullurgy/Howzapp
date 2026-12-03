package com.techullurgy.howzapp.root.navigation

import com.techullurgy.howzapp.core.navigation.TopLevelDestination
import org.koin.dsl.navigation3.navigation
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.techullurgy.howzapp.core.navigation.AppNavKey
import com.techullurgy.howzapp.core.navigation.Navigator
import com.techullurgy.howzapp.root.navigation.core.AppNavigator
import com.techullurgy.howzapp.root.navigation.core.LocalNavigationState
import com.techullurgy.howzapp.core.navigation.LocalAppNavigator
import com.techullurgy.howzapp.root.navigation.core.PolymorphicModuleInstaller
import com.techullurgy.howzapp.root.navigation.core.rememberNavigationState
import com.techullurgy.howzapp.root.navigation.core.toEntries
import com.techullurgy.howzapp.root.navigation.scenedecorators.BottomNavigationSceneDecoratorStrategy
import com.techullurgy.howzapp.root.navigation.scenedecorators.DerivedKeySceneDecoratorStrategy
import com.techullurgy.howzapp.root.navigation.scenes.BottomTab
import com.techullurgy.howzapp.root.navigation.scenestrategies.HowzappHorizontalPagerSceneStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.serializer
import org.koin.compose.module.rememberKoinModules
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module

/**
 * The app's navigation: one back stack per bottom tab, shown with [NavDisplay].
 *
 * @param startRoute the tab shown first; must be one of [bottomTabs].
 * @param bottomTabs the top-level destinations. Their entries need
 *   `metadata = TopLevelDestination.applyAsDestination()` so the tab pager shows them.
 * @param installer registers the features' route types (e.g. `subclassesOfSealed<ChatRoute>()`) so
 *   back stacks can be saved; the root's own keys ([CallsRoute]) are always registered.
 */
@OptIn(KoinExperimentalAPI::class, ExperimentalSerializationApi::class)
@Composable
fun Nav3App(
    startRoute: AppNavKey,
    bottomTabs: List<BottomTab>,
    installer: PolymorphicModuleInstaller = {}
) {
    val navigationState = rememberNavigationState(
        startRoute = startRoute,
        topLevelRoutes = bottomTabs.map { it.route },
        savedStateConfiguration = SavedStateConfiguration {
            serializersModule = SerializersModule {
                polymorphic(AppNavKey::class) {
                    subclassesOfSealed(serializer<RootNavKey>())
                    installer()
                }
            }
        }
    )

    // One navigator per navigation state: registered in Koin (for code that resolves it there) and provided as
    // LocalAppNavigator, which the feature navigation modules use.
    val appNavigator: Navigator<AppNavKey> = remember(navigationState) { AppNavigator(navigationState) }

    key(navigationState) {
        val navigationModule = LocalKoinNavigationModule.current

        rememberKoinModules(
            unloadOnForgotten = true,
            unloadOnAbandoned = true,
            unloadModules = true
        ) {
            val navigatorModule = module {
                single<Navigator<AppNavKey>> { appNavigator }
            }

            listOf(
                navigationModule,
                navigatorModule
            )
        }
    }


    CompositionLocalProvider(
        LocalNavigationState provides navigationState,
        LocalAppNavigator provides appNavigator
    ) {
        val navigator = appNavigator

        val howzappHorizontalPagerSceneStrategy = remember {
            HowzappHorizontalPagerSceneStrategy(bottomTabs.map { it.route })
        }

        val bottomNavigationSceneDecoratorStrategy = remember {
            BottomNavigationSceneDecoratorStrategy<AppNavKey>(bottomTabs)
        }

        val derivedKeySceneDecoratorStrategy = remember { DerivedKeySceneDecoratorStrategy<AppNavKey>() }

        NavDisplay(
            entries = navigationState.toEntries(koinEntryProvider()),
            sceneStrategies = listOf(howzappHorizontalPagerSceneStrategy),
            sceneDecoratorStrategies = listOf(
                derivedKeySceneDecoratorStrategy,
                bottomNavigationSceneDecoratorStrategy
            ),
            onBack = navigator::goBack,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Entries of the root's own destinations; the features' entries come from their Koin navigation modules. */
@OptIn(KoinExperimentalAPI::class)
private val rootNavigationModule = module {
    navigation<CallsRoute>(metadata = TopLevelDestination.applyAsDestination()) {
        CallsPlaceholderScreen()
    }
}

val LocalKoinNavigationModule = staticCompositionLocalOf { rootNavigationModule }

/** Destinations owned by the app shell itself (no feature module yet). */
@Serializable
sealed interface RootNavKey: AppNavKey

/** The Calls tab; a placeholder until a calls feature exists. */
@Serializable data object CallsRoute: RootNavKey

val j = ImageVector.Builder(
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(fill = SolidColor(Color.Yellow)) {
        
    }
}