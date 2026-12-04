package com.techullurgy.howzapp

import android.app.Application
import com.techullurgy.howzapp.shared.initHowzappKoin
import org.koin.android.ext.koin.androidContext

class HowzappApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        initHowzappKoin {
            androidContext(this@HowzappApplication)
        }
    }
}
