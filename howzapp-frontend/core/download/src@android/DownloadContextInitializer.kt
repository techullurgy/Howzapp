package com.techullurgy.howzapp.core.download

import android.content.Context
import androidx.startup.Initializer

class DownloadContextInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        DownloadContext.init(context)
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
