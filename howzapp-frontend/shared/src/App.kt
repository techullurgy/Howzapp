package com.techullurgy.howzapp.shared

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.root.di.initKoin
import com.techullurgy.howzapp.root.navigation.Nav3App
import org.koin.dsl.KoinAppDeclaration

fun initHowzappKoin(appDeclaration: KoinAppDeclaration = {}) {
    initKoin(appDeclaration)
}

@Composable
fun App() {
    Nav3App()
}
