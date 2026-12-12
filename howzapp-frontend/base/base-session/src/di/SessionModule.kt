package com.techullurgy.howzapp.base.session.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module

/** The stored user session (`UserSessionPreferences`), backed by a Preferences DataStore file. */
@Module(includes = [SessionPlatformModule::class])
@ComponentScan("com.techullurgy.howzapp.base.session")
class SessionModule
