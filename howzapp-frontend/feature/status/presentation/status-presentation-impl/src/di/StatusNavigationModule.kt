package com.techullurgy.howzapp.feature.status.presentation.impl.di

import com.techullurgy.howzapp.core.navigation.TopLevelDestination
import com.techullurgy.howzapp.core.navigation.AppNavKey
import com.techullurgy.howzapp.core.navigation.Navigator
import com.techullurgy.howzapp.feature.status.presentation.api.StatusRoute
import com.techullurgy.howzapp.feature.status.presentation.api.screens.IStatusEntryListScreen
import com.techullurgy.howzapp.feature.status.presentation.api.screens.IStatusViewerScreen
import com.techullurgy.howzapp.feature.status.presentation.api.screens.IStatusCreatorScreen
import org.koin.compose.koinInject
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

@OptIn(KoinExperimentalAPI::class)
val statusNavigationModule = module {
    // The Status tab.
    navigation<StatusRoute.StatusEntryListRoute>(metadata = TopLevelDestination.applyAsDestination()) {
        val navigator = koinInject<Navigator<AppNavKey>>()
        get<IStatusEntryListScreen>().invoke(
            onOpenStatus = { navigator.navigate(StatusRoute.StatusViewerRoute(it)) },
            onCreateStatus = { navigator.navigate(StatusRoute.StatusCreatorRoute(it)) },
        )
    }
    navigation<StatusRoute.StatusViewerRoute> { route ->
        val navigator = koinInject<Navigator<AppNavKey>>()
        get<IStatusViewerScreen>().invoke(
            startUserId = route.startUserId,
            onClose = navigator::goBack
        )
    }
    navigation<StatusRoute.StatusCreatorRoute> { route ->
        val navigator = koinInject<Navigator<AppNavKey>>()
        get<IStatusCreatorScreen>().invoke(
            start = route.start,
            onClose = navigator::goBack
        )
    }
}
