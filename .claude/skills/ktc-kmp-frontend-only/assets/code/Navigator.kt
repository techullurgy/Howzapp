package com.example.app.core.navigation

interface Navigator<T: AppNavKey> {
    fun goBack()
    fun navigate(destination: T)
}