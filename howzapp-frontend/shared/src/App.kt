package com.techullurgy.howzapp.shared

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.feature.chats.presentation.api.ChatRoute
import com.techullurgy.howzapp.feature.status.presentation.api.StatusRoute
import com.techullurgy.howzapp.root.di.initKoin
import com.techullurgy.howzapp.root.navigation.CallsRoute
import com.techullurgy.howzapp.root.navigation.Nav3App
import com.techullurgy.howzapp.root.navigation.scenes.BottomTab
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.subclassesOfSealed
import org.koin.dsl.KoinAppDeclaration

fun initHowzappKoin(appDeclaration: KoinAppDeclaration = {}) {
    initKoin(appDeclaration)
}

/** The tabs, in order; the app opens on the first one. Each tab's list screen is its feature's top-level entry. */
private val AppTabs = listOf(
    BottomTab(label = "Chats", route = ChatRoute.ConversationListRoute),
    BottomTab(label = "Status", route = StatusRoute.StatusEntryListRoute),
    BottomTab(label = "Calls", route = CallsRoute),
)

@OptIn(ExperimentalSerializationApi::class)
@Composable
fun App() {
    Nav3App(
        startRoute = AppTabs.first().route,
        bottomTabs = AppTabs,
        // Every feature's routes, so the back stacks can be saved and restored.
        installer = {
            subclassesOfSealed<ChatRoute>()
            subclassesOfSealed<StatusRoute>()
        }
    )
}
