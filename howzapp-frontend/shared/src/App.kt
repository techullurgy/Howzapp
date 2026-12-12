package com.techullurgy.howzapp.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.presentation.theme.AppDesign
import com.techullurgy.howzapp.core.presentation.theme.AppDesigns
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.core.presentation.theme.icons.call
import com.techullurgy.howzapp.core.presentation.theme.icons.eye
import com.techullurgy.howzapp.core.presentation.theme.icons.send
import com.techullurgy.howzapp.core.presentation.theme.icons.settings
import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.ObserveAuthStateUseCase
import com.techullurgy.howzapp.feature.auth.presentation.api.screens.IAuthScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.ChatRoute
import com.techullurgy.howzapp.feature.profile.presentation.api.ProfileRoute
import com.techullurgy.howzapp.feature.profile.presentation.api.screens.IProfileSetupScreen
import com.techullurgy.howzapp.feature.status.presentation.api.StatusRoute
import com.techullurgy.howzapp.root.di.initKoin
import com.techullurgy.howzapp.root.navigation.CallsRoute
import com.techullurgy.howzapp.root.navigation.Nav3App
import com.techullurgy.howzapp.root.navigation.scenes.BottomTab
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.subclassesOfSealed
import org.koin.compose.koinInject
import org.koin.dsl.KoinAppDeclaration

fun initHowzappKoin(appDeclaration: KoinAppDeclaration = {}) {
    initKoin(appDeclaration)
}

/** The tabs, in order; the app opens on the first one. Each tab's list screen is its feature's top-level entry. */
private val AppTabs = listOf(
    BottomTab(label = "Chats", route = ChatRoute.ConversationListRoute, icon = send),
    BottomTab(label = "Status", route = StatusRoute.StatusEntryListRoute, icon = eye),
    BottomTab(label = "Calls", route = CallsRoute, icon = call),
    BottomTab(label = "Settings", route = ProfileRoute.SettingsRoute, icon = settings),
)

/**
 * The app shell, gated on the stored session: signed out → the sign-in flow; signed in as a new user → the profile
 * setup; otherwise the tabs. The tabs are keyed by the user, so signing in as someone else starts a fresh back stack.
 *
 * Everything is drawn in [design] (colours, shapes, motion, type, mesh): pass another `AppDesigns` preset, or a
 * `copy` of one, to restyle the whole app.
 */
@Composable
fun App(design: AppDesign = AppDesigns.Default) {
    AppTheme(design = design) {
        val observeAuthState = koinInject<ObserveAuthStateUseCase>()
        val authFlow = remember(observeAuthState) { observeAuthState() }
        val authState by authFlow.collectAsStateWithLifecycle(initialValue = null)

        when (val state = authState) {
            null -> Unit // reading the stored session; a blank frame
            AuthState.SignedOut -> koinInject<IAuthScreen>().invoke()
            is AuthState.SignedIn -> when {
                state.profileSetupPending -> koinInject<IProfileSetupScreen>().invoke()
                else -> key(state.userId) { Tabs() }
            }
        }
    }
}

@OptIn(ExperimentalSerializationApi::class)
@Composable
private fun Tabs() {
    Nav3App(
        startRoute = AppTabs.first().route,
        bottomTabs = AppTabs,
        // Every feature's routes, so the back stacks can be saved and restored.
        installer = {
            subclassesOfSealed<ChatRoute>()
            subclassesOfSealed<StatusRoute>()
            subclassesOfSealed<ProfileRoute>()
        }
    )
}
