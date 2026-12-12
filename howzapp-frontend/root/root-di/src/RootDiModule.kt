package com.techullurgy.howzapp.root.di

import com.techullurgy.howzapp.base.session.di.SessionModule
import com.techullurgy.howzapp.base.network.di.BaseNetworkModule
import com.techullurgy.howzapp.feature.auth.di.authFeatureConfiguration
import com.techullurgy.howzapp.feature.chats.di.chatFeatureConfiguration
import com.techullurgy.howzapp.feature.profile.di.profileFeatureConfiguration
import com.techullurgy.howzapp.feature.status.di.statusFeatureConfiguration
import com.techullurgy.howzapp.feature.users.di.usersFeatureConfiguration
import com.techullurgy.howzapp.infra.sync.impl.di.SyncInfraModule
import com.techullurgy.howzapp.root.database.di.MainDatabaseModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.includes
import org.koin.plugin.module.dsl.startKoin

@Module(
    includes = [
        MainDatabaseModule::class,
        BaseNetworkModule::class,
        SessionModule::class,
        SyncInfraModule::class,
    ]
)
@ComponentScan("com.techullurgy.howzapp.root.di")
class RootDiModule {
    @Singleton
    fun provideCoroutineScope(): CoroutineScope = CoroutineScope(SupervisorJob())
}

@KoinApplication(modules = [RootDiModule::class])
class HowzappKoinApp

fun initKoin(appDeclaration: KoinAppDeclaration = {}) {
    val koinApp = startKoin<HowzappKoinApp> {
        appDeclaration()
        includes(
            usersFeatureConfiguration,
            authFeatureConfiguration,
            profileFeatureConfiguration,
            chatFeatureConfiguration,
            statusFeatureConfiguration,
        )
    }
    koinApp.koin.get<SyncCoordinator>().start()
}
