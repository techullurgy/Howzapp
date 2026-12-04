package com.techullurgy.howzapp.core.download

import android.content.Context

internal object DownloadContext {
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val context: Context
        get() {
            check(::appContext.isInitialized) { "DownloadContext must be initialized before using downloads" }
            return appContext
        }
}
